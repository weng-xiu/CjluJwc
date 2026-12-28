package com.yu.tpm.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.brm.domain.BrmClassroom;
import com.yu.brm.facade.BrmCollaborationFacade;
import com.yu.common.exception.ServiceException;
import com.yu.tpm.domain.TpmSchedule;
import com.yu.tpm.domain.dto.SchedulableClassroom;
import com.yu.tpm.domain.dto.ScheduleCandidate;
import com.yu.tpm.mapper.TpmCourseOfferingMapper;
import com.yu.tpm.mapper.TpmScheduleMapper;
import com.yu.tpm.schedule.incremental.IncrementalRescheduler;

/**
 * 排课优化服务装配测试：多方案对比、教室委托、增量重排边界与 T5 拖拽调整。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ScheduleOptimizationServiceImplPlanDragTest
{
    @Mock
    private TpmScheduleMapper scheduleMapper;

    @Mock
    private BrmCollaborationFacade classroomService;

    @Mock
    private TpmCourseOfferingMapper courseOfferingMapper;

    @Spy
    private IncrementalRescheduler incrementalRescheduler = new IncrementalRescheduler();

    @InjectMocks
    private ScheduleOptimizationServiceImpl service;

    @BeforeEach
    void setUp()
    {
        ReflectionTestUtils.setField(service, "cfgDaysPerWeek", 5);
        ReflectionTestUtils.setField(service, "cfgPeriodsPerDay", 8);
        ReflectionTestUtils.setField(service, "cfgPeriodsPerSession", 2);
        ReflectionTestUtils.setField(service, "cfgTotalWeeks", 16);
        ReflectionTestUtils.setField(service, "defaultCapacity", 30);
        ReflectionTestUtils.setField(service, "cfgDefaultWeeklyHours", 2);
    }

    private ScheduleCandidate candidate(long offeringId, Integer maxStudents, Integer totalHours, Integer practiceHours)
    {
        ScheduleCandidate c = new ScheduleCandidate();
        c.setOfferingId(offeringId);
        c.setCourseName("课程" + offeringId);
        c.setMaxStudents(maxStudents);
        c.setTotalHours(totalHours);
        c.setPracticeHours(practiceHours);
        c.setCampusId(1L);
        return c;
    }

    private SchedulableClassroom room(long id, int capacity)
    {
        SchedulableClassroom r = new SchedulableClassroom();
        r.setClassroomId(id);
        r.setClassroomName("教室" + id);
        r.setCapacity(capacity);
        r.setTypeName("普通教室");
        r.setBuildingId(1L);
        r.setCampusId(1L);
        return r;
    }

    private BrmClassroom brmClassroom(long id, String name, String building, int cap, String typeName)
    {
        BrmClassroom cr = new BrmClassroom();
        cr.setClassroomId(id);
        cr.setClassroomName(name);
        cr.setBuildingName(building);
        cr.setCapacity(cap);
        cr.setTypeName(typeName);
        return cr;
    }

    private TpmSchedule schedule(Long id, Long offeringId, Long classroomId, Integer weekDay,
            Integer startPeriod, Integer endPeriod, Integer startWeek, Integer endWeek)
    {
        TpmSchedule s = new TpmSchedule();
        s.setScheduleId(id);
        s.setOfferingId(offeringId);
        s.setClassroomId(classroomId);
        s.setWeekDay(weekDay);
        s.setStartPeriod(startPeriod);
        s.setEndPeriod(endPeriod);
        s.setStartWeek(startWeek);
        s.setEndWeek(endWeek);
        return s;
    }

    @Test
    @DisplayName("F2-1 多方案对比：三种策略各试排一轮并按方案分排名")
    void compareSchedulePlans_ranksThreeStrategies()
    {
        when(courseOfferingMapper.selectOfferingsToSchedule(1L))
                .thenAnswer(inv -> new ArrayList<>(List.of(
                        candidate(10L, 40, 32, 0), candidate(20L, 30, 16, 4))));
        when(scheduleMapper.selectSchedulableClassrooms()).thenReturn(new ArrayList<>(List.of(room(5L, 100))));
        when(scheduleMapper.selectSchedulesBySemester(1L)).thenReturn(new ArrayList<>());
        when(scheduleMapper.selectForbiddenSlotsBySemester(1L)).thenReturn(new ArrayList<>());

        Map<String, Object> result = service.compareSchedulePlans(1L, 5, 8, 2, 16);

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> plans = (List<Map<String, Object>>) result.get("plans");
        assertEquals(3, plans.size());
        assertEquals("capacity", plans.get(0).get("strategy"));
        assertEquals(1, plans.get(0).get("rank"));
        assertEquals(2, plans.get(1).get("rank"));
        assertEquals(3, plans.get(2).get("rank"));
        assertEquals(2, plans.get(0).get("scheduledOfferings"));
        assertEquals(0, plans.get(0).get("failedOfferings"));
        assertEquals("capacity", result.get("bestStrategy"));
        assertEquals(3, ((Map<?, ?>) result.get("strategyMeta")).size());
        assertTrue(String.valueOf(result.get("message")).contains("已对比3个策略方案，推荐【capacity】"));
    }

    @Test
    @DisplayName("教室相关方法委托教室支撑类执行")
    void classroomDelegations()
    {
        when(scheduleMapper.selectByClassroomAndTime(5L, 1, 1, 2)).thenReturn(null);
        when(classroomService.selectClassroomsByMinCapacity(30))
                .thenReturn(List.of(brmClassroom(5L, "A101", "一教", 40, "普通")));
        when(scheduleMapper.selectUnassignedSchedules(9L)).thenReturn(null);

        assertTrue(service.canAssignClassroom(5L, 1, 1, 2, 1, 16));
        assertEquals(1, service.findAvailableClassrooms(30, 1, 1, 2, 1, 16).size());
        assertEquals("没有未分配教室的排课记录", service.autoAssignClassrooms(9L).get("message"));
    }

    @Test
    @DisplayName("增量重排：空开课集与无可重排候选安全返回或抛业务异常")
    void incrementalReschedule_emptyInputs()
    {
        ServiceException e = assertThrows(ServiceException.class,
                () -> service.incrementalReschedule(1L, null, true, null));
        assertTrue(e.getMessage().contains("需指定受影响的开课ID集合"));

        when(courseOfferingMapper.selectCandidatesByOfferingIds(anyList())).thenReturn(null);
        Map<String, Object> result = service.incrementalReschedule(1L, List.of(99L), true, null);
        assertEquals(0, result.get("rescheduledOfferings"));
        assertEquals("受影响开课集合中没有可重排的开课", result.get("message"));
    }

    @Test
    @DisplayName("增量重排：既有排课为空时预览重排不落库")
    void incrementalReschedule_nullExistingPreview()
    {
        when(courseOfferingMapper.selectCandidatesByOfferingIds(anyList()))
                .thenReturn(List.of(candidate(1L, 50, 32, 0)));
        when(scheduleMapper.selectSchedulableClassrooms()).thenReturn(List.of(room(5L, 100)));
        when(scheduleMapper.selectSchedulesBySemester(1L)).thenReturn(null);
        when(scheduleMapper.selectForbiddenSlotsBySemester(1L)).thenReturn(null);

        Map<String, Object> result = service.incrementalReschedule(1L, List.of(1L), true, null);

        assertEquals(1, result.get("rescheduledOfferings"));
        assertEquals(0, result.get("inserted"));
        assertTrue(String.valueOf(result.get("message")).contains("增量重排预览"));
        verify(scheduleMapper, never()).deleteTpmScheduleByScheduleIds(any());
        verify(scheduleMapper, never()).insertTpmSchedule(any());
    }

    @Test
    @DisplayName("增量重排：受影响旧排课缺少排课ID时跳过删除，仍落库新排课")
    void incrementalReschedule_affectedWithoutScheduleIdStillPersists()
    {
        when(courseOfferingMapper.selectCandidatesByOfferingIds(anyList()))
                .thenReturn(List.of(candidate(1L, 50, 32, 0)));
        when(scheduleMapper.selectSchedulableClassrooms()).thenReturn(List.of(room(5L, 100)));
        when(scheduleMapper.selectSchedulesBySemester(1L)).thenReturn(new ArrayList<>(List.of(
                schedule(null, 1L, 5L, 1, 2, 2, 1, 16),
                schedule(600L, 2L, 5L, 1, 1, 1, 1, 16))));
        when(scheduleMapper.selectForbiddenSlotsBySemester(1L)).thenReturn(new ArrayList<>());
        when(scheduleMapper.insertTpmSchedule(any(TpmSchedule.class))).thenReturn(1);

        Map<String, Object> result = service.incrementalReschedule(1L, List.of(1L), false, null);

        verify(scheduleMapper, never()).deleteTpmScheduleByScheduleIds(any());
        int inserted = (Integer) result.get("inserted");
        assertTrue(inserted > 0, "应写入重排后的排课记录");
        assertTrue(String.valueOf(result.get("message")).contains("增量重排：受影响开课1个"));
    }

    @Test
    @DisplayName("拖拽目标时段冲突检测：委托支撑类，排课不存在抛业务异常")
    void checkTargetSlotConflicts_delegates()
    {
        TpmSchedule base = schedule(2L, null, null, 1, 1, 2, 1, 16);
        when(scheduleMapper.selectTpmScheduleByScheduleId(1L)).thenReturn(null);
        when(scheduleMapper.selectTpmScheduleByScheduleId(2L)).thenReturn(base);

        assertThrows(ServiceException.class, () -> service.checkTargetSlotConflicts(1L, 1, 1, 2));
        assertTrue(service.checkTargetSlotConflicts(2L, 1, 1, 2).isEmpty());
    }

    @Test
    @DisplayName("拖拽调整：排课不存在或目标时段参数非法时拒绝")
    void applyDragAdjust_invalidBaseOrSlot()
    {
        when(scheduleMapper.selectTpmScheduleByScheduleId(1L)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.applyDragAdjust(1L, 2, 1, 2, false));

        TpmSchedule base = schedule(2L, null, null, 1, 1, 2, 1, 16);
        when(scheduleMapper.selectTpmScheduleByScheduleId(2L)).thenReturn(base);
        assertThrows(ServiceException.class, () -> service.applyDragAdjust(2L, 0, 1, 2, false));
    }

    @Test
    @DisplayName("拖拽调整：非强制模式存在冲突时返回冲突明细且不落库")
    void applyDragAdjust_conflictRejected()
    {
        TpmSchedule base = schedule(20L, null, 5L, 1, 1, 2, 1, 16);
        when(scheduleMapper.selectTpmScheduleByScheduleId(20L)).thenReturn(base);
        when(scheduleMapper.selectByClassroomAndTimeWithInfo(5L, 2, 1, 2))
                .thenReturn(List.of(schedule(21L, 30L, 5L, 2, 1, 2, 1, 16)));

        Map<String, Object> result = service.applyDragAdjust(20L, 2, 1, 2, false);

        assertEquals(Boolean.FALSE, result.get("success"));
        assertEquals(1, ((List<?>) result.get("conflicts")).size());
        assertTrue(String.valueOf(result.get("message")).contains("目标时段存在 1 处冲突"));
        verify(scheduleMapper, never()).updateTpmSchedule(any());
    }

    @Test
    @DisplayName("拖拽调整：强制模式跳过冲突检测并保存，回传最新排课")
    void applyDragAdjust_forcePersists()
    {
        TpmSchedule base = schedule(22L, null, 5L, 1, 1, 2, 1, 16);
        TpmSchedule updated = schedule(22L, null, 5L, 2, 1, 2, 1, 16);
        when(scheduleMapper.selectTpmScheduleByScheduleId(22L)).thenReturn(base, updated);
        when(scheduleMapper.updateTpmSchedule(any(TpmSchedule.class))).thenReturn(1);

        Map<String, Object> result = service.applyDragAdjust(22L, 2, 1, 2, true);

        assertEquals(Boolean.TRUE, result.get("success"));
        assertEquals("调整成功", result.get("message"));
        assertEquals(updated, result.get("schedule"));
        assertTrue(((List<?>) result.get("conflicts")).isEmpty());
        ArgumentCaptor<TpmSchedule> captor = ArgumentCaptor.forClass(TpmSchedule.class);
        verify(scheduleMapper).updateTpmSchedule(captor.capture());
        TpmSchedule saved = captor.getValue();
        assertEquals(22L, saved.getScheduleId());
        assertEquals(2, saved.getWeekDay());
        assertEquals(1, saved.getStartPeriod());
        assertEquals(2, saved.getEndPeriod());
        assertNotNull(saved.getUpdateTime());
    }

    @Test
    @DisplayName("拖拽调整：非强制且无冲突时正常保存")
    void applyDragAdjust_nonForceNoConflictPersists()
    {
        TpmSchedule base = schedule(23L, null, null, 1, 1, 2, 1, 16);
        when(scheduleMapper.selectTpmScheduleByScheduleId(23L)).thenReturn(base);
        when(scheduleMapper.updateTpmSchedule(any(TpmSchedule.class))).thenReturn(1);

        Map<String, Object> result = service.applyDragAdjust(23L, 3, 1, 2, false);

        assertEquals(Boolean.TRUE, result.get("success"));
        assertEquals("调整成功", result.get("message"));
        verify(scheduleMapper).updateTpmSchedule(any(TpmSchedule.class));
    }
}
