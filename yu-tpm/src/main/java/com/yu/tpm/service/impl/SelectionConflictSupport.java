package com.yu.tpm.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.yu.common.utils.schedule.TimeSlotUtils;
import com.yu.tpm.domain.TpmCourseLibrary;
import com.yu.tpm.domain.TpmCourseOffering;
import com.yu.tpm.domain.TpmSchedule;
import com.yu.tpm.domain.TpmSelectionEnrollment;
import com.yu.tpm.domain.dto.ConflictWarning;
import com.yu.tpm.mapper.TpmCourseLibraryMapper;
import com.yu.tpm.mapper.TpmCourseOfferingMapper;
import com.yu.tpm.mapper.TpmScheduleMapper;
import com.yu.tpm.mapper.TpmSelectionEnrollmentMapper;
import com.yu.tpm.service.impl.TpmSelectionRuleServiceImpl;

/**
 * 选课冲突检测与排课时间描述（A-9：从 {@link TpmSelectionEnrollmentServiceImpl} 拆出）。
 *
 * @author yu
 */
final class SelectionConflictSupport
{
    /** 星期名称映射 */
    private static final String[] WEEK_DAY_NAMES = {"", "周一", "周二", "周三", "周四", "周五", "周六", "周日"};

    private SelectionConflictSupport()
    {
    }

    /**
     * 检测选课冲突
     * 包括：时间冲突、学分超限、课程容量已满
     *
     * @param maxCredits       学分上限（来自配置）
     * @param studentId        学生ID
     * @param courseOfferingId 待选开课ID
     * @param roundId          轮次ID
     * @return 冲突警告列表，为空表示无冲突
     */
    static List<ConflictWarning> checkSelectionConflicts(TpmSelectionEnrollmentMapper enrollmentMapper,
            TpmScheduleMapper scheduleMapper, TpmCourseOfferingMapper offeringMapper,
            TpmCourseLibraryMapper libraryMapper, TpmSelectionRuleServiceImpl ruleService, double maxCredits,
            Long studentId, Long courseOfferingId, Long roundId)
    {
        List<ConflictWarning> warnings = new ArrayList<>();

        // 1. 获取待选课程的排课信息
        // Q-4：不用双括号匿名内部类（每次调用都会生成匿名子类，序列化与内存开销大）
        TpmSchedule scheduleQuery = new TpmSchedule();
        scheduleQuery.setOfferingId(courseOfferingId);
        List<TpmSchedule> targetSchedules = scheduleMapper.selectTpmScheduleList(scheduleQuery);

        // 2. 查询学生在该轮次已选课程
        List<TpmSelectionEnrollment> enrolledList = enrollmentMapper.selectByStudentAndRound(studentId, roundId);

        if (enrolledList != null && !enrolledList.isEmpty())
        {
            // P-2：重复选课必须先于时间冲突判定。同一开课天然与自己时间完全重叠，不先判重会把它
            // 报成「与已选课程【X】时间冲突：第3-4节 与 第3-4节 冲突」，学生看不出真实原因。
            // 这里只挡「顺序重复提交」；并发重复由 DB 唯一键 uk_enroll_active 兜底。
            for (TpmSelectionEnrollment enrolled : enrolledList)
            {
                if (courseOfferingId != null && courseOfferingId.equals(enrolled.getCourseOfferingId()))
                {
                    warnings.add(new ConflictWarning("DUPLICATE_COURSE", "本轮次已选过该课程，请勿重复选课"));
                    return warnings;
                }
            }

            // 提取已选课程的开课ID列表
            List<Long> enrolledOfferingIds = enrolledList.stream()
                    .map(TpmSelectionEnrollment::getCourseOfferingId)
                    .collect(Collectors.toList());

            // 3. 批量获取已选课程的排课信息
            List<TpmSchedule> enrolledSchedules = scheduleMapper.selectByOfferingIds(enrolledOfferingIds);

            // 按开课ID分组
            Map<Long, List<TpmSchedule>> scheduleMap = enrolledSchedules.stream()
                    .collect(Collectors.groupingBy(TpmSchedule::getOfferingId));

            // 4. 逐门检测时间冲突
            for (TpmSelectionEnrollment enrolled : enrolledList)
            {
                Long enrolledOfferingId = enrolled.getCourseOfferingId();
                List<TpmSchedule> courseSchedules = scheduleMap.get(enrolledOfferingId);
                if (courseSchedules == null || courseSchedules.isEmpty())
                {
                    continue;
                }

                // 检测待选课程与已选课程的时间冲突
                for (TpmSchedule targetSchedule : targetSchedules)
                {
                    for (TpmSchedule enrolledSchedule : courseSchedules)
                    {
                        boolean conflict = TimeSlotUtils.hasTimeConflict(
                                enrolledSchedule.getWeekDay(), enrolledSchedule.getStartPeriod(), enrolledSchedule.getEndPeriod(),
                                enrolledSchedule.getStartWeek(), enrolledSchedule.getEndWeek(),
                                targetSchedule.getWeekDay(), targetSchedule.getStartPeriod(), targetSchedule.getEndPeriod(),
                                targetSchedule.getStartWeek(), targetSchedule.getEndWeek());

                        if (conflict)
                        {
                            // 获取冲突课程名称
                            TpmCourseOffering conflictOffering = offeringMapper.selectTpmCourseOfferingByOfferingId(enrolledOfferingId);
                            String courseName = "";
                            if (conflictOffering != null)
                            {
                                TpmCourseLibrary course = libraryMapper.selectTpmCourseLibraryByCourseId(conflictOffering.getCourseId());
                                if (course != null)
                                {
                                    courseName = course.getCourseName();
                                }
                            }

                            String timeDesc = buildScheduleDesc(enrolledSchedule);
                            String targetTimeDesc = buildScheduleDesc(targetSchedule);
                            warnings.add(new ConflictWarning(
                                    "TIME_CONFLICT",
                                    "与已选课程【" + courseName + "】时间冲突：" + targetTimeDesc + " 与 " + timeDesc + " 冲突",
                                    enrolledOfferingId,
                                    courseName,
                                    timeDesc
                            ));
                            break; // 一门已选课程只报告一次冲突
                        }
                    }
                }
            }

            // 5. 检测学分超限
            double totalCredits = 0.0;
            for (Long offeringId : enrolledOfferingIds)
            {
                TpmCourseOffering offering = offeringMapper.selectTpmCourseOfferingByOfferingId(offeringId);
                if (offering != null)
                {
                    TpmCourseLibrary course = libraryMapper.selectTpmCourseLibraryByCourseId(offering.getCourseId());
                    if (course != null && course.getCredit() != null)
                    {
                        totalCredits += course.getCredit();
                    }
                }
            }

            // 获取待选课程学分
            TpmCourseOffering targetOffering = offeringMapper.selectTpmCourseOfferingByOfferingId(courseOfferingId);
            double targetCredit = 0.0;
            if (targetOffering != null)
            {
                TpmCourseLibrary targetCourse = libraryMapper.selectTpmCourseLibraryByCourseId(targetOffering.getCourseId());
                if (targetCourse != null && targetCourse.getCredit() != null)
                {
                    targetCredit = targetCourse.getCredit();
                }
            }

            if (totalCredits + targetCredit > maxCredits)
            {
                warnings.add(new ConflictWarning(
                        "CREDIT_OVERFLOW",
                        "学分超限：当前已选" + totalCredits + "学分，加上本课程" + targetCredit + "学分将超过上限" + maxCredits + "学分"
                ));
            }
        }

        // 6. 检测课程容量是否已满（T-3：读 enrolled_count 真相列。落选/候补 result_status='2' 不占名额，
        //    不能拿报名行数判满，否则抽签后大量候补会把还有名额的课判成已满）
        TpmCourseOffering offering = offeringMapper.selectTpmCourseOfferingByOfferingId(courseOfferingId);
        if (offering != null && offering.getMaxStudents() != null && offering.getMaxStudents() > 0
                && offering.getEnrolledCount() != null
                && offering.getEnrolledCount() >= offering.getMaxStudents())
        {
            warnings.add(new ConflictWarning(
                    "COURSE_FULL",
                    "课程已满：当前已选" + offering.getEnrolledCount() + "人，容量上限" + offering.getMaxStudents() + "人"
            ));
        }

        // 7. 选课规则校验（专业/年级/院系/人数上限/先修课程）
        List<String> ruleViolations = ruleService.validate(roundId, studentId, courseOfferingId);
        if (ruleViolations != null && !ruleViolations.isEmpty())
        {
            for (String violation : ruleViolations)
            {
                warnings.add(new ConflictWarning("RULE_VIOLATION", violation));
            }
        }

        return warnings;
    }

