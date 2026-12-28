package com.yu.tpm.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.brm.domain.BrmClassroom;
import com.yu.brm.facade.BrmCollaborationFacade;
import com.yu.tpm.domain.TpmSchedule;
import com.yu.tpm.domain.dto.AvailableClassroom;
import com.yu.tpm.mapper.TpmScheduleMapper;

/**
 * 教室可用性判定与贪心分配单元测试（A-9 拆出的 ScheduleClassroomSupport）。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ScheduleClassroomSupportTest
{
    @Mock
    private TpmScheduleMapper scheduleMapper;

    @Mock
    private BrmCollaborationFacade classroomService;

    private TpmSchedule occupied(int startWeek, int endWeek)
    {
        TpmSchedule s = new TpmSchedule();
        s.setStartWeek(startWeek);
        s.setEndWeek(endWeek);
        return s;
    }

    private BrmClassroom classroom(long id, String name, String building, int cap, String typeName)
    {
        BrmClassroom cr = new BrmClassroom();
        cr.setClassroomId(id);
        cr.setClassroomName(name);
        cr.setBuildingName(building);
        cr.setCapacity(cap);
        cr.setTypeName(typeName);
        return cr;
    }

    @Test
    @DisplayName("canAssignClassroom：无占用或周次不重叠时可用，周次重叠时不可用")
    void canAssignClassroom_weekOverlap()
    {
        when(scheduleMapper.selectByClassroomAndTime(5L, 1, 1, 2)).thenReturn(null);
        assertTrue(ScheduleClassroomSupport.canAssignClassroom(scheduleMapper, 5L, 1, 1, 2, 1, 16));

        when(scheduleMapper.selectByClassroomAndTime(5L, 1, 1, 2)).thenReturn(new ArrayList<>());
        assertTrue(ScheduleClassroomSupport.canAssignClassroom(scheduleMapper, 5L, 1, 1, 2, 1, 16));

        when(scheduleMapper.selectByClassroomAndTime(6L, 1, 1, 2)).thenReturn(List.of(occupied(10, 16)));
        assertTrue(ScheduleClassroomSupport.canAssignClassroom(scheduleMapper, 6L, 1, 1, 2, 1, 8),
                "既有排课在第10-16周，查询第1-8周不冲突");

        assertFalse(ScheduleClassroomSupport.canAssignClassroom(scheduleMapper, 6L, 1, 1, 2, 8, 12),
                "周次区间[8,12]与[10,16]重叠应判不可用");
    }

    @Test
    @DisplayName("findAvailableClassrooms：过滤被占用教室并映射展示字段")
    void findAvailableClassrooms_filtersAndMaps()
    {
        when(classroomService.selectClassroomsByMinCapacity(30)).thenReturn(List.of(
                classroom(5L, "A101", "一教", 40, "普通"),
                classroom(6L, "B201", "二教", 50, "机房")));
        when(scheduleMapper.selectByClassroomAndTime(5L, 1, 1, 2)).thenReturn(List.of(occupied(1, 16)));
        when(scheduleMapper.selectByClassroomAndTime(6L, 1, 1, 2)).thenReturn(null);

        List<AvailableClassroom> available = ScheduleClassroomSupport.findAvailableClassrooms(
                scheduleMapper, classroomService, 30, 1, 1, 2, 1, 16);

        assertEquals(1, available.size());
        AvailableClassroom ac = available.get(0);
        assertEquals(6L, ac.getClassroomId());
        assertEquals("B201", ac.getClassroomName());
        assertEquals("二教", ac.getBuildingName());
        assertEquals(50, ac.getCapacity());
        assertEquals("机房", ac.getClassroomTypeName());
    }

    @Test
    @DisplayName("autoAssignClassrooms：无未分配排课时安全返回空统计")
    void autoAssignClassrooms_noUnassigned()
    {
        when(scheduleMapper.selectUnassignedSchedules(1L)).thenReturn(null);

        Map<String, Object> result = ScheduleClassroomSupport.autoAssignClassrooms(
                scheduleMapper, classroomService, 1L, 30);

        assertEquals(0, result.get("successCount"));
        assertEquals(0, result.get("failCount"));
        assertEquals("没有未分配教室的排课记录", result.get("message"));

        when(scheduleMapper.selectUnassignedSchedules(2L)).thenReturn(new ArrayList<>());
        Map<String, Object> result2 = ScheduleClassroomSupport.autoAssignClassrooms(
                scheduleMapper, classroomService, 2L, 30);
        assertEquals("没有未分配教室的排课记录", result2.get("message"));
    }

    @Test
    @DisplayName("autoAssignClassrooms：大课优先分配最小可用教室，无可用教室记失败原因")
    void autoAssignClassrooms_successAndFailureReasons()
    {
        TpmSchedule first = new TpmSchedule();
        first.setScheduleId(11L);
        first.setCourseName("高等数学");
        first.setMaxStudents(30);
        first.setWeekDay(1);
        first.setStartPeriod(1);
        first.setEndPeriod(2);
        first.setStartWeek(1);
        first.setEndWeek(16);

        TpmSchedule second = new TpmSchedule();
        second.setScheduleId(12L);
        second.setCourseName(null);
        second.setMaxStudents(null);
        second.setWeekDay(3);
        second.setStartPeriod(3);
        second.setEndPeriod(4);
        second.setStartWeek(1);
        second.setEndWeek(16);

        when(scheduleMapper.selectUnassignedSchedules(1L)).thenReturn(List.of(first, second));
        when(classroomService.selectClassroomsByMinCapacity(30))
                .thenReturn(List.of(classroom(5L, "A101", "一教", 40, "普通")));
        when(classroomService.selectClassroomsByMinCapacity(25))
                .thenReturn(List.of(classroom(5L, "A101", "一教", 40, "普通")));
        when(scheduleMapper.selectByClassroomAndTime(eq(5L), eq(1), eq(1), eq(2))).thenReturn(null);
        when(scheduleMapper.selectByClassroomAndTime(eq(5L), eq(3), eq(3), eq(4)))
                .thenReturn(List.of(occupied(1, 16)));

        Map<String, Object> result = ScheduleClassroomSupport.autoAssignClassrooms(
                scheduleMapper, classroomService, 1L, 25);

        assertEquals(1, result.get("successCount"));
        assertEquals(1, result.get("failCount"));
        assertEquals(2, result.get("totalCount"));
        assertEquals("自动分配完成：成功1条，失败1条", result.get("message"));
        @SuppressWarnings("unchecked")
        List<String> failReasons = (List<String>) result.get("failReasons");
        assertEquals(1, failReasons.size());
        assertTrue(failReasons.get(0).contains("排课ID[12]（未知）：无满足容量>= 25且时间可用的教室"));

        ArgumentCaptor<TpmSchedule> captor = ArgumentCaptor.forClass(TpmSchedule.class);
        verify(scheduleMapper).updateTpmSchedule(captor.capture());
        TpmSchedule update = captor.getValue();
        assertEquals(11L, update.getScheduleId());
        assertEquals(5L, update.getClassroomId());
        assertEquals("auto", update.getScheduleType());
    }
}
