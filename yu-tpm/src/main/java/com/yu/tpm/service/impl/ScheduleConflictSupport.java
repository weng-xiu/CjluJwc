package com.yu.tpm.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.yu.common.exception.ServiceException;
import com.yu.common.utils.schedule.TimeSlotUtils;
import com.yu.tpm.domain.TpmCourseOffering;
import com.yu.tpm.domain.TpmSchedule;
import com.yu.tpm.domain.dto.ScheduleConflict;
import com.yu.tpm.domain.dto.StudentScheduleSlot;
import com.yu.tpm.mapper.TpmCourseOfferingMapper;
import com.yu.tpm.mapper.TpmScheduleMapper;

/**
 * 排课冲突检测与时段描述（A-9：从 {@link ScheduleOptimizationServiceImpl} 拆出）。
 *
 * @author yu
 */
final class ScheduleConflictSupport
{
    /** 冲突类型：教室冲突 */
    static final String CLASSROOM_CONFLICT = "CLASSROOM_CONFLICT";

    /** 冲突类型：教师冲突 */
    static final String TEACHER_CONFLICT = "TEACHER_CONFLICT";

    /** 冲突类型：班级冲突 */
    static final String CLASS_CONFLICT = "CLASS_CONFLICT";

    private static final String[] WEEK_DAY_NAMES = {"", "周一", "周二", "周三", "周四", "周五", "周六", "周日"};

    private ScheduleConflictSupport()
    {
    }

    /**
     * 检测指定学期的所有排课冲突：教室冲突、教师冲突、学生名单口径的班级冲突。
     */
    static List<ScheduleConflict> detectSemesterConflicts(TpmScheduleMapper scheduleMapper, Long semesterId)
    {
        List<ScheduleConflict> conflicts = new ArrayList<>();
        // 查询该学期所有排课（含关联信息）
        List<TpmSchedule> schedules = scheduleMapper.selectSchedulesBySemester(semesterId);

        if (schedules != null && !schedules.isEmpty())
        {
            // 按教室分组检测冲突（跳过未分配教室的排课）
            Map<Long, List<TpmSchedule>> classroomGroups = schedules.stream()
                    .filter(s -> s.getClassroomId() != null)
                    .collect(Collectors.groupingBy(TpmSchedule::getClassroomId));

            for (Map.Entry<Long, List<TpmSchedule>> entry : classroomGroups.entrySet())
            {
                List<TpmSchedule> group = entry.getValue();
                detectPairConflicts(group, conflicts, CLASSROOM_CONFLICT);
            }

            // 按教师分组检测冲突（同一教师同一时间的不同开课）
            detectTeacherConflicts(schedules, conflicts);
        }

        // 班级冲突：按"学生选课名单"精确判定（同一学生在不同开课的时间重叠）
        // 修正原按 offeringId 跨开课两两比较导致的误报，并覆盖未分配教室的排课
        detectClassConflictsByStudents(scheduleMapper, semesterId, conflicts);

        return conflicts;
    }

    /**
     * 在同一分组内检测时间冲突。
     * 优化：先按星期几分桶（TimeSlotUtils 仅在 weekDay 相同时判为冲突），
     * 桶内再两两比较，降低比较规模；对同一冲突对去重。
     */
    private static void detectPairConflicts(List<TpmSchedule> group, List<ScheduleConflict> conflicts,
            String conflictType)
    {
        // 按星期几分桶，仅同星期几才可能冲突
        Map<Integer, List<TpmSchedule>> byDay = new HashMap<>();
        for (TpmSchedule s : group)
        {
            if (s.getWeekDay() == null) { continue; }
            byDay.computeIfAbsent(s.getWeekDay(), k -> new ArrayList<>()).add(s);
        }
        for (List<TpmSchedule> dayGroup : byDay.values())
        {
            for (int i = 0; i < dayGroup.size(); i++)
            {
                for (int j = i + 1; j < dayGroup.size(); j++)
                {
                    TpmSchedule s1 = dayGroup.get(i);
                    TpmSchedule s2 = dayGroup.get(j);
                    boolean hasConflict = TimeSlotUtils.hasTimeConflict(
                            s1.getWeekDay(), s1.getStartPeriod(), s1.getEndPeriod(), s1.getStartWeek(), s1.getEndWeek(),
                            s2.getWeekDay(), s2.getStartPeriod(), s2.getEndPeriod(), s2.getStartWeek(), s2.getEndWeek());
                    if (hasConflict)
                    {
                        conflicts.add(buildConflict(s1, s2, conflictType));
                    }
                }
            }
        }
    }