    /**
     * 构建单条排课时间描述
     *
     * @param schedule 排课信息
     * @return 时间描述字符串
     */
    static String buildScheduleDesc(TpmSchedule schedule)
    {
        if (schedule == null)
        {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        if (schedule.getWeekDay() != null && schedule.getWeekDay() >= 1 && schedule.getWeekDay() <= 7)
        {
            sb.append(WEEK_DAY_NAMES[schedule.getWeekDay()]);
        }
        if (schedule.getStartPeriod() != null && schedule.getEndPeriod() != null)
        {
            sb.append(" 第").append(schedule.getStartPeriod()).append("-").append(schedule.getEndPeriod()).append("节");
        }
        if (schedule.getStartWeek() != null && schedule.getEndWeek() != null)
        {
            sb.append(" [").append(schedule.getStartWeek()).append("-").append(schedule.getEndWeek()).append("周]");
        }
        return sb.toString();
    }

    /**
     * 构建多条排课时间描述
     *
     * @param schedules 排课列表
     * @return 时间描述字符串
     */
    static String buildScheduleDescList(List<TpmSchedule> schedules)
    {
        if (schedules == null || schedules.isEmpty())
        {
            return "暂无排课信息";
        }
        return schedules.stream()
                .map(SelectionConflictSupport::buildScheduleDesc)
                .collect(Collectors.joining("; "));
    }
}
