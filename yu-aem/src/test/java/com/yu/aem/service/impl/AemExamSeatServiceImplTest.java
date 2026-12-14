package com.yu.aem.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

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

import com.yu.aem.domain.AemExamPlan;
import com.yu.aem.domain.AemExamSeat;
import com.yu.aem.mapper.AemExamPlanMapper;
import com.yu.aem.mapper.AemExamSeatMapper;
import com.yu.brm.domain.BrmClassroom;
import com.yu.brm.facade.BrmCollaborationFacade;
import com.yu.common.exception.ServiceException;

/**
 * 考场座位编排服务测试（G5 覆盖率爬坡 · V6.35 · yu-aem）。
 *
 * <p>座位编排是考试公平性的直接载体，锁定四条真实规则：① 缺考试/缺教室/容量无效/无考生/超容量五种前置一律返回提示且<b>不落库</b>；
 * ② 列数 = ⌈√容量⌉，实际列号按 1,3,5… 隔列入座；③ 奇数行正序、偶数行反序的蛇形分配，且学号升序参与；
 * ④ 编排前先按考试清空旧座位，导入座位逐条校验必填与正向座位号并补默认状态。
 * Mapper 全 Mock，不连库。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AemExamSeatServiceImplTest
{
    private static final Long EXAM_ID = 88L;

    private static final Long CLASSROOM_ID = 66L;

    @Mock
    private AemExamSeatMapper aemExamSeatMapper;

    @Mock
    private AemExamPlanMapper aemExamPlanMapper;

    @Mock
    private BrmCollaborationFacade brmClassroomService;

    @InjectMocks
    private AemExamSeatServiceImpl service;

    @Test
    @DisplayName("单条/列表查询与增删改委托 Mapper，新增写入创建时间")
    void delegatesCrud()
    {
        AemExamSeat seat = seat(1L, 100L, 1);
        List<AemExamSeat> list = Arrays.asList(seat);
        when(aemExamSeatMapper.selectAemExamSeatBySeatId(1L)).thenReturn(seat);
        when(aemExamSeatMapper.selectAemExamSeatList(any())).thenReturn(list);
        when(aemExamSeatMapper.insertAemExamSeat(any())).thenReturn(1);
        when(aemExamSeatMapper.updateAemExamSeat(any())).thenReturn(1);
        when(aemExamSeatMapper.deleteAemExamSeatBySeatId(1L)).thenReturn(1);
        when(aemExamSeatMapper.deleteAemExamSeatBySeatIds(any())).thenReturn(2);

        assertSame(seat, service.selectAemExamSeatBySeatId(1L));
        assertSame(list, service.selectAemExamSeatList(new AemExamSeat()));
        assertEquals(1, service.insertAemExamSeat(seat));
        assertEquals(1, service.updateAemExamSeat(seat));
        assertEquals(1, service.deleteAemExamSeatBySeatId(1L));
        assertEquals(2, service.deleteAemExamSeatBySeatIds(new Long[] { 1L, 2L }));
        assertNotNull(seat.getCreateTime());
    }

    @Test
    @DisplayName("座位号非正数时拒绝新增")
    void rejectsNonPositiveSeatNumber()
    {
        AemExamSeat seat = seat(null, 100L, 0);

        assertThrows(ServiceException.class, () -> service.insertAemExamSeat(seat));
        verify(aemExamSeatMapper, never()).insertAemExamSeat(any());
    }

    @Nested
    @DisplayName("自动排座")
    class AutoArrange
    {
        @Test
        @DisplayName("考试不存在时返回提示且不查教室")
        void returnsWhenExamMissing()
        {
            when(aemExamPlanMapper.selectAemExamPlanByExamId(EXAM_ID)).thenReturn(null);

            Map<String, Object> result = service.autoArrangeSeats(EXAM_ID, CLASSROOM_ID);

            assertEquals("考试不存在", result.get("message"));
            verify(brmClassroomService, never()).selectBrmClassroomByClassroomId(anyLong());
        }

        @Test
        @DisplayName("教室不存在时返回提示")
        void returnsWhenClassroomMissing()
        {
            when(aemExamPlanMapper.selectAemExamPlanByExamId(EXAM_ID)).thenReturn(examPlan(100L, 2L));
            when(brmClassroomService.selectBrmClassroomByClassroomId(CLASSROOM_ID)).thenReturn(null);

            assertEquals("教室不存在", service.autoArrangeSeats(EXAM_ID, CLASSROOM_ID).get("message"));
        }

        @Test
        @DisplayName("教室容量为空或非正时返回提示")
        void returnsWhenCapacityInvalid()
        {
            when(aemExamPlanMapper.selectAemExamPlanByExamId(EXAM_ID)).thenReturn(examPlan(100L, 2L));
            when(brmClassroomService.selectBrmClassroomByClassroomId(CLASSROOM_ID)).thenReturn(classroom(null));
            assertEquals("教室容量无效", service.autoArrangeSeats(EXAM_ID, CLASSROOM_ID).get("message"));

            when(brmClassroomService.selectBrmClassroomByClassroomId(CLASSROOM_ID)).thenReturn(classroom(0));
            assertEquals("教室容量无效", service.autoArrangeSeats(EXAM_ID, CLASSROOM_ID).get("message"));
        }

        @Test
        @DisplayName("无考生名单时返回提示且不清空旧座位")
        void returnsWhenNoStudents()
        {
            when(aemExamPlanMapper.selectAemExamPlanByExamId(EXAM_ID)).thenReturn(examPlan(100L, 2L));
            when(brmClassroomService.selectBrmClassroomByClassroomId(CLASSROOM_ID)).thenReturn(classroom(50));
            when(aemExamSeatMapper.selectStudentIdsByCourseAndSemester(100L, 2L)).thenReturn(new ArrayList<>());

            assertEquals("无考生名单", service.autoArrangeSeats(EXAM_ID, CLASSROOM_ID).get("message"));
            verify(aemExamSeatMapper, never()).deleteByExamId(anyLong());
        }

        @Test
        @DisplayName("考生人数超过容量时返回提示且不清空旧座位")
        void returnsWhenStudentsExceedCapacity()
        {
            when(aemExamPlanMapper.selectAemExamPlanByExamId(EXAM_ID)).thenReturn(examPlan(100L, 2L));
            when(brmClassroomService.selectBrmClassroomByClassroomId(CLASSROOM_ID)).thenReturn(classroom(2));
            when(aemExamSeatMapper.selectStudentIdsByCourseAndSemester(100L, 2L))
                    .thenReturn(new ArrayList<>(Arrays.asList(1L, 2L, 3L)));

            Map<String, Object> result = service.autoArrangeSeats(EXAM_ID, CLASSROOM_ID);

            assertTrue(String.valueOf(result.get("message")).contains("超过教室容量"));
            verify(aemExamSeatMapper, never()).deleteByExamId(anyLong());
        }

        @Test
        @DisplayName("单行考生按隔列入座：列号为 1,3,5")
        void arrangesSingleRowWithOddColumns()
        {
            when(aemExamPlanMapper.selectAemExamPlanByExamId(EXAM_ID)).thenReturn(examPlan(100L, 2L));
            when(brmClassroomService.selectBrmClassroomByClassroomId(CLASSROOM_ID)).thenReturn(classroom(49));
            when(aemExamSeatMapper.selectStudentIdsByCourseAndSemester(100L, 2L))
                    .thenReturn(new ArrayList<>(Arrays.asList(30L, 10L, 20L)));

            Map<String, Object> result = service.autoArrangeSeats(EXAM_ID, CLASSROOM_ID);

            ArgumentCaptor<List<AemExamSeat>> captor = ArgumentCaptor.forClass(List.class);
            verify(aemExamSeatMapper).deleteByExamId(EXAM_ID);
            verify(aemExamSeatMapper).batchInsert(captor.capture());
            List<AemExamSeat> seats = captor.getValue();
            assertEquals(3, seats.size());
            // 学号升序参与分配
            assertEquals(10L, seats.get(0).getStudentId());
            assertEquals(30L, seats.get(2).getStudentId());
            assertEquals(1, seats.get(0).getColNumber());
            assertEquals(3, seats.get(1).getColNumber());
            assertEquals(5, seats.get(2).getColNumber());
            assertEquals(1, seats.get(0).getSeatNumber());
            assertEquals("0", seats.get(0).getStatus());
            assertNotNull(seats.get(0).getCreateTime());
            assertEquals(3, result.get("totalStudents"));
            assertEquals(3, result.get("arrangedSeats"));
            assertEquals(7, result.get("cols"));
            assertEquals(1, result.get("rows"));
        }

        @Test
        @DisplayName("偶数行反序的蛇形分配（13 人 / 10 列）")
        void arrangesSnakeAcrossRows()
        {
            when(aemExamPlanMapper.selectAemExamPlanByExamId(EXAM_ID)).thenReturn(examPlan(100L, 2L));
            when(brmClassroomService.selectBrmClassroomByClassroomId(CLASSROOM_ID)).thenReturn(classroom(100));
            List<Long> students = new ArrayList<>();
            for (long i = 1; i <= 13; i++)
            {
                students.add(i);
            }
            when(aemExamSeatMapper.selectStudentIdsByCourseAndSemester(100L, 2L)).thenReturn(students);

            Map<String, Object> result = service.autoArrangeSeats(EXAM_ID, CLASSROOM_ID);

            ArgumentCaptor<List<AemExamSeat>> captor = ArgumentCaptor.forClass(List.class);
            verify(aemExamSeatMapper).batchInsert(captor.capture());
            List<AemExamSeat> seats = captor.getValue();
            assertEquals(13, seats.size());
            assertEquals(2, result.get("rows"));
            assertEquals(10, result.get("cols"));
            // 第一行正序，列号 1,3…19
            assertEquals(1, seats.get(0).getRowNumber());
            assertEquals(19, seats.get(9).getColNumber());
            // 第二行反序，前三个落在最右侧列
            assertEquals(2, seats.get(10).getRowNumber());
            assertEquals(11L, seats.get(10).getStudentId());
            assertEquals(19, seats.get(10).getColNumber());
            assertEquals(17, seats.get(11).getColNumber());
            assertEquals(15, seats.get(12).getColNumber());
        }
    }

    @Nested
    @DisplayName("座位导入")
    class ImportSeat
    {
        @Test
        @DisplayName("空列表拒绝导入")
        void rejectsEmptyList()
        {
            assertThrows(ServiceException.class, () -> service.importSeat(new ArrayList<>(), "admin"));
            assertThrows(ServiceException.class, () -> service.importSeat(null, "admin"));
        }

        @Test
        @DisplayName("缺考试/教室/学生或座位号非正时逐条拒绝")
        void rejectsBrokenRows()
        {
            assertThrows(ServiceException.class, () -> service.importSeat(Arrays.asList(row(null, 1L, 1L, 1)), "admin"));
            assertThrows(ServiceException.class, () -> service.importSeat(Arrays.asList(row(1L, null, 1L, 1)), "admin"));
            assertThrows(ServiceException.class, () -> service.importSeat(Arrays.asList(row(1L, 1L, null, 1)), "admin"));
            assertThrows(ServiceException.class, () -> service.importSeat(Arrays.asList(row(1L, 1L, 1L, -1)), "admin"));
            verify(aemExamSeatMapper, never()).batchInsert(any());
        }

        @Test
        @DisplayName("合法行补默认状态与操作人后批量入库")
        void importsValidRows()
        {
            AemExamSeat noStatus = row(1L, 1L, 1L, 1);
            noStatus.setStatus(null);
            AemExamSeat blankStatus = row(1L, 1L, 2L, 2);
            blankStatus.setStatus("");
            when(aemExamSeatMapper.batchInsert(any())).thenReturn(2);

            assertEquals(2, service.importSeat(Arrays.asList(noStatus, blankStatus), "admin"));

            assertEquals("0", noStatus.getStatus());
            assertEquals("0", blankStatus.getStatus());
            assertEquals("admin", noStatus.getCreateBy());
            assertNotNull(noStatus.getCreateTime());
        }
    }

    private AemExamSeat seat(Long seatId, Long studentId, Integer seatNumber)
    {
        AemExamSeat seat = new AemExamSeat();
        seat.setSeatId(seatId);
        seat.setStudentId(studentId);
        seat.setSeatNumber(seatNumber);
        return seat;
    }

    private AemExamSeat row(Long examId, Long classroomId, Long studentId, Integer seatNumber)
    {
        AemExamSeat seat = new AemExamSeat();
        seat.setExamId(examId);
        seat.setClassroomId(classroomId);
        seat.setStudentId(studentId);
        seat.setSeatNumber(seatNumber);
        return seat;
    }

    private AemExamPlan examPlan(Long courseId, Long semesterId)
    {
        AemExamPlan plan = new AemExamPlan();
        plan.setExamId(EXAM_ID);
        plan.setCourseId(courseId);
        plan.setSemesterId(semesterId);
        return plan;
    }

    private BrmClassroom classroom(Integer capacity)
    {
        BrmClassroom classroom = new BrmClassroom();
        classroom.setClassroomId(CLASSROOM_ID);
        classroom.setClassroomName("A101");
        classroom.setCapacity(capacity);
        return classroom;
    }
}