    /**
     * 检测教师冲突：同一教师在同一时间有多个不同开课的排课
     * 通过teacherId分组，检测同一教师的多个排课间的时间冲突
     */
    private static void detectTeacherConflicts(List<TpmSchedule> schedules, List<ScheduleConflict> conflicts)
    {
        // 按教师ID分组（跳过未关联教师的排课）
        Map<Long, List<TpmSchedule>> teacherGroups = schedules.stream()
                .filter(s -> s.getTeacherId() != null)
                .collect(Collectors.groupingBy(TpmSchedule::getTeacherId));
        for (Map.Entry<Long, List<TpmSchedule>> entry : teacherGroups.entrySet())
        {
            List<TpmSchedule> group = entry.getValue();
            detectPairConflicts(group, conflicts, TEACHER_CONFLICT);
        }
    }

    /**
     * 班级冲突检测（T2 修正）：按"学生选课名单"精确判定。
     * 语义：同一学生在两门不同开课（offeringId 不同）的排课上时间重叠，即为班级/学生冲突。
     * 优点：
     *  - 消除按 offeringId 跨开课两两比较的误报（不同班级同时段上课不再误报）；
     *  - 不依赖 classroomId，覆盖未分配教室的排课（消除漏检）；
     *  - 按学生分组 + 星期几分桶，比较规模由全局 O(n²) 降为各学生自身课表内两两比较。
     * 同一排课对仅报告一次（去重）。
     */
    private static void detectClassConflictsByStudents(TpmScheduleMapper scheduleMapper, Long semesterId,
            List<ScheduleConflict> conflicts)
    {
        List<StudentScheduleSlot> slots = scheduleMapper.selectStudentScheduleSlotsBySemester(semesterId);
        if (slots == null || slots.isEmpty())
        {
            return;
        }
        // 按学生分组
        Map<Long, List<StudentScheduleSlot>> byStudent = slots.stream()
                .filter(s -> s.getStudentId() != null)
                .collect(Collectors.groupingBy(StudentScheduleSlot::getStudentId));
        // 去重：同一排课对只报告一次
        Set<String> reported = new HashSet<>();
        for (List<StudentScheduleSlot> mine : byStudent.values())
        {
            // 按星期几分桶
            Map<Integer, List<StudentScheduleSlot>> byDay = new HashMap<>();
            for (StudentScheduleSlot s : mine)
            {
                if (s.getWeekDay() == null) { continue; }
                byDay.computeIfAbsent(s.getWeekDay(), k -> new ArrayList<>()).add(s);
            }
            for (List<StudentScheduleSlot> daySlots : byDay.values())
            {
                for (int i = 0; i < daySlots.size(); i++)
                {
                    for (int j = i + 1; j < daySlots.size(); j++)
                    {
                        StudentScheduleSlot a = daySlots.get(i);
                        StudentScheduleSlot b = daySlots.get(j);
                        // 同一开课的多条排课不算班级冲突
                        if (a.getOfferingId() != null && a.getOfferingId().equals(b.getOfferingId())) { continue; }
                        boolean conflict = TimeSlotUtils.hasTimeConflict(
                                a.getWeekDay(), a.getStartPeriod(), a.getEndPeriod(), a.getStartWeek(), a.getEndWeek(),
                                b.getWeekDay(), b.getStartPeriod(), b.getEndPeriod(), b.getStartWeek(), b.getEndWeek());
                        if (!conflict) { continue; }
                        long s1 = a.getScheduleId() == null ? 0 : a.getScheduleId();
                        long s2 = b.getScheduleId() == null ? 0 : b.getScheduleId();
                        String key = CLASS_CONFLICT + ":" + Math.min(s1, s2) + "-" + Math.max(s1, s2);
                        if (!reported.add(key)) { continue; }
                        conflicts.add(buildStudentConflict(a, b));
                    }
                }
            }
        }
    }

