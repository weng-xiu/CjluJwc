package com.yu.aem.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.flowable.engine.runtime.ProcessInstance;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.aem.domain.AemGradeRecord;
import com.yu.aem.domain.AemGradeReview;
import com.yu.aem.mapper.AemGradeRecordMapper;
import com.yu.aem.mapper.AemGradeReviewMapper;
import com.yu.aem.service.impl.AemGradeRecordServiceImpl;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.exception.ServiceException;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.oa.domain.OaProcessInstance;
import com.yu.oa.mapper.OaProcessInstanceMapper;
import com.yu.oa.workflow.service.impl.OaWorkflowServiceImpl;
import com.yu.system.domain.SysMessage;
import com.yu.system.domain.SysTodo;
import com.yu.system.service.impl.SysMessageServiceImpl;
import com.yu.system.service.impl.SysTodoServiceImpl;
import com.yu.system.service.impl.SysUserServiceImpl;
import com.yu.system.notify.MessagePushedEvent;
import com.yu.system.notify.TodoPushedEvent;

/**
 * 成绩复核审批服务测试（G5 覆盖率爬坡 · V6.35 · yu-aem）。
 *
 * <p>成绩变更审批直接改分，锁定 O1 多级流程的真实语义：① 重复提交按「同成绩是否已有 0/4 状态申请」判定；
 * ② 已办结（1/2/3）或已进流程的单不允许直接改；③ 旧单级审批与新流程审批的分流条件（procInstId / 状态 4）；
 * ④ 初审通过转 4 待教务处终审、初审驳回置 2 并结束流程实例；终审通过置 1、按成绩修改类型回写成绩并重算 GPA
 * （GPA 失败不得影响审批落库）、驳回置 2；⑤ 撤销仅申请人或管理员、流程取消失败不阻断；
 * ⑥ 待办/消息推送与办结、流程实例状态同步均异常不阻断主流程。
 * SecurityUtils 用静态 Mock，其余依赖全 Mock，不连库不连流程引擎。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AemGradeReviewServiceImplTest
{
    private static final Long REVIEW_ID = 300L;

    private static final Long GRADE_ID = 400L;

    private static final Long STUDENT_ID = 500L;

    private static final Long COURSE_ID = 600L;

    private static final String PROC_ID = "proc-700";

    private static final String OPERATOR = "tester";

    @Mock
    private AemGradeReviewMapper aemGradeReviewMapper;

    @Mock
    private AemGradeRecordMapper aemGradeRecordMapper;

    @Mock
    private AemGradeRecordServiceImpl aemGradeRecordService;

    @Mock
    private OaWorkflowServiceImpl oaWorkflowService;

    @Mock
    private OaProcessInstanceMapper oaProcessInstanceMapper;

    @Mock
    private SysMessageServiceImpl sysMessageService;

    @Mock
    private SysTodoServiceImpl sysTodoService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private SysUserServiceImpl sysUserService;

    @InjectMocks
    private AemGradeReviewServiceImpl service;

    private MockedStatic<SecurityUtils> security;

    @BeforeEach
    void setUp()
    {
        security = mockStatic(SecurityUtils.class);
        security.when(SecurityUtils::getUsername).thenReturn(OPERATOR);
        security.when(SecurityUtils::isAdmin).thenReturn(false);
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(7L);
        security.when(SecurityUtils::getLoginUser).thenReturn(loginUser);

        ReflectionTestUtils.setField(service, "deptApproverConfig", "deptAdmin");
        ReflectionTestUtils.setField(service, "aaApproverConfig", "aaAdmin");
        when(sysUserService.selectUserByUserName(anyString())).thenReturn(user(9L));
        when(sysTodoService.selectTodoList(any())).thenReturn(Collections.emptyList());
        when(oaProcessInstanceMapper.selectOaProcessInstanceList(any())).thenReturn(Collections.emptyList());
    }

    @AfterEach
    void tearDown()
    {
        security.close();
    }

    @Test
    @DisplayName("单条/列表查询与删除委托 Mapper")
    void delegatesQueriesAndDeletes()
    {
        AemGradeReview review = review("0");
        when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(review);
        when(aemGradeReviewMapper.selectAemGradeReviewList(any())).thenReturn(Collections.singletonList(review));
        when(aemGradeReviewMapper.deleteAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(1);
        when(aemGradeReviewMapper.deleteAemGradeReviewByReviewIds(any())).thenReturn(2);

        assertEquals(review, service.selectAemGradeReviewByReviewId(REVIEW_ID));
        assertEquals(1, service.selectAemGradeReviewList(new AemGradeReview()).size());
        assertEquals(1, service.deleteAemGradeReviewByReviewId(REVIEW_ID));
        assertEquals(2, service.deleteAemGradeReviewByReviewIds(new Long[] { 1L, 2L }));
    }

    @Nested
    @DisplayName("新增与修改")
    class InsertAndUpdate
    {
        @Test
        @DisplayName("复核原因必填")
        void rejectsEmptyReason()
        {
            AemGradeReview review = review("0");
            review.setReviewReason(" ");

            assertThrows(ServiceException.class, () -> service.insertAemGradeReview(review));
            verify(aemGradeReviewMapper, never()).insertAemGradeReview(any());
        }

        @Test
        @DisplayName("同一成绩已有审批中申请时拒绝重复提交")
        void rejectsDuplicatePending()
        {
            AemGradeReview pending = review("4");
            when(aemGradeReviewMapper.selectAemGradeReviewList(any())).thenReturn(Collections.singletonList(pending));

            assertThrows(ServiceException.class, () -> service.insertAemGradeReview(review(null)));
        }

        @Test
        @DisplayName("新增补默认待审状态与创建人")
        void appliesDefaults()
        {
            AemGradeReview review = review(null);
            when(aemGradeReviewMapper.selectAemGradeReviewList(any())).thenReturn(Collections.emptyList());
            when(aemGradeReviewMapper.insertAemGradeReview(any())).thenReturn(1);

            assertEquals(1, service.insertAemGradeReview(review));

            assertEquals("0", review.getApproveStatus());
            assertEquals(OPERATOR, review.getCreateBy());
            assertNotNull(review.getCreateTime());
        }

        @Test
        @DisplayName("无成绩ID时跳过重复校验")
        void skipsDuplicateCheckWithoutGradeId()
        {
            AemGradeReview review = review("0");
            review.setGradeId(null);
            when(aemGradeReviewMapper.insertAemGradeReview(any())).thenReturn(1);

            service.insertAemGradeReview(review);

            verify(aemGradeReviewMapper, never()).selectAemGradeReviewList(any());
        }

        @Test
        @DisplayName("已办结或已进流程的复核不允许直接修改")
        void rejectsUpdateWhenClosedOrInFlow()
        {
            for (String status : Arrays.asList("1", "2", "3"))
            {
                AemGradeReview existing = review(status);
                when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(existing);
                assertThrows(ServiceException.class, () -> service.updateAemGradeReview(review("0")));
            }
            AemGradeReview inFlow = review("0");
            inFlow.setProcInstId(PROC_ID);
            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(inFlow);
            assertThrows(ServiceException.class, () -> service.updateAemGradeReview(review("0")));
        }

        @Test
        @DisplayName("可编辑状态下写入更新时间")
        void updatesWhenEditable()
        {
            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(review("0"));
            when(aemGradeReviewMapper.updateAemGradeReview(any())).thenReturn(1);
            AemGradeReview incoming = review("0");

            assertEquals(1, service.updateAemGradeReview(incoming));

            assertNotNull(incoming.getUpdateTime());
        }
    }

    @Nested
    @DisplayName("旧单级审批")
    class LegacyApprove
    {
        @Test
        @DisplayName("记录不存在、已进流程、状态 4、已审批均拒绝")
        void rejectsInvalidStates()
        {
            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(null);
            assertThrows(ServiceException.class, () -> service.approveReview(REVIEW_ID, true, OPERATOR, "ok"));

            AemGradeReview inFlow = review("0");
            inFlow.setProcInstId(PROC_ID);
            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(inFlow);
            assertThrows(ServiceException.class, () -> service.approveReview(REVIEW_ID, true, OPERATOR, "ok"));

            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(review("4"));
            assertThrows(ServiceException.class, () -> service.approveReview(REVIEW_ID, true, OPERATOR, "ok"));

            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(review("1"));
            assertThrows(ServiceException.class, () -> service.approveReview(REVIEW_ID, true, OPERATOR, "ok"));
        }

        @Test
        @DisplayName("通过成绩修改类时回写成绩，GPA 重算失败不影响审批")
        void approvesAndWritesBackGrade()
        {
            AemGradeReview review = review("0");
            review.setReviewType("0");
            review.setNewScore(88D);
            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(review);
            when(aemGradeReviewMapper.updateAemGradeReview(any())).thenReturn(1);
            AemGradeRecord record = new AemGradeRecord();
            record.setGradeId(GRADE_ID);
            record.setSemesterId(2L);
            when(aemGradeRecordMapper.selectAemGradeRecordByGradeId(GRADE_ID)).thenReturn(record);
            when(aemGradeRecordService.calculateStudentGpa(any(), any(), any()))
                    .thenThrow(new IllegalStateException("gpa down"));

            assertEquals(1, service.approveReview(REVIEW_ID, true, OPERATOR, "ok"));

            ArgumentCaptor<AemGradeReview> captor = ArgumentCaptor.forClass(AemGradeReview.class);
            verify(aemGradeReviewMapper).updateAemGradeReview(captor.capture());
            assertEquals("1", captor.getValue().getApproveStatus());
            assertEquals(88D, record.getTotalScore());
            assertEquals("1", record.getIsReviewed());
        }

        @Test
        @DisplayName("非成绩修改类通过时不回写成绩")
        void approvesWithoutWriteBack()
        {
            AemGradeReview review = review("0");
            review.setReviewType("1");
            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(review);
            when(aemGradeReviewMapper.updateAemGradeReview(any())).thenReturn(1);

            service.approveReview(REVIEW_ID, true, OPERATOR, "ok");

            verify(aemGradeRecordMapper, never()).selectAemGradeRecordByGradeId(any());
        }

        @Test
        @DisplayName("驳回置状态 2")
        void rejectsReview()
        {
            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(review("0"));
            when(aemGradeReviewMapper.updateAemGradeReview(any())).thenReturn(1);

            service.approveReview(REVIEW_ID, false, OPERATOR, "no");

            ArgumentCaptor<AemGradeReview> captor = ArgumentCaptor.forClass(AemGradeReview.class);
            verify(aemGradeReviewMapper).updateAemGradeReview(captor.capture());
            assertEquals("2", captor.getValue().getApproveStatus());
            assertEquals(OPERATOR, captor.getValue().getApproveBy());
        }
    }

    @Nested
    @DisplayName("提交流程")
    class Submit
    {
        @Test
        @DisplayName("不存在、已进流程、非待审、重复申请均拒绝")
        void rejectsInvalidStates()
        {
            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(null);
            assertThrows(ServiceException.class, () -> service.submitForApproval(REVIEW_ID));

            AemGradeReview inFlow = review("0");
            inFlow.setProcInstId(PROC_ID);
            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(inFlow);
            assertThrows(ServiceException.class, () -> service.submitForApproval(REVIEW_ID));

            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(review("1"));
            assertThrows(ServiceException.class, () -> service.submitForApproval(REVIEW_ID));

            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(review("0"));
            AemGradeReview other = review("4");
            other.setReviewId(999L);
            when(aemGradeReviewMapper.selectAemGradeReviewList(any())).thenReturn(Collections.singletonList(other));
            assertThrows(ServiceException.class, () -> service.submitForApproval(REVIEW_ID));
        }

        @Test
        @DisplayName("提交成功：启动流程、落实例、回写流程ID并推送初审待办")
        @SuppressWarnings("unchecked")
        void submitsAndNotifies()
        {
            AemGradeReview review = review("0");
            review.setCourseId(COURSE_ID);
            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(review);
            when(aemGradeReviewMapper.selectAemGradeReviewList(any()))
                    .thenReturn(Collections.singletonList(review));
            ProcessInstance instance = mock(ProcessInstance.class);
            when(instance.getId()).thenReturn(PROC_ID);
            when(oaWorkflowService.startProcessInstance(eq("aem-grade-review-flow"), eq("gradeReview:" + REVIEW_ID), any()))
                    .thenReturn(instance);
            when(aemGradeReviewMapper.selectCourseTeacherLogin(COURSE_ID, 2L)).thenReturn("teacherA");
            when(aemGradeRecordMapper.selectAemGradeRecordByGradeId(GRADE_ID)).thenReturn(record(2L));
            when(aemGradeReviewMapper.updateAemGradeReview(any())).thenReturn(1);

            assertEquals(1, service.submitForApproval(REVIEW_ID));

            ArgumentCaptor<Map<String, Object>> vars = ArgumentCaptor.forClass(Map.class);
            verify(oaWorkflowService).startProcessInstance(anyString(), anyString(), vars.capture());
            assertEquals("teacherA", vars.getValue().get("deptApprover"));
            assertEquals("aaAdmin", vars.getValue().get("aaApprover"));
            ArgumentCaptor<OaProcessInstance> inst = ArgumentCaptor.forClass(OaProcessInstance.class);
            verify(oaProcessInstanceMapper).insertOaProcessInstance(inst.capture());
            assertEquals(7L, inst.getValue().getStarterId());
            assertEquals(PROC_ID, inst.getValue().getProcInstId());
            verify(eventPublisher).publishEvent(any(TodoPushedEvent.class));
            verify(eventPublisher).publishEvent(any(MessagePushedEvent.class));
        }

        @Test
        @DisplayName("解析课程负责人异常或等于提交人时回落配置")
        @SuppressWarnings("unchecked")
        void fallsBackToConfiguredDeptApprover()
        {
            AemGradeReview review = review("0");
            review.setCourseId(COURSE_ID);
            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(review);
            when(aemGradeReviewMapper.selectAemGradeReviewList(any())).thenReturn(Collections.emptyList());
            ProcessInstance instance = mock(ProcessInstance.class);
            when(instance.getId()).thenReturn(PROC_ID);
            when(oaWorkflowService.startProcessInstance(anyString(), anyString(), any())).thenReturn(instance);
            when(aemGradeRecordMapper.selectAemGradeRecordByGradeId(GRADE_ID)).thenReturn(record(2L));
            when(aemGradeReviewMapper.updateAemGradeReview(any())).thenReturn(1);

            when(aemGradeReviewMapper.selectCourseTeacherLogin(any(), any()))
                    .thenThrow(new IllegalStateException("db down"));
            service.submitForApproval(REVIEW_ID);
            ArgumentCaptor<Map<String, Object>> vars = ArgumentCaptor.forClass(Map.class);
            verify(oaWorkflowService, times(1)).startProcessInstance(anyString(), anyString(), vars.capture());
            assertEquals("deptAdmin", vars.getValue().get("deptApprover"));

            // 重新打桩必须用 doReturn：上一次 stubbing 是 thenThrow，直接 when(mapper.xxx()) 会在求值时抛异常
            org.mockito.Mockito.doReturn(OPERATOR).when(aemGradeReviewMapper).selectCourseTeacherLogin(any(), any());
            AemGradeReview again = review("0");
            again.setCourseId(COURSE_ID);
            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(again);
            service.submitForApproval(REVIEW_ID);
            verify(oaWorkflowService, times(2)).startProcessInstance(anyString(), anyString(), vars.capture());
            assertEquals("deptAdmin", vars.getValue().get("deptApprover"));
        }
    }

    @Nested
    @DisplayName("流程审批")
    class FlowApprove
    {
        @Test
        @DisplayName("未进流程的存量单回退旧单级口径")
        void fallsBackToLegacyWhenNoProcess()
        {
            AemGradeReview review = review("0");
            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(review);
            when(aemGradeReviewMapper.updateAemGradeReview(any())).thenReturn(1);

            assertEquals(1, service.approveReviewByFlow(REVIEW_ID, true, "ok"));

            ArgumentCaptor<AemGradeReview> captor = ArgumentCaptor.forClass(AemGradeReview.class);
            verify(aemGradeReviewMapper).updateAemGradeReview(captor.capture());
            assertEquals("1", captor.getValue().getApproveStatus());
        }

        @Test
        @DisplayName("状态不可审批或驳回无意见均拒绝")
        void rejectsInvalidStage()
        {
            AemGradeReview done = review("1");
            done.setProcInstId(PROC_ID);
            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(done);
            assertThrows(ServiceException.class, () -> service.approveReviewByFlow(REVIEW_ID, true, "ok"));

            AemGradeReview pending = review("0");
            pending.setProcInstId(PROC_ID);
            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(pending);
            assertThrows(ServiceException.class, () -> service.approveReviewByFlow(REVIEW_ID, false, ""));
        }

        @Test
        @DisplayName("初审通过转待教务处终审并推送终审待办")
        void firstStageApproves()
        {
            mockActiveTask("t1", "u1");
            AemGradeReview review = review("0");
            review.setProcInstId(PROC_ID);
            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(review);
            when(aemGradeReviewMapper.updateAemGradeReview(any())).thenReturn(1);

            assertEquals(1, service.approveReviewByFlow(REVIEW_ID, true, "ok"));

            ArgumentCaptor<AemGradeReview> captor = ArgumentCaptor.forClass(AemGradeReview.class);
            verify(aemGradeReviewMapper).updateAemGradeReview(captor.capture());
            assertEquals("4", captor.getValue().getApproveStatus());
            assertEquals(OPERATOR, captor.getValue().getDeptApproveBy());
            verify(oaWorkflowService).completeTask(eq("t1"), eq("u1"), any(), eq("ok"));
            verify(eventPublisher).publishEvent(any(TodoPushedEvent.class));
        }

        @Test
        @DisplayName("初审驳回置 2、结束流程实例并办结待办")
        void firstStageRejects()
        {
            mockActiveTask("t1", null);
            AemGradeReview review = review("0");
            review.setProcInstId(PROC_ID);
            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(review);
            when(aemGradeReviewMapper.updateAemGradeReview(any())).thenReturn(1);
            when(oaProcessInstanceMapper.selectOaProcessInstanceList(any()))
                    .thenReturn(Collections.singletonList(processInstance()));
            SysTodo todo = new SysTodo();
            todo.setTodoId(5L);
            todo.setReceiverId(9L);
            todo.setBusinessId(REVIEW_ID);
            when(sysTodoService.selectTodoList(any())).thenReturn(Collections.singletonList(todo));

            service.approveReviewByFlow(REVIEW_ID, false, "材料不全");

            ArgumentCaptor<AemGradeReview> captor = ArgumentCaptor.forClass(AemGradeReview.class);
            verify(aemGradeReviewMapper).updateAemGradeReview(captor.capture());
            assertEquals("2", captor.getValue().getApproveStatus());
            ArgumentCaptor<OaProcessInstance> inst = ArgumentCaptor.forClass(OaProcessInstance.class);
            verify(oaProcessInstanceMapper).updateOaProcessInstance(inst.capture());
            assertEquals("2", inst.getValue().getProcessStatus());
            verify(sysTodoService).completeTodo(5L, 9L);
        }

        @Test
        @DisplayName("终审通过：回写成绩、置 1、结束流程并通知学生")
        void finalStageApprovesAndWritesBack()
        {
            mockActiveTask("t2", "u2");
            AemGradeReview review = review("4");
            review.setProcInstId(PROC_ID);
            review.setReviewType("0");
            review.setNewScore(91D);
            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(review);
            when(aemGradeReviewMapper.updateAemGradeReview(any())).thenReturn(1);
            when(aemGradeRecordMapper.selectAemGradeRecordByGradeId(GRADE_ID)).thenReturn(record(2L));
            when(aemGradeReviewMapper.selectStudentUserId(STUDENT_ID)).thenReturn(55L);
            when(oaProcessInstanceMapper.selectOaProcessInstanceList(any()))
                    .thenReturn(Collections.singletonList(processInstance()));

            service.approveReviewByFlow(REVIEW_ID, true, "同意");

            ArgumentCaptor<AemGradeReview> captor = ArgumentCaptor.forClass(AemGradeReview.class);
            verify(aemGradeReviewMapper).updateAemGradeReview(captor.capture());
            assertEquals("1", captor.getValue().getApproveStatus());
            assertEquals(OPERATOR, captor.getValue().getAaApproveBy());
            verify(aemGradeRecordService).calculateStudentGpa(eq(STUDENT_ID), eq(2L), any());
            // 申请人消息 + 学生通知
            verify(eventPublisher, times(2)).publishEvent(any(MessagePushedEvent.class));
        }

        @Test
        @DisplayName("终审驳回置 2 并结束流程")
        void finalStageRejects()
        {
            mockActiveTask("t2", "u2");
            AemGradeReview review = review("4");
            review.setProcInstId(PROC_ID);
            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(review);
            when(aemGradeReviewMapper.updateAemGradeReview(any())).thenReturn(1);
            when(oaProcessInstanceMapper.selectOaProcessInstanceList(any()))
                    .thenReturn(Collections.singletonList(processInstance()));

            service.approveReviewByFlow(REVIEW_ID, false, "不同意");

            ArgumentCaptor<AemGradeReview> captor = ArgumentCaptor.forClass(AemGradeReview.class);
            verify(aemGradeReviewMapper).updateAemGradeReview(captor.capture());
            assertEquals("2", captor.getValue().getApproveStatus());
        }

        @Test
        @DisplayName("流程实例不存在或无待办任务时拒绝")
        void rejectsWhenNoActiveTask()
        {
            AemGradeReview review = review("0");
            review.setProcInstId(PROC_ID);
            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(review);

            when(oaWorkflowService.getProcessInstanceDetail(PROC_ID)).thenReturn(null);
            assertThrows(ServiceException.class, () -> service.approveReviewByFlow(REVIEW_ID, true, "ok"));

            when(oaWorkflowService.getProcessInstanceDetail(PROC_ID)).thenReturn(new HashMap<>());
            assertThrows(ServiceException.class, () -> service.approveReviewByFlow(REVIEW_ID, true, "ok"));
        }
    }

    @Nested
    @DisplayName("撤销与追溯")
    class CancelAndTrace
    {
        @Test
        @DisplayName("非审批中状态或非申请人且非管理员时拒绝撤销")
        void rejectsInvalidCancel()
        {
            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(null);
            assertThrows(ServiceException.class, () -> service.cancelByApplicant(REVIEW_ID, OPERATOR));

            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(review("1"));
            assertThrows(ServiceException.class, () -> service.cancelByApplicant(REVIEW_ID, OPERATOR));

            AemGradeReview others = review("0");
            others.setCreateBy("someone");
            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(others);
            assertThrows(ServiceException.class, () -> service.cancelByApplicant(REVIEW_ID, OPERATOR));
        }

        @Test
        @DisplayName("申请人撤销置 3，流程取消失败不阻断")
        void cancelsAndSwallowsWorkflowError()
        {
            AemGradeReview review = review("0");
            review.setProcInstId(PROC_ID);
            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(review);
            when(aemGradeReviewMapper.updateAemGradeReview(any())).thenReturn(1);
            org.mockito.Mockito.doThrow(new IllegalStateException("flow down"))
                    .when(oaWorkflowService).cancelProcessInstance(PROC_ID, "申请人撤销");
            when(oaProcessInstanceMapper.selectOaProcessInstanceList(any()))
                    .thenReturn(Collections.singletonList(processInstance()));

            assertEquals(1, service.cancelByApplicant(REVIEW_ID, OPERATOR));

            ArgumentCaptor<AemGradeReview> captor = ArgumentCaptor.forClass(AemGradeReview.class);
            verify(aemGradeReviewMapper).updateAemGradeReview(captor.capture());
            assertEquals("3", captor.getValue().getApproveStatus());
            ArgumentCaptor<OaProcessInstance> inst = ArgumentCaptor.forClass(OaProcessInstance.class);
            verify(oaProcessInstanceMapper).updateOaProcessInstance(inst.capture());
            assertEquals("3", inst.getValue().getProcessStatus());
        }

        @Test
        @DisplayName("管理员可撤销他人申请")
        void adminCanCancelOthers()
        {
            security.when(SecurityUtils::isAdmin).thenReturn(true);
            AemGradeReview review = review("0");
            review.setCreateBy("someone");
            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(review);
            when(aemGradeReviewMapper.updateAemGradeReview(any())).thenReturn(1);

            assertEquals(1, service.cancelByApplicant(REVIEW_ID, OPERATOR));
        }

        @Test
        @DisplayName("未进流程或记录缺失时追溯返回 null，否则返回流程明细")
        void tracesProcess()
        {
            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(null);
            assertNull(service.traceReview(REVIEW_ID));

            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(review("0"));
            assertNull(service.traceReview(REVIEW_ID));

            AemGradeReview inFlow = review("0");
            inFlow.setProcInstId(PROC_ID);
            when(aemGradeReviewMapper.selectAemGradeReviewByReviewId(REVIEW_ID)).thenReturn(inFlow);
            Map<String, Object> detail = new HashMap<>();
            detail.put("procInstId", PROC_ID);
            when(oaWorkflowService.getProcessInstanceDetail(PROC_ID)).thenReturn(detail);
            assertEquals(PROC_ID, service.traceReview(REVIEW_ID).get("procInstId"));
        }
    }

    private void mockActiveTask(String taskId, String assignee)
    {
        Map<String, Object> task = new HashMap<>();
        task.put("taskId", taskId);
        task.put("assignee", assignee);
        task.put("endTime", null);
        Map<String, Object> detail = new HashMap<>();
        detail.put("tasks", new ArrayList<>(Collections.singletonList(task)));
        when(oaWorkflowService.getProcessInstanceDetail(PROC_ID)).thenReturn(detail);
    }

    private AemGradeReview review(String approveStatus)
    {
        AemGradeReview review = new AemGradeReview();
        review.setReviewId(REVIEW_ID);
        review.setGradeId(GRADE_ID);
        review.setStudentId(STUDENT_ID);
        review.setCourseId(null);
        review.setReviewReason("录入错误");
        review.setApproveStatus(approveStatus);
        review.setCreateBy(OPERATOR);
        return review;
    }

    private AemGradeRecord record(Long semesterId)
    {
        AemGradeRecord record = new AemGradeRecord();
        record.setGradeId(GRADE_ID);
        record.setStudentId(STUDENT_ID);
        record.setSemesterId(semesterId);
        return record;
    }

    private SysUser user(Long userId)
    {
        SysUser user = new SysUser();
        user.setUserId(userId);
        user.setUserName("receiver");
        return user;
    }

    private OaProcessInstance processInstance()
    {
        OaProcessInstance instance = new OaProcessInstance();
        instance.setProcInstId(PROC_ID);
        instance.setProcessStatus("0");
        return instance;
    }
}
