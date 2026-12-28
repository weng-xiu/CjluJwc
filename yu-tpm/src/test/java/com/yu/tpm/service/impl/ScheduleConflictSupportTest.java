package com.yu.tpm.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.common.exception.ServiceException;
import com.yu.tpm.domain.TpmCourseOffering;
import com.yu.tpm.domain.TpmSchedule;
import com.yu.tpm.domain.dto.ScheduleConflict;
import com.yu.tpm.domain.dto.StudentScheduleSlot;
import com.yu.tpm.mapper.TpmCourseOfferingMapper;
import com.yu.tpm.mapper.TpmScheduleMapper;

/**
 * 排课冲突检测与拖拽目标时段冲突校验单元测试（A-9 拆出的 ScheduleConflictSupport）。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ScheduleConflictSupportTest
{
    @Mock
    private TpmScheduleMapper scheduleMapper;

    @Mock
    private TpmCourseOfferingMapper courseOfferingMapper;

    private TpmSchedule schedule(Long id, Long offeringId, Long classroomId, Long teacherId,
            Integer weekDay, Integer sp, Integer ep, Integer sw, Integer ew)
    {
        TpmSchedule s = new TpmSchedule();
        s.setScheduleId(id);
        s.setOfferingId(offeringId);
        s.setClassroomId(classroomId);
        s.setTeacherId(teacherId);
        s.setWeekDay(weekDay);
        s.setStartPeriod(sp);
        s.setEndPeriod(ep);
        s.setStartWeek(sw);
        s.setEndWeek(ew);
        return s;
    }

    private StudentScheduleSlot slot(Long studentId, Long offeringId, Long scheduleId, int day,
            int sp, int ep, int sw, int ew, String courseName)
    {
        StudentScheduleSlot s = new StudentScheduleSlot();
        s.setStudentId(studentId);
        s.setOfferingId(offeringId);
        s.setScheduleId(scheduleId);
        s.setWeekDay(day);
        s.setStartPeriod(sp);
        s.setEndPeriod(ep);
        s.setStartWeek(sw);
        s.setEndWeek(ew);
        s.setCourseName(courseName);
        return s;
    }

    @Test
    @DisplayName("detectSemesterConflicts：无排课且无学生课表槽时返回空列表")
    void detectSemesterConflicts_nullSafe()
    {
        when(scheduleMapper.selectSchedulesBySemester(1L)).thenReturn(null);
        when(scheduleMapper.selectStudentScheduleSlotsBySemester(1L)).thenReturn(null);

        assertTrue(ScheduleConflictSupport.detectSemesterConflicts(scheduleMapper, 1L).isEmpty());
    }

    @Test
    @DisplayName("detectSemesterConflicts：同教师同日重叠报教师冲突，空星期排课被跳过")
    void detectSemesterConflicts_teacherConflictAndSkipNullWeekDay()
    {
        TpmSchedule first = schedule(1L, 10L, null, 7L, 1, 1, 2, 1, 16);
        TpmSchedule second = schedule(2L, 20L, null, 7L, 1, 2, 3, 1, 16);
        second.setCourseName("课程B");
        TpmSchedule noDay = schedule(3L, 30L, null, 7L, null, 1, 2, 1, 16);
        when(scheduleMapper.selectSchedulesBySemester(1L)).thenReturn(List.of(first, second, noDay));
        when(scheduleMapper.selectStudentScheduleSlotsBySemester(1L)).thenReturn(new ArrayList<>());

        List<ScheduleConflict> conflicts = ScheduleConflictSupport.detectSemesterConflicts(scheduleMapper, 1L);

        assertEquals(1, conflicts.size());
        ScheduleConflict c = conflicts.get(0);
        assertEquals(ScheduleConflictSupport.TEACHER_CONFLICT, c.getConflictType());
        assertEquals("未知课程", c.getCourseName1());
        assertEquals("课程B", c.getCourseName2());
        assertEquals("未分配", c.getClassroomName());
        assertEquals("周一 第1-2节 第1-16周", c.getTimeDesc());
        assertTrue(c.getMessage().contains("教师冲突"));
    }

    @Test
    @DisplayName("detectSemesterConflicts：学生名单冲突按排课对去重，空排课ID按0归一")
    void detectSemesterConflicts_studentConflictDedup()
    {
        when(scheduleMapper.selectSchedulesBySemester(1L)).thenReturn(new ArrayList<>());
        // studentId 为空的行被过滤；同一排课对（0-5）由学生101与102重复命中，仅报告一次
        StudentScheduleSlot noStudent = slot(null, 10L, null, 1, 1, 2, 1, 16, "A");
        when(scheduleMapper.selectStudentScheduleSlotsBySemester(1L)).thenReturn(List.of(
                noStudent,
                slot(101L, 10L, null, 3, 1, 2, 1, 16, null),
                slot(101L, 20L, 5L, 3, 1, 2, 1, 16, "B"),
                slot(102L, 10L, null, 3, 1, 2, 1, 16, null),
                slot(102L, 20L, 5L, 3, 1, 2, 1, 16, "B")));

        List<ScheduleConflict> conflicts = ScheduleConflictSupport.detectSemesterConflicts(scheduleMapper, 1L);

        assertEquals(1, conflicts.size());
        ScheduleConflict c = conflicts.get(0);
        assertEquals(ScheduleConflictSupport.CLASS_CONFLICT, c.getConflictType());
        assertEquals("未知课程", c.getCourseName1());
        assertEquals("B", c.getCourseName2());
        assertEquals("学生[101]", c.getClassroomName());
        assertTrue(c.getMessage().contains("班级冲突"));
        assertEquals(null, c.getScheduleId1());
        assertEquals(5L, c.getScheduleId2());
    }

    @Test
    @DisplayName("checkTargetSlotConflicts：排课不存在与参数非法均抛业务异常")
    void checkTargetSlotConflicts_invalidBaseAndParams()
    {
        when(scheduleMapper.selectTpmScheduleByScheduleId(1L)).thenReturn(null);
        ServiceException missing = assertThrows(ServiceException.class,
                () -> ScheduleConflictSupport.checkTargetSlotConflicts(scheduleMapper, courseOfferingMapper,
                        1L, 1, 1, 2));
        assertTrue(missing.getMessage().contains("排课记录不存在"));

        TpmSchedule base = schedule(2L, null, null, null, 1, 1, 2, 1, 16);
        when(scheduleMapper.selectTpmScheduleByScheduleId(2L)).thenReturn(base);
        assertThrows(ServiceException.class,
                () -> ScheduleConflictSupport.checkTargetSlotConflicts(scheduleMapper, courseOfferingMapper,
                        2L, 0, 1, 2));
        assertThrows(ServiceException.class,
                () -> ScheduleConflictSupport.checkTargetSlotConflicts(scheduleMapper, courseOfferingMapper,
                        2L, 1, null, 2));
    }

    @Test
    @DisplayName("checkTargetSlotConflicts：无开课信息且无教室时不产生冲突")
    void checkTargetSlotConflicts_minimalBaseNoConflicts()
    {
        TpmSchedule base = schedule(3L, null, null, null, 1, 1, 2, 1, 16);
        when(scheduleMapper.selectTpmScheduleByScheduleId(3L)).thenReturn(base);

        List<ScheduleConflict> conflicts = ScheduleConflictSupport.checkTargetSlotConflicts(
                scheduleMapper, courseOfferingMapper, 3L, 1, 1, 2);

        assertTrue(conflicts.isEmpty());
    }

    @Test
    @DisplayName("checkTargetSlotConflicts：教室/教师/学生三类占用均生成冲突明细")
    void checkTargetSlotConflicts_threeConflictTypes()
    {
        TpmSchedule base = schedule(100L, 50L, 5L, null, 1, 1, 2, 1, 16);
        when(scheduleMapper.selectTpmScheduleByScheduleId(100L)).thenReturn(base);

        TpmCourseOffering offering = new TpmCourseOffering();
        offering.setOfferingId(50L);
        offering.setCourseName("高数");
        offering.setTeacherId(7L);
        offering.setSemesterId(3L);
        when(courseOfferingMapper.selectTpmCourseOfferingByOfferingId(50L)).thenReturn(offering);

        TpmSchedule self = schedule(100L, 50L, 5L, 7L, 1, 1, 2, 1, 16);
        TpmSchedule otherWeek = schedule(101L, 60L, 5L, 8L, 1, 1, 2, 20, 22);
        TpmSchedule roomConflict = schedule(102L, 61L, 5L, 9L, 1, 1, 2, 1, 16);
        when(scheduleMapper.selectByClassroomAndTimeWithInfo(5L, 1, 1, 2))
                .thenReturn(List.of(self, otherWeek, roomConflict));

        TpmSchedule teacherOtherWeek = schedule(103L, 62L, 6L, 7L, 1, 1, 2, 30, 32);
        TpmSchedule teacherConflict = schedule(104L, 63L, 8L, 7L, 1, 1, 2, 1, 16);
        teacherConflict.setClassroomName("X101");
        when(scheduleMapper.selectByTeacherAndTime(7L, 1, 1, 2))
                .thenReturn(List.of(self, teacherOtherWeek, teacherConflict));

        StudentScheduleSlot s1 = slot(9L, 70L, 200L, 1, 1, 2, 1, 16, null);
        StudentScheduleSlot s2 = slot(10L, 70L, 200L, 1, 1, 2, 1, 16, null);
        StudentScheduleSlot s3 = slot(11L, 71L, null, 1, 1, 2, 1, 16, "英语");
        when(scheduleMapper.selectStudentSlotsByOfferingInWindow(50L, 3L, 1, 1, 2, 1, 16))
                .thenReturn(List.of(s1, s2, s3));

        List<ScheduleConflict> conflicts = ScheduleConflictSupport.checkTargetSlotConflicts(
                scheduleMapper, courseOfferingMapper, 100L, 1, 1, 2);

        assertEquals(4, conflicts.size(), "教室1 + 教师1 + 学生按排课去重2");

        ScheduleConflict room = conflicts.stream()
                .filter(c -> ScheduleConflictSupport.CLASSROOM_CONFLICT.equals(c.getConflictType()))
                .findFirst().orElseThrow();
        assertEquals("高数", room.getCourseName1());
        assertEquals("该时段已排课程", room.getCourseName2());
        assertEquals("教室ID 5", room.getClassroomName());
        assertEquals("周一 第1-2节 第1-16周", room.getTimeDesc());
        assertTrue(room.getMessage().contains("教室冲突"));

        ScheduleConflict teacher = conflicts.stream()
                .filter(c -> ScheduleConflictSupport.TEACHER_CONFLICT.equals(c.getConflictType()))
                .findFirst().orElseThrow();
        assertEquals("其他课程", teacher.getCourseName2());
        assertEquals("X101", teacher.getClassroomName());
        assertTrue(teacher.getMessage().contains("教师冲突"));

        List<ScheduleConflict> classConflicts = conflicts.stream()
                .filter(c -> ScheduleConflictSupport.CLASS_CONFLICT.equals(c.getConflictType()))
                .toList();
        assertEquals(2, classConflicts.size());
        assertTrue(classConflicts.stream().anyMatch(c -> "学生[9]".equals(c.getClassroomName())
                && "其他课程".equals(c.getCourseName2())));
        assertTrue(classConflicts.stream().anyMatch(c -> "学生[11]".equals(c.getClassroomName())
                && "英语".equals(c.getCourseName2())));
    }

    @Test
    @DisplayName("checkTargetSlotConflicts：开课存在但缺课程名/教师/学期时兜底且占用为空不报错")
    void checkTargetSlotConflicts_nullOccupantsAndFallbackCourseName()
    {
        TpmSchedule base = schedule(200L, 51L, 5L, null, 1, 1, 2, 1, 16);
        when(scheduleMapper.selectTpmScheduleByScheduleId(200L)).thenReturn(base);
        TpmCourseOffering offering = new TpmCourseOffering();
        offering.setOfferingId(51L);
        offering.setCourseName(null);
        when(courseOfferingMapper.selectTpmCourseOfferingByOfferingId(51L)).thenReturn(offering);
        when(scheduleMapper.selectByClassroomAndTimeWithInfo(5L, 1, 1, 2)).thenReturn(null);

        assertTrue(ScheduleConflictSupport.checkTargetSlotConflicts(
                scheduleMapper, courseOfferingMapper, 200L, 1, 1, 2).isEmpty());

        TpmSchedule baseNoOffering = schedule(201L, null, null, null, 1, 1, 2, 1, 16);
        when(scheduleMapper.selectTpmScheduleByScheduleId(201L)).thenReturn(baseNoOffering);
        assertTrue(ScheduleConflictSupport.checkTargetSlotConflicts(
                scheduleMapper, courseOfferingMapper, 201L, 1, 1, 2).isEmpty());
    }

    @Test
    @DisplayName("validateSlotParams 与 formatSlot：星期/节次边界校验与时段文案兜底")
    void validateSlotParams_andFormatSlot()
    {
        ScheduleConflictSupport.validateSlotParams(1, 1, 2);
        ScheduleConflictSupport.validateSlotParams(7, 2, 2);

        assertTrue(assertThrows(ServiceException.class,
                () -> ScheduleConflictSupport.validateSlotParams(null, 1, 2)).getMessage().contains("星期参数非法"));
        assertTrue(assertThrows(ServiceException.class,
                () -> ScheduleConflictSupport.validateSlotParams(8, 1, 2)).getMessage().contains("星期参数非法"));
        assertTrue(assertThrows(ServiceException.class,
                () -> ScheduleConflictSupport.validateSlotParams(1, 3, 2)).getMessage().contains("节次窗口非法"));
        assertTrue(assertThrows(ServiceException.class,
                () -> ScheduleConflictSupport.validateSlotParams(1, 1, null)).getMessage().contains("节次窗口非法"));

        assertEquals("周一 第1-2节 第1-16周", ScheduleConflictSupport.formatSlot(1, 1, 2, 1, 16));
        assertEquals("周日 第2-2节 第3-4周", ScheduleConflictSupport.formatSlot(7, 2, 2, 3, 4));
        assertEquals("星期0 第0-0节 第0-0周", ScheduleConflictSupport.formatSlot(0, null, null, null, null));
        assertEquals("星期9 第1-2节 第1-2周", ScheduleConflictSupport.formatSlot(9, 1, 2, 1, 2));
    }
}