    /**
     * 构建学生/班级冲突（基于学生名单）。
     */
    private static ScheduleConflict buildStudentConflict(StudentScheduleSlot a, StudentScheduleSlot b)
    {
        ScheduleConflict conflict = new ScheduleConflict();
        conflict.setScheduleId1(a.getScheduleId());
        conflict.setScheduleId2(b.getScheduleId());
        conflict.setConflictType(CLASS_CONFLICT);
        conflict.setCourseName1(a.getCourseName() != null ? a.getCourseName() : "未知课程");
        conflict.setCourseName2(b.getCourseName() != null ? b.getCourseName() : "未知课程");
        conflict.setClassroomName("学生[" + a.getStudentId() + "]");
        conflict.setTimeDesc(buildSlotTimeDesc(a));
        conflict.setMessage(String.format("班级冲突：学生[%d] 所选《%s》与《%s》在 %s 时间重叠",
                a.getStudentId(), conflict.getCourseName1(), conflict.getCourseName2(), conflict.getTimeDesc()));
        return conflict;
    }

    /**
     * 生成时间槽描述。
     */
    private static String buildSlotTimeDesc(StudentScheduleSlot s)
    {
        String dayName = (s.getWeekDay() != null && s.getWeekDay() >= 1 && s.getWeekDay() <= 7)
                ? WEEK_DAY_NAMES[s.getWeekDay()] : "星期" + s.getWeekDay();
        return String.format("%s 第%d-%d节 第%d-%d周",
                dayName,
                s.getStartPeriod() != null ? s.getStartPeriod() : 0,
                s.getEndPeriod() != null ? s.getEndPeriod() : 0,
                s.getStartWeek() != null ? s.getStartWeek() : 0,
                s.getEndWeek() != null ? s.getEndWeek() : 0);
    }

    /**
     * 构建ScheduleConflict对象
     */
    private static ScheduleConflict buildConflict(TpmSchedule s1, TpmSchedule s2, String conflictType)
    {
        ScheduleConflict conflict = new ScheduleConflict();
        conflict.setScheduleId1(s1.getScheduleId());
        conflict.setScheduleId2(s2.getScheduleId());
        conflict.setConflictType(conflictType);
        conflict.setCourseName1(s1.getCourseName() != null ? s1.getCourseName() : "未知课程");
        conflict.setCourseName2(s2.getCourseName() != null ? s2.getCourseName() : "未知课程");
        conflict.setClassroomName(s1.getClassroomName() != null ? s1.getClassroomName() : "未分配");
        conflict.setTimeDesc(buildTimeDesc(s1));
        String typeLabel;
        if (CLASSROOM_CONFLICT.equals(conflictType)) {
            typeLabel = "教室";
        } else if (TEACHER_CONFLICT.equals(conflictType)) {
            typeLabel = "教师";
        } else {
            typeLabel = "班级";
        }
        conflict.setMessage(String.format("%s冲突：%s 与 %s 在 %s 时间段冲突",
                typeLabel, conflict.getCourseName1(), conflict.getCourseName2(), conflict.getTimeDesc()));
        return conflict;
    }

    /**
     * 生成时间描述字符串
     */
    private static String buildTimeDesc(TpmSchedule s)
    {
        String dayName = (s.getWeekDay() != null && s.getWeekDay() >= 1 && s.getWeekDay() <= 7)
                ? WEEK_DAY_NAMES[s.getWeekDay()] : "星期" + s.getWeekDay();
        return String.format("%s 第%d-%d节 第%d-%d周",
                dayName,
                s.getStartPeriod() != null ? s.getStartPeriod() : 0,
                s.getEndPeriod() != null ? s.getEndPeriod() : 0,
                s.getStartWeek() != null ? s.getStartWeek() : 0,
                s.getEndWeek() != null ? s.getEndWeek() : 0);
    }

