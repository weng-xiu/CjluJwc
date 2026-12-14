package com.yu.tpm.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import com.yu.brm.domain.BrmTeacher;
import com.yu.brm.facade.BrmCollaborationFacade;
import com.yu.common.utils.schedule.TimeSlotUtils;
import com.yu.tpm.domain.TpmCourseLibrary;
import com.yu.tpm.domain.TpmCourseOffering;
import com.yu.tpm.domain.TpmSchedule;
import com.yu.tpm.domain.TpmSelectionEnrollment;
import com.yu.tpm.domain.dto.CourseSuggestion;
import com.yu.tpm.mapper.TpmCourseLibraryMapper;
import com.yu.tpm.mapper.TpmCourseOfferingMapper;
import com.yu.tpm.mapper.TpmScheduleMapper;
import com.yu.tpm.mapper.TpmSelectionEnrollmentMapper;

/**
 * 替代课程建议（A-9：从 {@link TpmSelectionEnrollmentServiceImpl} 拆出）。
 *
 * @author yu
 */
final class SelectionSuggestionSupport
{
    private SelectionSuggestionSupport()
    {
    }

    /**
     * 获取替代课程建议
     * 查找与待选课程相同课程代码的其他教学班，过滤掉时间冲突和已满的
     *
     * @param studentId        学生ID
     * @param courseOfferingId 待选开课ID
     * @param roundId          轮次ID
     * @return 替代课程建议列表
     */
    static List<CourseSuggestion> getAlternativeCourses(TpmSelectionEnrollmentMapper enrollmentMapper,
            TpmScheduleMapper scheduleMapper, TpmCourseOfferingMapper offeringMapper,
            TpmCourseLibraryMapper libraryMapper, BrmCollaborationFacade teacherService, Long studentId, Long courseOfferingId,
            Long roundId)
    {
        List<CourseSuggestion> suggestions = new ArrayList<>();

        // 1. 获取待选课程信息
        TpmCourseOffering targetOffering = offeringMapper.selectTpmCourseOfferingByOfferingId(courseOfferingId);
        if (targetOffering == null)
        {
            return suggestions;
        }

        // 2. 查询同课程的其他开课
        TpmCourseOffering query = new TpmCourseOffering();
        query.setCourseId(targetOffering.getCourseId());
        query.setSemesterId(targetOffering.getSemesterId());
        query.setOfferingStatus("1"); // 只查已确认的开课
        List<TpmCourseOffering> alternativeOfferings = offeringMapper.selectTpmCourseOfferingList(query);

        if (alternativeOfferings == null || alternativeOfferings.isEmpty())
        {
            return suggestions;
        }

        // 3. 获取学生已选课程及其排课信息
        List<TpmSelectionEnrollment> enrolledList = enrollmentMapper.selectByStudentAndRound(studentId, roundId);
        List<TpmSchedule> enrolledSchedules = new ArrayList<>();
        if (enrolledList != null && !enrolledList.isEmpty())
        {
            List<Long> enrolledOfferingIds = enrolledList.stream()
                    .map(TpmSelectionEnrollment::getCourseOfferingId)
                    .collect(Collectors.toList());
            enrolledSchedules = scheduleMapper.selectByOfferingIds(enrolledOfferingIds);
        }

        // 4. 获取课程信息（学分/名称）
        TpmCourseLibrary course = libraryMapper.selectTpmCourseLibraryByCourseId(targetOffering.getCourseId());

        // 5. 遍历替代课程，过滤冲突和已满的
        for (TpmCourseOffering alt : alternativeOfferings)
        {
            // 排除自己
            if (alt.getOfferingId().equals(courseOfferingId))
            {
                continue;
            }

            // 检查容量（T-3：列表查询的 enrolled_count 子查询已按 result_status='1' 现算）
            Integer altEnrolledCount = alt.getEnrolledCount();
            if (alt.getMaxStudents() != null && alt.getMaxStudents() > 0
                    && altEnrolledCount != null && altEnrolledCount >= alt.getMaxStudents())
            {
                continue; // 已满，跳过
            }

            // 获取替代课程排课
            TpmSchedule altQuery = new TpmSchedule();
            altQuery.setOfferingId(alt.getOfferingId());
            List<TpmSchedule> altSchedules = scheduleMapper.selectTpmScheduleList(altQuery);

            // 检查时间冲突
            boolean hasConflict = false;
            for (TpmSchedule altSchedule : altSchedules)
            {
                for (TpmSchedule enrolledSchedule : enrolledSchedules)
                {
                    if (TimeSlotUtils.hasTimeConflict(
                            enrolledSchedule.getWeekDay(), enrolledSchedule.getStartPeriod(), enrolledSchedule.getEndPeriod(),
                            enrolledSchedule.getStartWeek(), enrolledSchedule.getEndWeek(),
                            altSchedule.getWeekDay(), altSchedule.getStartPeriod(), altSchedule.getEndPeriod(),
                            altSchedule.getStartWeek(), altSchedule.getEndWeek()))
                    {
                        hasConflict = true;
                        break;
                    }
                }
                if (hasConflict)
                {
                    break;
                }
            }
            if (hasConflict)
            {
                continue;
            }

            // 构建建议对象
            CourseSuggestion suggestion = new CourseSuggestion();
            suggestion.setCourseOfferingId(alt.getOfferingId());
            suggestion.setCourseName(course != null ? course.getCourseName() : "");
            suggestion.setCredit(course != null ? course.getCredit() : null);
            suggestion.setMaxStudents(alt.getMaxStudents());
            suggestion.setEnrolledCount(altEnrolledCount);

            // 获取教师名称
            if (alt.getTeacherId() != null)
            {
                BrmTeacher teacher = teacherService.selectBrmTeacherByTeacherId(alt.getTeacherId());
                if (teacher != null)
                {
                    suggestion.setTeacherName(teacher.getTeacherName());
                }
            }

            // 构建排课时间描述
            suggestion.setScheduleDesc(SelectionConflictSupport.buildScheduleDescList(altSchedules));

            suggestions.add(suggestion);
        }

        return suggestions;
    }
}
