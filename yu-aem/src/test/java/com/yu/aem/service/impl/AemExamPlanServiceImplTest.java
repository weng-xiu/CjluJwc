package com.yu.aem.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Date;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.aem.domain.AemExamPlan;
import com.yu.aem.mapper.AemExamInvigilationMapper;
import com.yu.aem.mapper.AemExamPlanMapper;
import com.yu.aem.mapper.AemExamSeatMapper;
import com.yu.brm.facade.BrmCollaborationFacade;
import com.yu.common.exception.ServiceException;

/**
 * 考试安排冲突检测服务层测试，重点锁定非法时间不得跳过冲突检测。
 */
@ExtendWith(MockitoExtension.class)
class AemExamPlanServiceImplTest
{
    @Mock
    private AemExamPlanMapper aemExamPlanMapper;
    @Mock
    private AemExamSeatMapper aemExamSeatMapper;
    @Mock
    private AemExamInvigilationMapper aemExamInvigilationMapper;
    @Mock
    private BrmCollaborationFacade brmClassroomService;
    @InjectMocks
    private AemExamPlanServiceImpl service;

    private AemExamPlan plan(Long id, Date date, String start, String end)
    {
        AemExamPlan plan = new AemExamPlan();
        plan.setExamId(id);
        plan.setExamName("考试" + id);
        plan.setExamDate(date);
        plan.setStartTime(start);
        plan.setEndTime(end);
        return plan;
    }

    private Date date(int day)
    {
        return new GregorianCalendar(2026, GregorianCalendar.JANUARY, day).getTime();
    }

    @Test
    @DisplayName("非法HH:mm：冲突检测明确失败且不查询占用数据")
    void detectConflicts_invalidTimeFailsClosed()
    {
        when(aemExamPlanMapper.selectBySemesterForConflict(3L)).thenReturn(List.of(
                plan(1L, date(1), "09:00", "10:00"),
                plan(2L, date(2), "9:00", "10:00")));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.detectExamConflicts(3L));
        assertTrue(ex.getMessage().contains("HH:mm"));
        verifyNoInteractions(aemExamSeatMapper, aemExamInvigilationMapper);
    }

    @Test
    @DisplayName("开始时间不早于结束时间：冲突检测明确失败")
    void detectConflicts_reversedTimeFailsClosed()
    {
        when(aemExamPlanMapper.selectBySemesterForConflict(3L)).thenReturn(List.of(
                plan(1L, date(1), "10:00", "09:00"),
                plan(2L, date(1), "09:00", "10:00")));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.detectExamConflicts(3L));
        assertTrue(ex.getMessage().contains("开始时间必须早于结束时间"));
        verifyNoInteractions(aemExamSeatMapper, aemExamInvigilationMapper);
    }

    @Test
    @DisplayName("合法重叠时间：仍按教室、学生、监考教师三类输出冲突")
    void detectConflicts_validOverlapRemainsDetected()
    {
        when(aemExamPlanMapper.selectBySemesterForConflict(3L)).thenReturn(List.of(
                plan(1L, date(1), "09:00", "10:30"),
                plan(2L, date(1), "10:00", "11:00")));
        when(aemExamSeatMapper.selectClassroomIdsByExamId(1L)).thenReturn(List.of(10L));
        when(aemExamSeatMapper.selectClassroomIdsByExamId(2L)).thenReturn(List.of(10L));
        when(aemExamSeatMapper.selectStudentIdsByExamId(1L)).thenReturn(List.of(100L));
        when(aemExamSeatMapper.selectStudentIdsByExamId(2L)).thenReturn(List.of(100L));
        when(aemExamInvigilationMapper.selectTeacherIdsByExamId(1L)).thenReturn(List.of(20L));
        when(aemExamInvigilationMapper.selectTeacherIdsByExamId(2L)).thenReturn(List.of(20L));

        List<Map<String, Object>> conflicts = service.detectExamConflicts(3L);

        assertEquals(3, conflicts.size());
        assertTrue(conflicts.stream().anyMatch(c -> "教室冲突".equals(c.get("conflictType"))));
        assertTrue(conflicts.stream().anyMatch(c -> "学生冲突".equals(c.get("conflictType"))));
        assertTrue(conflicts.stream().anyMatch(c -> "监考教师冲突".equals(c.get("conflictType"))));
    }
}
