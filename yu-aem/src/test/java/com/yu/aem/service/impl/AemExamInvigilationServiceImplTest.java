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
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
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
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.aem.domain.AemExamInvigilation;
import com.yu.aem.domain.AemExamPlan;
import com.yu.aem.domain.AemExamSeat;
import com.yu.aem.mapper.AemExamInvigilationMapper;
import com.yu.aem.mapper.AemExamPlanMapper;
import com.yu.aem.mapper.AemExamSeatMapper;
import com.yu.brm.domain.BrmTeacher;
import com.yu.brm.facade.BrmCollaborationFacade;
import com.yu.common.exception.ServiceException;

/**
 * 监考派发服务测试（G5 覆盖率爬坡 · V6.35 · yu-aem）。
 *
 * <p>派发规则直接决定监考公平与可执行性，锁定：① 缺考试/未排座/无考场/无教师四类前置返回提示且不删旧记录；
 * ② 硬约束（本轮已用、同一时段冲突、本课程任课教师）绝不突破；③ 软偏好（回避任课教师院系、工作量上限、次数最少优先）
 * 在可选集合为空时放宽但仍守硬约束；④ 每个考场 1 主 1 副、主监考找不到则整场失败并给出原因；
 * ⑤ 导入逐条校验必填与时段并补默认职责/状态。Mapper 全 Mock，不连库。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AemExamInvigilationServiceImplTest
{
    private static final Long EXAM_ID = 88L;

    private static final Long SEMESTER_ID = 2L;

    private static final Long COURSE_ID = 100L;

    private static final Date EXAM_DATE = new Date(1767225600000L);

    @Mock
    private AemExamInvigilationMapper aemExamInvigilationMapper;

    @Mock
    private AemExamPlanMapper aemExamPlanMapper;

    @Mock
    private AemExamSeatMapper aemExamSeatMapper;

    @Mock
    private BrmCollaborationFacade brmTeacherService;

    @InjectMocks
    private AemExamInvigilationServiceImpl service;

    @BeforeEach
    void setUp()
    {
        ReflectionTestUtils.setField(service, "maxPerTeacher", 6);
        ReflectionTestUtils.setField(service, "courseTeacherAvoid", true);
        ReflectionTestUtils.setField(service, "deptAvoid", true);
    }

    @Test
    @DisplayName("单条/列表查询与增删改委托 Mapper")
    void delegatesCrud()
    {
        AemExamInvigilation inv = new AemExamInvigilation();
        List<AemExamInvigilation> list = Collections.singletonList(inv);
        when(aemExamInvigilationMapper.selectAemExamInvigilationByInvigilationId(1L)).thenReturn(inv);
        when(aemExamInvigilationMapper.selectAemExamInvigilationList(any())).thenReturn(list);
        when(aemExamInvigilationMapper.insertAemExamInvigilation(any())).thenReturn(1);
        when(aemExamInvigilationMapper.updateAemExamInvigilation(any())).thenReturn(1);
        when(aemExamInvigilationMapper.deleteAemExamInvigilationByInvigilationId(1L)).thenReturn(1);
        when(aemExamInvigilationMapper.deleteAemExamInvigilationByInvigilationIds(any())).thenReturn(2);

        assertSame(inv, service.selectAemExamInvigilationByInvigilationId(1L));
        assertSame(list, service.selectAemExamInvigilationList(new AemExamInvigilation()));
        assertEquals(1, service.insertAemExamInvigilation(inv));
        assertEquals(1, service.updateAemExamInvigilation(inv));
        assertEquals(1, service.deleteAemExamInvigilationByInvigilationId(1L));
        assertEquals(2, service.deleteAemExamInvigilationByInvigilationIds(new Long[] { 1L, 2L }));
    }

    @Nested
    @DisplayName("自动派发前置校验")
    class Preconditions
    {
        @Test
        @DisplayName("考试不存在时返回提示")
        void returnsWhenExamMissing()
        {
            when(aemExamPlanMapper.selectAemExamPlanByExamId(EXAM_ID)).thenReturn(null);

            assertEquals("考试不存在", service.autoDispatchInvigilators(EXAM_ID).get("message"));
        }

        @Test
        @DisplayName("未完成座位编排时返回提示且不清空旧监考")
        void returnsWhenSeatsMissing()
        {
            when(aemExamPlanMapper.selectAemExamPlanByExamId(EXAM_ID)).thenReturn(examPlan());
            when(aemExamSeatMapper.selectAemExamSeatList(any())).thenReturn(Collections.emptyList());

            assertEquals("请先完成座位编排", service.autoDispatchInvigilators(EXAM_ID).get("message"));
            verify(aemExamInvigilationMapper, never()).deleteByExamId(anyLong());
        }

        @Test
        @DisplayName("座位存在但教室为空时返回无考场信息")
        void returnsWhenClassroomMissing()
        {
            when(aemExamPlanMapper.selectAemExamPlanByExamId(EXAM_ID)).thenReturn(examPlan());
            AemExamSeat seat = new AemExamSeat();
            seat.setClassroomId(null);
            when(aemExamSeatMapper.selectAemExamSeatList(any())).thenReturn(Collections.singletonList(seat));

            assertEquals("无考场信息", service.autoDispatchInvigilators(EXAM_ID).get("message"));
        }

        @Test
        @DisplayName("无可用教师时返回提示")
        void returnsWhenNoTeachers()
        {
            when(aemExamPlanMapper.selectAemExamPlanByExamId(EXAM_ID)).thenReturn(examPlan());
            when(aemExamSeatMapper.selectAemExamSeatList(any())).thenReturn(seats(10L));
            when(brmTeacherService.selectBrmTeacherListWithoutScope(any())).thenReturn(new ArrayList<>());

            assertEquals("无可用教师", service.autoDispatchInvigilators(EXAM_ID).get("message"));
        }
    }

    @Nested
    @DisplayName("自动派发规则")
    class Dispatch
    {
        @Test
        @DisplayName("单考场按次数均衡派 1 主 1 副，并批量落库")
        void dispatchesMainAndAssist()
        {
            mockBase(seats(10L), teachers(teacher(1L, 1L), teacher(2L, 2L), teacher(3L, 3L)));
            when(aemExamInvigilationMapper.selectInvigilationCountBySemester(SEMESTER_ID, EXAM_ID))
                    .thenReturn(countRows(1L, 3));

            Map<String, Object> result = service.autoDispatchInvigilators(EXAM_ID);

            ArgumentCaptor<List<AemExamInvigilation>> captor = ArgumentCaptor.forClass(List.class);
            verify(aemExamInvigilationMapper).deleteByExamId(EXAM_ID);
            verify(aemExamInvigilationMapper).batchInsert(captor.capture());
            List<AemExamInvigilation> dispatch = captor.getValue();
            assertEquals(2, dispatch.size());
            // 主监考避开已有 3 次的教师 1，取次数最少者
            assertEquals(2L, dispatch.get(0).getTeacherId());
            assertEquals("0", dispatch.get(0).getDutyType());
            assertEquals(3L, dispatch.get(1).getTeacherId());
            assertEquals("1", dispatch.get(1).getDutyType());
            assertEquals(10L, dispatch.get(0).getClassroomId());
            assertEquals(EXAM_DATE, dispatch.get(0).getExamDate());
            assertEquals(1, result.get("assignedCount"));
            assertEquals(0, result.get("failCount"));
            assertEquals(1, result.get("totalClassrooms"));
        }

        @Test
        @DisplayName("时段冲突与任课教师属于硬排除")
        void excludesBusyAndCourseTeachers()
        {
            mockBase(seats(10L), teachers(teacher(1L, 1L), teacher(2L, 2L), teacher(3L, 3L)));
            when(aemExamInvigilationMapper.selectBusyTeacherIds(EXAM_DATE, "09:00", "11:00", EXAM_ID))
                    .thenReturn(Collections.singletonList(1L));
            when(aemExamInvigilationMapper.selectCourseTeacherIds(COURSE_ID, SEMESTER_ID))
                    .thenReturn(Collections.singletonList(3L));

            Map<String, Object> result = service.autoDispatchInvigilators(EXAM_ID);

            ArgumentCaptor<List<AemExamInvigilation>> captor = ArgumentCaptor.forClass(List.class);
            verify(aemExamInvigilationMapper).batchInsert(captor.capture());
            // 教师1时段冲突、教师3为本课程任课教师，只剩教师2可派主监考；副监考无可用者
            assertEquals(1, captor.getValue().size());
            assertEquals(2L, captor.getValue().get(0).getTeacherId());
            assertEquals(1, result.get("courseTeacherAvoided"));
        }

        @Test
        @DisplayName("超过工作量上限时放宽软约束仍派发（fallback）")
        void fallsBackWhenAllOverLoadCap()
        {
            ReflectionTestUtils.setField(service, "maxPerTeacher", 1);
            mockBase(seats(10L), teachers(teacher(1L, 1L), teacher(2L, 2L)));
            Map<String, Object> row1 = countRow(1L, 5);
            Map<String, Object> row2 = countRow(2L, 5);
            when(aemExamInvigilationMapper.selectInvigilationCountBySemester(SEMESTER_ID, EXAM_ID))
                    .thenReturn(Arrays.asList(row1, row2));

            Map<String, Object> result = service.autoDispatchInvigilators(EXAM_ID);

            assertEquals(1, result.get("assignedCount"));
            ArgumentCaptor<List<AemExamInvigilation>> captor = ArgumentCaptor.forClass(List.class);
            verify(aemExamInvigilationMapper).batchInsert(captor.capture());
            assertEquals(2, captor.getValue().size());
        }

        @Test
        @DisplayName("软回避院系：优先选非任课院系教师")
        void prefersTeacherOutsideCourseDept()
        {
            mockBase(seats(10L), teachers(teacher(1L, 7L), teacher(2L, 8L)));
            when(aemExamInvigilationMapper.selectCourseTeacherDeptIds(COURSE_ID, SEMESTER_ID))
                    .thenReturn(Collections.singletonList(7L));

            service.autoDispatchInvigilators(EXAM_ID);

            ArgumentCaptor<List<AemExamInvigilation>> captor = ArgumentCaptor.forClass(List.class);
            verify(aemExamInvigilationMapper).batchInsert(captor.capture());
            assertEquals(2L, captor.getValue().get(0).getTeacherId());
        }

        @Test
        @DisplayName("无主监考可用时整场失败并给出原因，不落库")
        void failsWholeClassroomWhenNoMainTeacher()
        {
            mockBase(seats(10L), teachers(teacher(1L, 1L)));
            when(aemExamInvigilationMapper.selectBusyTeacherIds(EXAM_DATE, "09:00", "11:00", EXAM_ID))
                    .thenReturn(Collections.singletonList(1L));

            Map<String, Object> result = service.autoDispatchInvigilators(EXAM_ID);

            assertEquals(0, result.get("assignedCount"));
            assertEquals(1, result.get("failCount"));
            assertTrue(((List<?>) result.get("failReasons")).get(0).toString().contains("无可用主监考"));
            verify(aemExamInvigilationMapper, never()).batchInsert(any());
        }

        @Test
        @DisplayName("两个考场仅两名教师时第二场失败")
        void failsSecondClassroomWhenTeachersRunOut()
        {
            mockBase(seats(10L, 20L), teachers(teacher(1L, 1L), teacher(2L, 2L)));

            Map<String, Object> result = service.autoDispatchInvigilators(EXAM_ID);

            assertEquals(2, result.get("totalClassrooms"));
            assertEquals(1, result.get("assignedCount"));
            assertEquals(1, result.get("failCount"));
        }

        @Test
        @DisplayName("关闭回避开关时不查任课教师与院系")
        void skipsAvoidanceQueriesWhenDisabled()
        {
            ReflectionTestUtils.setField(service, "courseTeacherAvoid", false);
            ReflectionTestUtils.setField(service, "deptAvoid", false);
            mockBase(seats(10L), teachers(teacher(1L, 1L), teacher(2L, 2L)));

            service.autoDispatchInvigilators(EXAM_ID);

            verify(aemExamInvigilationMapper, never()).selectCourseTeacherIds(anyLong(), any());
            verify(aemExamInvigilationMapper, never()).selectCourseTeacherDeptIds(anyLong(), any());
        }

        @Test
        @DisplayName("无学期时不查本学期累计监考次数")
        void skipsLoadQueryWithoutSemester()
        {
            mockBase(seats(10L), teachers(teacher(1L, 1L), teacher(2L, 2L)));
            when(aemExamPlanMapper.selectAemExamPlanByExamId(EXAM_ID)).thenReturn(examPlan(null, COURSE_ID));

            service.autoDispatchInvigilators(EXAM_ID);

            verify(aemExamInvigilationMapper, never()).selectInvigilationCountBySemester(any(), any());
        }
    }

    @Nested
    @DisplayName("监考导入")
    class Import
    {
        @Test
        @DisplayName("空列表拒绝导入")
        void rejectsEmpty()
        {
            assertThrows(ServiceException.class, () -> service.importInvigilation(null, "admin"));
            assertThrows(ServiceException.class, () -> service.importInvigilation(new ArrayList<>(), "admin"));
        }

        @Test
        @DisplayName("必填项缺失或时段为空时逐条拒绝")
        void rejectsBrokenRows()
        {
            assertThrows(ServiceException.class, () -> service.importInvigilation(Arrays.asList(row(null)), "admin"));
            AemExamInvigilation noClassroom = row(EXAM_ID);
            noClassroom.setClassroomId(null);
            assertThrows(ServiceException.class, () -> service.importInvigilation(Arrays.asList(noClassroom), "admin"));
            AemExamInvigilation noTeacher = row(EXAM_ID);
            noTeacher.setTeacherId(null);
            assertThrows(ServiceException.class, () -> service.importInvigilation(Arrays.asList(noTeacher), "admin"));
            AemExamInvigilation noDate = row(EXAM_ID);
            noDate.setExamDate(null);
            assertThrows(ServiceException.class, () -> service.importInvigilation(Arrays.asList(noDate), "admin"));
            AemExamInvigilation noTime = row(EXAM_ID);
            noTime.setStartTime("");
            assertThrows(ServiceException.class, () -> service.importInvigilation(Arrays.asList(noTime), "admin"));
            verify(aemExamInvigilationMapper, never()).batchInsert(any());
        }

        @Test
        @DisplayName("合法行补默认职责/状态与操作人后批量入库")
        void importsValidRows()
        {
            AemExamInvigilation inv = row(EXAM_ID);
            inv.setDutyType(null);
            inv.setStatus("");
            when(aemExamInvigilationMapper.batchInsert(any())).thenReturn(1);

            assertEquals(1, service.importInvigilation(Arrays.asList(inv), "admin"));

            assertEquals("0", inv.getDutyType());
            assertEquals("0", inv.getStatus());
            assertEquals("admin", inv.getCreateBy());
            assertNotNull(inv.getCreateTime());
        }
    }

    private void mockBase(List<AemExamSeat> seats, List<BrmTeacher> teachers)
    {
        when(aemExamPlanMapper.selectAemExamPlanByExamId(EXAM_ID)).thenReturn(examPlan());
        when(aemExamSeatMapper.selectAemExamSeatList(any())).thenReturn(seats);
        when(brmTeacherService.selectBrmTeacherListWithoutScope(any())).thenReturn(teachers);
        when(aemExamInvigilationMapper.batchInsert(any())).thenReturn(1);
    }

    private AemExamPlan examPlan()
    {
        return examPlan(SEMESTER_ID, COURSE_ID);
    }

    private AemExamPlan examPlan(Long semesterId, Long courseId)
    {
        AemExamPlan plan = new AemExamPlan();
        plan.setExamId(EXAM_ID);
        plan.setSemesterId(semesterId);
        plan.setCourseId(courseId);
        plan.setExamDate(EXAM_DATE);
        plan.setStartTime("09:00");
        plan.setEndTime("11:00");
        return plan;
    }

    private List<AemExamSeat> seats(Long... classroomIds)
    {
        List<AemExamSeat> seats = new ArrayList<>();
        for (Long classroomId : classroomIds)
        {
            AemExamSeat seat = new AemExamSeat();
            seat.setExamId(EXAM_ID);
            seat.setClassroomId(classroomId);
            seats.add(seat);
        }
        return seats;
    }

    private List<BrmTeacher> teachers(BrmTeacher... teachers)
    {
        return Arrays.asList(teachers);
    }

    private BrmTeacher teacher(Long teacherId, Long deptId)
    {
        BrmTeacher teacher = new BrmTeacher();
        teacher.setTeacherId(teacherId);
        teacher.setDeptId(deptId);
        teacher.setStatus("0");
        return teacher;
    }

    private List<Map<String, Object>> countRows(Long teacherId, int count)
    {
        return Collections.singletonList(countRow(teacherId, count));
    }

    private Map<String, Object> countRow(Long teacherId, int count)
    {
        Map<String, Object> row = new HashMap<>();
        row.put("teacherId", teacherId);
        row.put("cnt", count);
        return row;
    }

    private AemExamInvigilation row(Long examId)
    {
        AemExamInvigilation inv = new AemExamInvigilation();
        inv.setExamId(examId);
        inv.setClassroomId(10L);
        inv.setTeacherId(1L);
        inv.setExamDate(EXAM_DATE);
        inv.setStartTime("09:00");
        inv.setEndTime("11:00");
        return inv;
    }
}
