package com.yu.aem.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.aem.domain.AemExamInvigilation;
import com.yu.aem.domain.AemExamPlan;
import com.yu.aem.domain.AemExamSeat;
import com.yu.aem.mapper.AemExamInvigilationMapper;
import com.yu.aem.mapper.AemExamPlanMapper;
import com.yu.aem.mapper.AemExamSeatMapper;
import com.yu.brm.domain.BrmClassroom;
import com.yu.brm.facade.BrmCollaborationFacade;
import com.yu.common.exception.ServiceException;

/**
 * 考试安排编排与级联维护测试（G5 覆盖率爬坡 · V6.36 · yu-aem）。
 *
 * <p>补齐冲突检测之外的真正写路径：① 详情聚合座位与监考；② 发布（状态 2）前必须已排座或已派监考，否则拒绝；
 * ③ 删除级联清理座位与监考（单删/批删同口径）；④ 自动编排按「考生名单 → 排除同时段占用教室 → 容量降序贪心拆分
 * → 逐教室隔列蛇形排座 → 置为已安排」执行，五类前置（无考试/无时间/无考生/无教室/容量不足）只返回提示不落库。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AemExamPlanServiceImplArrangeTest
{
    private static final Long EXAM_ID = 88L;

    private static final Long SEMESTER_ID = 2L;

    private static final Long COURSE_ID = 100L;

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

    @BeforeEach
    void setUp()
    {
        when(aemExamPlanMapper.insertAemExamPlan(any())).thenReturn(1);
        when(aemExamPlanMapper.updateAemExamPlan(any())).thenReturn(1);
        when(aemExamSeatMapper.batchInsert(any())).thenReturn(1);
    }

    @Test
    @DisplayName("查询与详情：详情聚合座位与监考，缺失返回 null")
    void queriesAndDetail()
    {
        AemExamPlan plan = plan();
        when(aemExamPlanMapper.selectAemExamPlanByExamId(EXAM_ID)).thenReturn(plan);
        List<AemExamSeat> seats = Collections.singletonList(new AemExamSeat());
        List<AemExamInvigilation> invs = Collections.singletonList(new AemExamInvigilation());
        when(aemExamSeatMapper.selectAemExamSeatList(any())).thenReturn(seats);
        when(aemExamInvigilationMapper.selectAemExamInvigilationList(any())).thenReturn(invs);

        assertEquals(plan, service.selectAemExamPlanByExamId(EXAM_ID));
        AemExamPlan detail = service.selectAemExamPlanDetail(EXAM_ID);
        assertSame(seats, detail.getSeats());
        assertSame(invs, detail.getInvigilations());

        when(aemExamPlanMapper.selectAemExamPlanByExamId(EXAM_ID)).thenReturn(null);
        assertNull(service.selectAemExamPlanDetail(EXAM_ID));
    }

    @Test
    @DisplayName("新增写入创建时间，普通修改写入更新时间")
    void insertsAndUpdates()
    {
        AemExamPlan plan = plan();
        assertEquals(1, service.insertAemExamPlan(plan));
        assertNotNull(plan.getCreateTime());

        plan.setPlanStatus("0");
        assertEquals(1, service.updateAemExamPlan(plan));
        assertNotNull(plan.getUpdateTime());
    }

    @Test
    @DisplayName("发布前未排座也未派监考时拒绝")
    void rejectsPublishWithoutArrange()
    {
        AemExamPlan plan = plan();
        plan.setPlanStatus("2");
        when(aemExamSeatMapper.selectAemExamSeatList(any())).thenReturn(Collections.emptyList());
        when(aemExamInvigilationMapper.selectAemExamInvigilationList(any())).thenReturn(Collections.emptyList());

        assertThrows(ServiceException.class, () -> service.updateAemExamPlan(plan));
        verify(aemExamPlanMapper, never()).updateAemExamPlan(any());
    }

    @Test
    @DisplayName("发布时已有监考即可放行")
    void allowsPublishWithInvigilations()
    {
        AemExamPlan plan = plan();
        plan.setPlanStatus("2");
        when(aemExamSeatMapper.selectAemExamSeatList(any())).thenReturn(Collections.emptyList());
        when(aemExamInvigilationMapper.selectAemExamInvigilationList(any()))
                .thenReturn(Collections.singletonList(new AemExamInvigilation()));

        assertEquals(1, service.updateAemExamPlan(plan));
    }

    @Test
    @DisplayName("删除级联清理座位与监考")
    void deletesCascade()
    {
        when(aemExamPlanMapper.deleteAemExamPlanByExamId(EXAM_ID)).thenReturn(1);
        when(aemExamPlanMapper.deleteAemExamPlanByExamIds(any())).thenReturn(2);

        assertEquals(1, service.deleteAemExamPlanByExamId(EXAM_ID));
        assertEquals(2, service.deleteAemExamPlanByExamIds(new Long[] { EXAM_ID, 99L }));

        verify(aemExamSeatMapper, org.mockito.Mockito.times(3)).deleteByExamId(any());
        verify(aemExamInvigilationMapper, org.mockito.Mockito.times(3)).deleteByExamId(any());
    }

    @Nested
    @DisplayName("自动编排")
    class AutoArrange
    {
        @Test
        @DisplayName("考试不存在返回提示")
        void returnsWhenExamMissing()
        {
            when(aemExamPlanMapper.selectAemExamPlanByExamId(EXAM_ID)).thenReturn(null);

            assertEquals("考试不存在", service.autoArrangeExam(EXAM_ID).get("message"));
        }

        @Test
        @DisplayName("缺考试日期或起止时间返回提示")
        void returnsWhenTimeMissing()
        {
            AemExamPlan plan = plan();
            plan.setStartTime(" ");
            when(aemExamPlanMapper.selectAemExamPlanByExamId(EXAM_ID)).thenReturn(plan);

            assertEquals("请先设置考试日期与起止时间", service.autoArrangeExam(EXAM_ID).get("message"));
        }

        @Test
        @DisplayName("无考生名单返回提示且不清空旧座位")
        void returnsWhenNoStudents()
        {
            when(aemExamPlanMapper.selectAemExamPlanByExamId(EXAM_ID)).thenReturn(plan());
            when(aemExamSeatMapper.selectStudentIdsByCourseAndSemester(COURSE_ID, SEMESTER_ID))
                    .thenReturn(new ArrayList<>());

            assertEquals("无考生名单", service.autoArrangeExam(EXAM_ID).get("message"));
            verify(aemExamSeatMapper, never()).deleteByExamId(any());
        }

        @Test
        @DisplayName("无可用教室（全部占用或容量非法）返回提示")
        void returnsWhenNoRoom()
        {
            when(aemExamPlanMapper.selectAemExamPlanByExamId(EXAM_ID)).thenReturn(plan());
            when(aemExamSeatMapper.selectStudentIdsByCourseAndSemester(COURSE_ID, SEMESTER_ID))
                    .thenReturn(new ArrayList<>(Collections.singletonList(1L)));
            when(aemExamSeatMapper.selectOccupiedClassroomIds(any(), any(), any(), any()))
                    .thenReturn(Collections.singletonList(10L));
            when(brmClassroomService.selectBrmClassroomList(any())).thenReturn(Arrays.asList(
                    room(10L, 50), room(11L, null), room(12L, 0)));

            assertTrue(String.valueOf(service.autoArrangeExam(EXAM_ID).get("message")).contains("无可用教室"));
        }

        @Test
        @DisplayName("可用教室总容量不足时返回具体人数")
        void returnsWhenCapacityInsufficient()
        {
            when(aemExamPlanMapper.selectAemExamPlanByExamId(EXAM_ID)).thenReturn(plan());
            when(aemExamSeatMapper.selectStudentIdsByCourseAndSemester(COURSE_ID, SEMESTER_ID))
                    .thenReturn(students(3));
            when(brmClassroomService.selectBrmClassroomList(any()))
                    .thenReturn(Collections.singletonList(room(10L, 2)));

            String message = String.valueOf(service.autoArrangeExam(EXAM_ID).get("message"));

            assertTrue(message.contains("总容量(2)不足"));
            verify(aemExamSeatMapper, never()).batchInsert(any());
        }

        @Test
        @DisplayName("13 名考生按容量降序拆到两个教室并蛇形隔列排座")
        void splitsAcrossRoomsAndArrangeSnake()
        {
            when(aemExamPlanMapper.selectAemExamPlanByExamId(EXAM_ID)).thenReturn(plan());
            when(aemExamSeatMapper.selectStudentIdsByCourseAndSemester(COURSE_ID, SEMESTER_ID))
                    .thenReturn(students(13));
            when(aemExamSeatMapper.selectOccupiedClassroomIds(any(), any(), any(), any()))
                    .thenReturn(Collections.singletonList(20L));
            when(brmClassroomService.selectBrmClassroomList(any())).thenReturn(Arrays.asList(
                    room(10L, 10), room(20L, 10), room(30L, 5)));

            Map<String, Object> result = service.autoArrangeExam(EXAM_ID);

            verify(aemExamSeatMapper).deleteByExamId(EXAM_ID);
            ArgumentCaptor<List<AemExamSeat>> captor = ArgumentCaptor.forClass(List.class);
            verify(aemExamSeatMapper).batchInsert(captor.capture());
            List<AemExamSeat> seats = captor.getValue();
            assertEquals(13, seats.size());
            // 座位号连续，学号升序，教室 20 被占用不参与
            assertEquals(1, seats.get(0).getSeatNumber());
            assertEquals(13, seats.get(12).getSeatNumber());
            assertEquals(1L, seats.get(0).getStudentId());
            assertEquals(10L, seats.get(0).getClassroomId());
            assertEquals(30L, seats.get(12).getClassroomId());
            assertTrue(seats.stream().noneMatch(s -> Long.valueOf(20L).equals(s.getClassroomId())));
            // 教室 10（容量 10）列数 ⌈√10⌉=4：首行 1,3,5,7；第二行反序 7,5,3,1
            assertEquals(1, seats.get(0).getRowNumber());
            assertEquals(1, seats.get(0).getColNumber());
            assertEquals(7, seats.get(3).getColNumber());
            assertEquals(2, seats.get(4).getRowNumber());
            assertEquals(7, seats.get(4).getColNumber());
            // 计划状态置为已安排
            ArgumentCaptor<AemExamPlan> planCaptor = ArgumentCaptor.forClass(AemExamPlan.class);
            verify(aemExamPlanMapper).updateAemExamPlan(planCaptor.capture());
            assertEquals("1", planCaptor.getValue().getPlanStatus());
            assertEquals(13, planCaptor.getValue().getTotalStudents());
            assertEquals(13, result.get("totalStudents"));
            assertEquals(2, result.get("roomCount"));
        }
    }

    @Nested
    @DisplayName("冲突检测边界")
    class ConflictEdges
    {
        @Test
        @DisplayName("少于两场考试直接返回空")
        void returnsEmptyWhenLessThanTwo()
        {
            when(aemExamPlanMapper.selectBySemesterForConflict(SEMESTER_ID))
                    .thenReturn(Collections.singletonList(plan()));

            assertTrue(service.detectExamConflicts(SEMESTER_ID).isEmpty());
            verifyNoInteractions(aemExamSeatMapper);
        }

        @Test
        @DisplayName("同日但不重叠、或不同日期的考试不产生冲突")
        void skipsNonOverlapAndOtherDays()
        {
            when(aemExamPlanMapper.selectBySemesterForConflict(SEMESTER_ID)).thenReturn(Arrays.asList(
                    plan(1L, date(1), "09:00", "10:00"),
                    plan(2L, date(1), "10:00", "11:00"),
                    plan(3L, date(2), "09:00", "10:00")));

            assertTrue(service.detectExamConflicts(SEMESTER_ID).isEmpty());
        }

        @Test
        @DisplayName("占用数据缺失时按空集合处理，不报错也不造冲突")
        void treatsMissingOccupancyAsEmpty()
        {
            when(aemExamPlanMapper.selectBySemesterForConflict(SEMESTER_ID)).thenReturn(Arrays.asList(
                    plan(1L, date(1), "09:00", "10:00"),
                    plan(2L, date(1), "09:30", "10:30")));
            when(aemExamSeatMapper.selectClassroomIdsByExamId(any())).thenReturn(null);
            when(aemExamSeatMapper.selectStudentIdsByExamId(any())).thenReturn(null);
            when(aemExamInvigilationMapper.selectTeacherIdsByExamId(any())).thenReturn(null);

            assertTrue(service.detectExamConflicts(SEMESTER_ID).isEmpty());
        }

        @Test
        @DisplayName("时间超范围或为空时明确失败")
        void rejectsInvalidTimeValues()
        {
            when(aemExamPlanMapper.selectBySemesterForConflict(SEMESTER_ID)).thenReturn(Arrays.asList(
                    plan(1L, date(1), "09:00", "24:00"),
                    plan(2L, date(1), "09:00", "10:00")));
            ServiceException ex = assertThrows(ServiceException.class,
                    () -> service.detectExamConflicts(SEMESTER_ID));
            assertTrue(ex.getMessage().contains("超出有效范围"));

            when(aemExamPlanMapper.selectBySemesterForConflict(SEMESTER_ID)).thenReturn(Arrays.asList(
                    plan(1L, date(1), "", "10:00"),
                    plan(2L, date(1), "09:00", "10:00")));
            ServiceException empty = assertThrows(ServiceException.class,
                    () -> service.detectExamConflicts(SEMESTER_ID));
            assertTrue(empty.getMessage().contains("时间不能为空"));
        }
    }

    private AemExamPlan plan()
    {
        return plan(EXAM_ID, date(1), "09:00", "11:00");
    }

    private AemExamPlan plan(Long id, Date date, String start, String end)
    {
        AemExamPlan plan = new AemExamPlan();
        plan.setExamId(id);
        plan.setExamName("考试" + id);
        plan.setSemesterId(SEMESTER_ID);
        plan.setCourseId(COURSE_ID);
        plan.setExamDate(date);
        plan.setStartTime(start);
        plan.setEndTime(end);
        return plan;
    }

    private Date date(int day)
    {
        return new GregorianCalendar(2026, GregorianCalendar.JANUARY, day).getTime();
    }

    private BrmClassroom room(Long classroomId, Integer capacity)
    {
        BrmClassroom room = new BrmClassroom();
        room.setClassroomId(classroomId);
        room.setClassroomName("教室" + classroomId);
        room.setCapacity(capacity);
        room.setStatus("0");
        return room;
    }

    private List<Long> students(int count)
    {
        List<Long> ids = new ArrayList<>();
        for (long i = 1; i <= count; i++)
        {
            ids.add(i);
        }
        return ids;
    }
}
