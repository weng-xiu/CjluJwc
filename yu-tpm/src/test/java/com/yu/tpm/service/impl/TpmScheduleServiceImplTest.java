package com.yu.tpm.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.common.exception.ServiceException;
import com.yu.tpm.domain.TpmCourseOffering;
import com.yu.tpm.domain.TpmSchedule;
import com.yu.tpm.mapper.TpmCourseOfferingMapper;
import com.yu.tpm.mapper.TpmScheduleMapper;
import com.yu.tpm.service.impl.ScheduleOptimizationServiceImpl;

/**
 * 排课服务单元测试（G5 覆盖率爬坡 · V6.58）。
 *
 * <p>纯 Mockito 隔离排课/开课 Mapper 与排课优化服务，覆盖教室冲突、教师冲突、
 * 编辑排除自身与星期/周次不重叠放行。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TpmScheduleServiceImplTest {

    private static final Long SCHEDULE_ID = 71L;
    private static final Long OFFERING_ID = 81L;

    @Mock
    private TpmScheduleMapper tpmScheduleMapper;

    @Mock
    private TpmCourseOfferingMapper tpmCourseOfferingMapper;

    @Mock
    private ScheduleOptimizationServiceImpl scheduleOptimizationService;

    @InjectMocks
    private TpmScheduleServiceImpl service;

    @BeforeEach
    void setUp() {
        when(tpmScheduleMapper.insertTpmSchedule(any())).thenReturn(1);
        when(tpmScheduleMapper.updateTpmSchedule(any())).thenReturn(1);
        when(tpmScheduleMapper.deleteTpmScheduleByScheduleId(any())).thenReturn(1);
        when(tpmScheduleMapper.deleteTpmScheduleByScheduleIds(any())).thenReturn(2);
        when(scheduleOptimizationService.canAssignClassroom(any(), any(), any(), any(), any(), any()))
                .thenReturn(true);
    }

    private TpmSchedule schedule() {
        TpmSchedule s = new TpmSchedule();
        s.setScheduleId(SCHEDULE_ID);
        s.setOfferingId(OFFERING_ID);
        s.setClassroomId(101L);
        s.setWeekDay(3);
        s.setStartPeriod(1);
        s.setEndPeriod(2);
        s.setStartWeek(1);
        s.setEndWeek(16);
        return s;
    }

    private TpmSchedule other(Long id, int startWeek, int endWeek) {
        TpmSchedule s = schedule();
        s.setScheduleId(id);
        s.setStartWeek(startWeek);
        s.setEndWeek(endWeek);
        return s;
    }

    @Test
    @DisplayName("详情、列表、学生课表与删除直通 Mapper")
    void delegates() {
        when(tpmScheduleMapper.selectTpmScheduleByScheduleId(SCHEDULE_ID)).thenReturn(schedule());
        when(tpmScheduleMapper.selectTpmScheduleList(any())).thenReturn(Collections.singletonList(schedule()));
        when(tpmScheduleMapper.selectStudentScheduleList(200L, 7L)).thenReturn(Collections.singletonList(schedule()));

        assertEquals(SCHEDULE_ID, service.selectTpmScheduleByScheduleId(SCHEDULE_ID).getScheduleId());
        assertEquals(1, service.selectTpmScheduleList(new TpmSchedule()).size());
        assertEquals(1, service.selectStudentScheduleList(200L, 7L).size());
        assertEquals(1, service.deleteTpmScheduleByScheduleId(SCHEDULE_ID));
        assertEquals(2, service.deleteTpmScheduleByScheduleIds(new Long[] { 1L, 2L }));
    }

    @Test
    @DisplayName("新增：时间要素不全时跳过冲突校验，写创建时间")
    void insertIncompleteTime() {
        TpmSchedule s = schedule();
        s.setClassroomId(null);
        s.setOfferingId(null);

        assertEquals(1, service.insertTpmSchedule(s));

        assertNotNull(s.getCreateTime());
        verify(scheduleOptimizationService, never()).canAssignClassroom(any(), any(), any(), any(), any(), any());
        verify(tpmScheduleMapper, never()).selectByClassroomAndTime(any(), any(), any(), any());
    }

    @Test
    @DisplayName("新增：教室可用时不回查占用列表")
    void insertClassroomAvailable() {
        TpmSchedule s = schedule();
        s.setOfferingId(null);

        assertEquals(1, service.insertTpmSchedule(s));

        verify(tpmScheduleMapper, never()).selectByClassroomAndTime(any(), any(), any(), any());
    }

    @Test
    @DisplayName("新增：教室不可用且周次重叠时拒绝")
    void insertClassroomConflict() {
        when(scheduleOptimizationService.canAssignClassroom(any(), any(), any(), any(), any(), any()))
                .thenReturn(false);
        when(tpmScheduleMapper.selectByClassroomAndTime(any(), any(), any(), any()))
                .thenReturn(Collections.singletonList(other(99L, 8, 20)));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.insertTpmSchedule(schedule()));
        assertTrue(ex.getMessage().contains("教室冲突"));
    }

    @Test
    @DisplayName("新增：教室不可用但周次不重叠或占用列表为空时放行")
    void insertClassroomNoRealConflict() {
        when(scheduleOptimizationService.canAssignClassroom(any(), any(), any(), any(), any(), any()))
                .thenReturn(false);
        TpmSchedule s = schedule();
        s.setOfferingId(null);

        when(tpmScheduleMapper.selectByClassroomAndTime(any(), any(), any(), any()))
                .thenReturn(Collections.singletonList(other(99L, 20, 30)));
        assertEquals(1, service.insertTpmSchedule(s));

        when(tpmScheduleMapper.selectByClassroomAndTime(any(), any(), any(), any())).thenReturn(null);
        assertEquals(1, service.insertTpmSchedule(s));

        when(tpmScheduleMapper.selectByClassroomAndTime(any(), any(), any(), any()))
                .thenReturn(Collections.emptyList());
        assertEquals(1, service.insertTpmSchedule(s));
    }

    @Test
    @DisplayName("新增：教师在该时间段已有其他排课时拒绝")
    void insertTeacherConflict() {
        TpmCourseOffering offering = new TpmCourseOffering();
        offering.setTeacherId(300L);
        when(tpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId(OFFERING_ID)).thenReturn(offering);
        when(tpmScheduleMapper.selectByTeacherAndTime(anyLong(), anyInt(), anyInt(), anyInt()))
                .thenReturn(Collections.singletonList(other(99L, 1, 16)));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.insertTpmSchedule(schedule()));
        assertTrue(ex.getMessage().contains("教师冲突"));
    }

    @Test
    @DisplayName("新增：开课或教师为空、教师占用列表为空或周次不重叠时放行")
    void insertTeacherNoConflict() {
        assertEquals(1, service.insertTpmSchedule(schedule()));

        TpmCourseOffering noTeacher = new TpmCourseOffering();
        when(tpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId(OFFERING_ID)).thenReturn(noTeacher);
        assertEquals(1, service.insertTpmSchedule(schedule()));

        TpmCourseOffering offering = new TpmCourseOffering();
        offering.setTeacherId(300L);
        when(tpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId(OFFERING_ID)).thenReturn(offering);
        when(tpmScheduleMapper.selectByTeacherAndTime(anyLong(), anyInt(), anyInt(), anyInt())).thenReturn(null);
        assertEquals(1, service.insertTpmSchedule(schedule()));

        when(tpmScheduleMapper.selectByTeacherAndTime(anyLong(), anyInt(), anyInt(), anyInt()))
                .thenReturn(Collections.singletonList(other(99L, 20, 30)));
        assertEquals(1, service.insertTpmSchedule(schedule()));
    }

    @Test
    @DisplayName("修改：教室与教师占用命中自身时跳过，写更新时间")
    void updateExcludesSelf() {
        when(scheduleOptimizationService.canAssignClassroom(any(), any(), any(), any(), any(), any()))
                .thenReturn(false);
        when(tpmScheduleMapper.selectByClassroomAndTime(any(), any(), any(), any()))
                .thenReturn(Collections.singletonList(other(SCHEDULE_ID, 1, 16)));
        TpmCourseOffering offering = new TpmCourseOffering();
        offering.setTeacherId(300L);
        when(tpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId(OFFERING_ID)).thenReturn(offering);
        when(tpmScheduleMapper.selectByTeacherAndTime(anyLong(), anyInt(), anyInt(), anyInt()))
                .thenReturn(Collections.singletonList(other(SCHEDULE_ID, 1, 16)));

        TpmSchedule s = schedule();
        assertEquals(1, service.updateTpmSchedule(s));
        assertNotNull(s.getUpdateTime());
    }

    @Test
    @DisplayName("修改：其他排课占用教室时拒绝")
    void updateClassroomConflict() {
        when(scheduleOptimizationService.canAssignClassroom(any(), any(), any(), any(), any(), any()))
                .thenReturn(false);
        when(tpmScheduleMapper.selectByClassroomAndTime(any(), any(), any(), any()))
                .thenReturn(Collections.singletonList(other(99L, 1, 16)));

        assertThrows(ServiceException.class, () -> service.updateTpmSchedule(schedule()));
    }

    @Test
    @DisplayName("修改：其他排课占用教师时拒绝")
    void updateTeacherConflict() {
        TpmCourseOffering offering = new TpmCourseOffering();
        offering.setTeacherId(300L);
        when(tpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId(OFFERING_ID)).thenReturn(offering);
        when(tpmScheduleMapper.selectByTeacherAndTime(anyLong(), anyInt(), anyInt(), anyInt()))
                .thenReturn(Collections.singletonList(other(99L, 1, 16)));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.updateTpmSchedule(schedule()));
        assertTrue(ex.getMessage().contains("教师冲突"));
    }

    @Test
    @DisplayName("新增：时间要素逐项缺失时均跳过冲突校验")
    void insertPartialTimeVariants() {
        TpmSchedule noWeekDay = schedule();
        noWeekDay.setWeekDay(null);
        TpmSchedule noStartPeriod = schedule();
        noStartPeriod.setStartPeriod(null);
        TpmSchedule noEndPeriod = schedule();
        noEndPeriod.setEndPeriod(null);
        TpmSchedule noStartWeek = schedule();
        noStartWeek.setStartWeek(null);
        TpmSchedule noEndWeek = schedule();
        noEndWeek.setEndWeek(null);

        assertEquals(1, service.insertTpmSchedule(noWeekDay));
        assertEquals(1, service.insertTpmSchedule(noStartPeriod));
        assertEquals(1, service.insertTpmSchedule(noEndPeriod));
        assertEquals(1, service.insertTpmSchedule(noStartWeek));
        assertEquals(1, service.insertTpmSchedule(noEndWeek));

        verify(scheduleOptimizationService, never()).canAssignClassroom(any(), any(), any(), any(), any(), any());
        verify(tpmScheduleMapper, never()).selectByClassroomAndTime(any(), any(), any(), any());
    }
}