    /**
     * T5 拖拽调整：检查将排课移动到目标星期/节次窗口（周次保持自身不变）是否产生冲突。
     * 三类检测均复用 T2 修正后的口径：教室按占用记录+周次重叠判定，教师经开课表取 teacherId，
     * 学生按选课名单精确判定（定位查询仅扫本开课学生，避免全学期量级开销）。
     */
    static List<ScheduleConflict> checkTargetSlotConflicts(TpmScheduleMapper scheduleMapper,
            TpmCourseOfferingMapper courseOfferingMapper, Long scheduleId, Integer weekDay, Integer startPeriod,
            Integer endPeriod)
    {
        List<ScheduleConflict> conflicts = new ArrayList<>();
        TpmSchedule base = scheduleMapper.selectTpmScheduleByScheduleId(scheduleId);
        if (base == null)
        {
            throw new ServiceException("排课记录不存在: " + scheduleId);
        }
        validateSlotParams(weekDay, startPeriod, endPeriod);
        // 一次性解析开课信息（课程名/教师ID/学期ID），避免多次查库
        TpmCourseOffering offering = base.getOfferingId() != null
                ? courseOfferingMapper.selectTpmCourseOfferingByOfferingId(base.getOfferingId()) : null;
        String courseName = offering != null && offering.getCourseName() != null
                ? offering.getCourseName()
                : (base.getOfferingId() != null ? "课程ID " + base.getOfferingId() : "未知课程");
        Long teacherId = offering != null ? offering.getTeacherId() : null;
        Long semesterId = offering != null ? offering.getSemesterId() : null;

        // 教室占用冲突：目标教室同星期节次重叠且周次重叠的其他排课（排除自身）
        if (base.getClassroomId() != null)
        {
            List<TpmSchedule> roomOccupants = scheduleMapper.selectByClassroomAndTimeWithInfo(
                    base.getClassroomId(), weekDay, startPeriod, endPeriod);
            if (roomOccupants != null)
            {
                for (TpmSchedule other : roomOccupants)
                {
                    if (scheduleId.equals(other.getScheduleId())) { continue; }
                    if (!TimeSlotUtils.hasWeeksOverlap(base.getStartWeek(), base.getEndWeek(),
                            other.getStartWeek(), other.getEndWeek())) { continue; }
                    ScheduleConflict c = new ScheduleConflict();
                    c.setScheduleId1(scheduleId);
                    c.setScheduleId2(other.getScheduleId());
                    c.setConflictType(CLASSROOM_CONFLICT);
                    c.setCourseName1(courseName);
                    c.setCourseName2(other.getCourseName() != null ? other.getCourseName() : "该时段已排课程");
                    c.setClassroomName(other.getClassroomName() != null ? other.getClassroomName() : ("教室ID " + base.getClassroomId()));
                    c.setTimeDesc(formatSlot(weekDay, startPeriod, endPeriod, base.getStartWeek(), base.getEndWeek()));
                    c.setMessage(String.format("教室冲突：%s 移至 %s 时，该教室同时段已有其他排课", courseName, formatSlot(weekDay, startPeriod, endPeriod, base.getStartWeek(), base.getEndWeek())));
                    conflicts.add(c);
                }
            }
        }

        // 教师占用冲突：经开课表取任课教师，查其同时段其他排课（排除自身）
        if (teacherId != null)
        {
            List<TpmSchedule> teacherOccupants = scheduleMapper.selectByTeacherAndTime(
                    teacherId, weekDay, startPeriod, endPeriod);
            if (teacherOccupants != null)
            {
                for (TpmSchedule other : teacherOccupants)
                {
                    if (scheduleId.equals(other.getScheduleId())) { continue; }
                    if (!TimeSlotUtils.hasWeeksOverlap(base.getStartWeek(), base.getEndWeek(),
                            other.getStartWeek(), other.getEndWeek())) { continue; }
                    ScheduleConflict c = new ScheduleConflict();
                    c.setScheduleId1(scheduleId);
                    c.setScheduleId2(other.getScheduleId());
                    c.setConflictType(TEACHER_CONFLICT);
                    c.setCourseName1(courseName);
                    c.setCourseName2(other.getCourseName() != null ? other.getCourseName() : "其他课程");
                    c.setClassroomName(other.getClassroomName());
                    c.setTimeDesc(formatSlot(weekDay, startPeriod, endPeriod, base.getStartWeek(), base.getEndWeek()));
                    c.setMessage(String.format("教师冲突：%s 移至 %s 时，任课教师该时段已有《%s》",
                            courseName, formatSlot(weekDay, startPeriod, endPeriod, base.getStartWeek(), base.getEndWeek()), c.getCourseName2()));
                    conflicts.add(c);
                }
            }
        }

        // 学生/班级冲突：本开课学生在本学期其他开课的窗口重叠课表槽（SQL 已含周次过滤，按学生对去重）
        if (semesterId != null)
        {
            List<StudentScheduleSlot> slots = scheduleMapper.selectStudentSlotsByOfferingInWindow(
                    base.getOfferingId(), semesterId, weekDay, startPeriod, endPeriod,
                    base.getStartWeek(), base.getEndWeek());
            Set<String> reported = new HashSet<>();
            if (slots != null)
            {
                for (StudentScheduleSlot s : slots)
                {
                    long s2 = s.getScheduleId() == null ? 0 : s.getScheduleId();
                    if (!reported.add(CLASS_CONFLICT + ":" + scheduleId + "-" + s2)) { continue; }
                    ScheduleConflict c = new ScheduleConflict();
                    c.setScheduleId1(scheduleId);
                    c.setScheduleId2(s.getScheduleId());
                    c.setConflictType(CLASS_CONFLICT);
                    c.setCourseName1(courseName);
                    c.setCourseName2(s.getCourseName() != null ? s.getCourseName() : "其他课程");
                    c.setClassroomName("学生[" + s.getStudentId() + "]");
                    c.setTimeDesc(formatSlot(weekDay, startPeriod, endPeriod, base.getStartWeek(), base.getEndWeek()));
                    c.setMessage(String.format("班级冲突：选了《%s》的学生在 %s 已有《%s》",
                            courseName, formatSlot(weekDay, startPeriod, endPeriod, base.getStartWeek(), base.getEndWeek()), c.getCourseName2()));
                    conflicts.add(c);
                }
            }
        }
        return conflicts;
    }

    /** 拖拽目标时段参数合法性校验 */
    static void validateSlotParams(Integer weekDay, Integer startPeriod, Integer endPeriod)
    {
        if (weekDay == null || weekDay < 1 || weekDay > 7)
        {
            throw new ServiceException("星期参数非法（1-7）: " + weekDay);
        }
        if (startPeriod == null || endPeriod == null || startPeriod < 1 || endPeriod < startPeriod)
        {
            throw new ServiceException("节次窗口非法: " + startPeriod + "-" + endPeriod);
        }
    }

    /** 生成时段描述文本 */
    static String formatSlot(Integer weekDay, Integer startPeriod, Integer endPeriod, Integer startWeek,
            Integer endWeek)
    {
        String dayName = (weekDay != null && weekDay >= 1 && weekDay <= 7) ? WEEK_DAY_NAMES[weekDay]
                : ("星期" + weekDay);
        return String.format("%s 第%d-%d节 第%d-%d周", dayName,
                startPeriod != null ? startPeriod : 0, endPeriod != null ? endPeriod : 0,
                startWeek != null ? startWeek : 0, endWeek != null ? endWeek : 0);
    }
}
