package com.yu.sam.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.flowable.engine.runtime.ProcessInstance;
import org.flowable.task.api.Task;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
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

import com.yu.common.core.domain.entity.SysDept;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.exception.ServiceException;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.oa.domain.OaProcessInstance;
import com.yu.oa.mapper.OaProcessInstanceMapper;
import com.yu.oa.workflow.service.impl.OaWorkflowServiceImpl;
import com.yu.sam.domain.SamStatusChange;
import com.yu.sam.domain.SamStudent;
import com.yu.sam.mapper.SamLinkageMapper;
import com.yu.sam.mapper.SamStatusChangeMapper;
import com.yu.sam.mapper.SamStudentMapper;
import com.yu.sam.workflow.StatusChangeApprovalHandler;
import com.yu.system.domain.SysTodo;
import com.yu.system.notify.MessagePushedEvent;
import com.yu.system.notify.TodoPushedEvent;
import com.yu.system.service.impl.SysDeptServiceImpl;
import com.yu.system.service.impl.SysMessageServiceImpl;
import com.yu.system.service.impl.SysTodoServiceImpl;
import com.yu.system.service.impl.SysUserServiceImpl;

/**
 * 学籍异动服务单元测试（G5 覆盖率爬坡 · V6.48）。
 *
 * <p>纯 Mockito + mockStatic(SecurityUtils) 隔离 Flowable、Mapper 与消息服务，
 * 覆盖提交审批、通过回写、驳回、撤销、流程追踪五条链路的正常与异常分支。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SamStatusChangeServiceImplTest {

    private static final Long CHANGE_ID = 100L;
    private static final Long STUDENT_ID = 200L;
    private static final String PROC_INST_ID = "proc-1";
    private static final Long RECEIVER_ID = 9L;

    @Mock
    private SamStatusChangeMapper samStatusChangeMapper;

    @Mock
    private SamStudentMapper samStudentMapper;

    @Mock
    private SamLinkageMapper samLinkageMapper;

    @Mock
    private StatusChangeApprovalHandler approvalHandler;

    @Mock
    private OaWorkflowServiceImpl oaWorkflowService;

    @Mock
    private OaProcessInstanceMapper oaProcessInstanceMapper;

    @Mock
    private SysDeptServiceImpl sysDeptService;

    @Mock
    private SysUserServiceImpl sysUserService;

    @Mock
    private SysMessageServiceImpl sysMessageService;

    @Mock
    private SysTodoServiceImpl sysTodoService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private SamStatusChangeServiceImpl service;

    private MockedStatic<SecurityUtils> securityUtils;

    @BeforeEach
    void setUp() {
        securityUtils = mockStatic(SecurityUtils.class);
        securityUtils.when(SecurityUtils::getUsername).thenReturn("applicant");
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(88L);
        securityUtils.when(SecurityUtils::getLoginUser).thenReturn(loginUser);

        when(sysUserService.selectUserByUserName(anyString())).thenReturn(user(RECEIVER_ID, "approver"));
        when(samStatusChangeMapper.updateSamStatusChange(any())).thenReturn(1);
        when(samStatusChangeMapper.insertSamStatusChange(any())).thenReturn(1);
    }

    @AfterEach
    void tearDown() {
        securityUtils.close();
    }

    private SysUser user(Long id, String userName) {
        SysUser user = new SysUser();
        user.setUserId(id);
        user.setUserName(userName);
        return user;
    }

    private SamStatusChange change(String status, String procInstId) {
        SamStatusChange change = new SamStatusChange();
        change.setChangeId(CHANGE_ID);
        change.setStudentId(STUDENT_ID);
        change.setChangeType("0");
        change.setApproveStatus(status);
        change.setCreateBy("applicant");
        change.setProcInstId(procInstId);
        return change;
    }

    private SamStudent student() {
        SamStudent student = new SamStudent();
        student.setStudentId(STUDENT_ID);
        student.setDeptId(5L);
        return student;
    }

    private ProcessInstance processInstance(String id) {
        ProcessInstance instance = mock(ProcessInstance.class);
        when(instance.getId()).thenReturn(id);
        return instance;
    }

    @Test
    @DisplayName("查询委托：单条、列表与本人申请直通 Mapper")
    void delegates() {
        when(samStatusChangeMapper.selectSamStatusChangeByChangeId(CHANGE_ID)).thenReturn(change("0", null));
        when(samStatusChangeMapper.selectSamStatusChangeList(any())).thenReturn(Collections.singletonList(change("0", null)));
        when(samStatusChangeMapper.selectMyStatusChangeList(any())).thenReturn(Collections.singletonList(change("0", null)));

        assertNotNull(service.selectSamStatusChangeByChangeId(CHANGE_ID));
        assertEquals(1, service.selectSamStatusChangeList(new SamStatusChange()).size());
        assertEquals(1, service.selectMyStatusChangeList(new SamStatusChange()).size());
    }

    @Test
    @DisplayName("新增：已有处理中申请拒绝；学生为空跳过重复校验")
    void insertValidation() {
        SamStatusChange pending = change("0", null);
        when(samStatusChangeMapper.selectMyStatusChangeList(any())).thenReturn(Collections.singletonList(pending));
        SamStatusChange request = change(null, null);
        request.setCreateBy(null);
        assertThrows(ServiceException.class, () -> service.insertSamStatusChange(request));

        SamStatusChange noStudent = new SamStatusChange();
        noStudent.setChangeType("0");
        clearInvocations(samStatusChangeMapper);
        assertEquals(1, service.insertSamStatusChange(noStudent));
        verify(samStatusChangeMapper, never()).selectMyStatusChangeList(any());
        assertEquals("0", noStudent.getApproveStatus());
        assertNotNull(noStudent.getCreateTime());
        assertEquals("applicant", noStudent.getCreateBy());
    }

    @Test
    @DisplayName("新增：无待审记录且已带创建人时保留原值")
    void insertSuccessWithExplicitCreator() {
        when(samStatusChangeMapper.selectMyStatusChangeList(any())).thenReturn(Collections.emptyList());
        SamStatusChange request = change(null, null);
        request.setCreateBy("portal-user");

        assertEquals(1, service.insertSamStatusChange(request));
        assertEquals("portal-user", request.getCreateBy());
    }

    @Test
    @DisplayName("修改：已审批拒绝；不存在或待审可改并刷新更新时间")
    void update() {
        when(samStatusChangeMapper.selectSamStatusChangeByChangeId(CHANGE_ID)).thenReturn(change("1", null));
        SamStatusChange approved = change("0", null);
        approved.setChangeId(CHANGE_ID);
        assertThrows(ServiceException.class, () -> service.updateSamStatusChange(approved));

        when(samStatusChangeMapper.selectSamStatusChangeByChangeId(CHANGE_ID)).thenReturn(null);
        SamStatusChange missing = new SamStatusChange();
        missing.setChangeId(CHANGE_ID);
        assertEquals(1, service.updateSamStatusChange(missing));
        assertNotNull(missing.getUpdateTime());

        when(samStatusChangeMapper.selectSamStatusChangeByChangeId(CHANGE_ID)).thenReturn(change("0", null));
        SamStatusChange pending = new SamStatusChange();
        pending.setChangeId(CHANGE_ID);
        assertEquals(1, service.updateSamStatusChange(pending));
    }

    @Test
    @DisplayName("删除：单条与批量直通 Mapper")
    void deletes() {
        when(samStatusChangeMapper.deleteSamStatusChangeByChangeId(CHANGE_ID)).thenReturn(1);
        when(samStatusChangeMapper.deleteSamStatusChangeByChangeIds(any())).thenReturn(2);

        assertEquals(1, service.deleteSamStatusChangeByChangeId(CHANGE_ID));
        assertEquals(2, service.deleteSamStatusChangeByChangeIds(new Long[] { CHANGE_ID, 101L }));
    }

    @Test
    @DisplayName("提交审批：记录不存在或校验失败拒绝")
    void submitValidation() {
        when(samStatusChangeMapper.selectSamStatusChangeByChangeId(CHANGE_ID)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.submitForApproval(CHANGE_ID));

        when(samStatusChangeMapper.selectSamStatusChangeByChangeId(CHANGE_ID)).thenReturn(change("0", null));
        when(approvalHandler.validate(any())).thenReturn("无效的异动类型");
        assertThrows(ServiceException.class, () -> service.submitForApproval(CHANGE_ID));
        verify(oaWorkflowService, never()).startProcessInstance(anyString(), anyString(), anyMap());
    }

    @Test
    @DisplayName("提交审批：院系负责人优先，流程实例与待办消息齐备")
    void submitSuccessWithDeptLeader() {
        when(samStatusChangeMapper.selectSamStatusChangeByChangeId(CHANGE_ID)).thenReturn(change("0", null));
        when(approvalHandler.validate(any())).thenReturn(null);
        SamStudent student = student();
        when(samStudentMapper.selectSamStudentByStudentId(STUDENT_ID)).thenReturn(student);
        SysDept dept = new SysDept();
        dept.setLeader("leader1");
        when(sysDeptService.selectDeptById(5L)).thenReturn(dept);
        ProcessInstance processInstance = processInstance(PROC_INST_ID);
        when(oaWorkflowService.startProcessInstance(eq("sam-status-change-flow"), eq("statusChange:" + CHANGE_ID), anyMap()))
                .thenReturn(processInstance);

        assertEquals(1, service.submitForApproval(CHANGE_ID));

        ArgumentCaptor<Map<String, Object>> variableCaptor = ArgumentCaptor.forClass(Map.class);
        verify(oaWorkflowService).startProcessInstance(eq("sam-status-change-flow"), eq("statusChange:" + CHANGE_ID), variableCaptor.capture());
        assertEquals("leader1", variableCaptor.getValue().get("deptApprover"));
        assertEquals("admin", variableCaptor.getValue().get("aaApprover"));
        assertEquals("applicant", variableCaptor.getValue().get("starter"));

        ArgumentCaptor<OaProcessInstance> instanceCaptor = ArgumentCaptor.forClass(OaProcessInstance.class);
        verify(oaProcessInstanceMapper).insertOaProcessInstance(instanceCaptor.capture());
        assertEquals("statusChange", instanceCaptor.getValue().getBusinessType());
        assertEquals(PROC_INST_ID, instanceCaptor.getValue().getProcInstId());
        assertEquals(Long.valueOf(88L), instanceCaptor.getValue().getStarterId());

        ArgumentCaptor<SamStatusChange> updateCaptor = ArgumentCaptor.forClass(SamStatusChange.class);
        verify(samStatusChangeMapper).updateSamStatusChange(updateCaptor.capture());
        assertEquals(PROC_INST_ID, updateCaptor.getValue().getProcInstId());
        assertEquals("0", updateCaptor.getValue().getApproveStatus());

        verify(eventPublisher).publishEvent(any(TodoPushedEvent.class));
        verify(eventPublisher).publishEvent(any(MessagePushedEvent.class));
    }

    @Test
    @DisplayName("提交审批：院系负责人缺失/为空/等于发起人时回落 admin")
    void submitApproverFallback() {
        when(samStatusChangeMapper.selectSamStatusChangeByChangeId(CHANGE_ID)).thenReturn(change("0", null));
        when(approvalHandler.validate(any())).thenReturn(null);
        ProcessInstance processInstance = processInstance(PROC_INST_ID);
        when(oaWorkflowService.startProcessInstance(anyString(), anyString(), anyMap()))
                .thenReturn(processInstance);

        when(samStudentMapper.selectSamStudentByStudentId(STUDENT_ID)).thenReturn(null);
        service.submitForApproval(CHANGE_ID);

        when(samStudentMapper.selectSamStudentByStudentId(STUDENT_ID)).thenReturn(student());
        when(sysDeptService.selectDeptById(5L)).thenReturn(null);
        service.submitForApproval(CHANGE_ID);

        SysDept blankLeader = new SysDept();
        blankLeader.setLeader("  ");
        when(sysDeptService.selectDeptById(5L)).thenReturn(blankLeader);
        service.submitForApproval(CHANGE_ID);

        SysDept selfLeader = new SysDept();
        selfLeader.setLeader("applicant");
        when(sysDeptService.selectDeptById(5L)).thenReturn(selfLeader);
        service.submitForApproval(CHANGE_ID);

        ArgumentCaptor<Map<String, Object>> captor = ArgumentCaptor.forClass(Map.class);
        verify(oaWorkflowService, times(4)).startProcessInstance(anyString(), anyString(), captor.capture());
        captor.getAllValues().forEach(variables -> assertEquals("admin", variables.get("deptApprover")));
    }

    @Test
    @DisplayName("提交审批：待办推送异常不影响主流程")
    void submitNotifyFailure() {
        when(samStatusChangeMapper.selectSamStatusChangeByChangeId(CHANGE_ID)).thenReturn(change("0", null));
        when(approvalHandler.validate(any())).thenReturn(null);
        when(samStudentMapper.selectSamStudentByStudentId(STUDENT_ID)).thenReturn(null);
        ProcessInstance processInstance = processInstance(PROC_INST_ID);
        when(oaWorkflowService.startProcessInstance(anyString(), anyString(), anyMap()))
                .thenReturn(processInstance);
        doThrow(new RuntimeException("mq down")).when(eventPublisher).publishEvent(any(Object.class));

        assertEquals(1, service.submitForApproval(CHANGE_ID));
    }

    @Test
    @DisplayName("审批通过：记录不存在时拒绝，不调用流程完成")
    void approveMissing() {
        when(samStatusChangeMapper.selectSamStatusChangeByChangeId(CHANGE_ID)).thenReturn(null);

        assertThrows(ServiceException.class, () -> service.approveChange(CHANGE_ID, "task-1", "同意"));
        verify(oaWorkflowService, never()).completeTask(anyString(), anyString(), anyMap(), anyString());
    }

    @Test
    @DisplayName("审批通过：流程未结束只完成任务不回写；用户解析异常不阻断")
    void approveNotFinished() {
        when(samStatusChangeMapper.selectSamStatusChangeByChangeId(CHANGE_ID)).thenReturn(change("0", PROC_INST_ID));
        when(oaWorkflowService.listProcessInstances(null, null, "running"))
                .thenReturn(Collections.singletonList(Collections.singletonMap("processInstanceId", PROC_INST_ID)));
        when(oaWorkflowService.getProcessInstanceDetail(PROC_INST_ID)).thenReturn(new HashMap<>());
        when(sysUserService.selectUserByUserName(anyString())).thenThrow(new RuntimeException("db down"));

        assertEquals(1, service.approveChange(CHANGE_ID, "task-1", "同意"));
        verify(oaWorkflowService).completeTask(eq("task-1"), eq("applicant"), anyMap(), eq("同意"));
        verify(samStatusChangeMapper, never()).updateSamStatusChange(any());
    }

    @Test
    @DisplayName("审批通过：末级回写学籍状态、执行联动、通知并办结待办")
    void approveFinishedWithLinkage() {
        SamStatusChange change = change("0", PROC_INST_ID);
        when(samStatusChangeMapper.selectSamStatusChangeByChangeId(CHANGE_ID)).thenReturn(change);
        when(oaWorkflowService.listProcessInstances(null, null, "running")).thenReturn(Collections.emptyList());
        SamStudent student = student();
        when(samStudentMapper.selectSamStudentByStudentId(STUDENT_ID)).thenReturn(student);
        when(approvalHandler.resolveTargetStatus("0", null)).thenReturn("1");
        when(approvalHandler.buildLinkageActions(student, "1")).thenReturn(Arrays.asList(
                "FREEZE_ENROLLMENT:" + STUDENT_ID, "FLAG_GRADE:" + STUDENT_ID, "STOP_PAYMENT:" + STUDENT_ID));
        SysTodo matched = new SysTodo();
        matched.setTodoId(7L);
        matched.setReceiverId(RECEIVER_ID);
        matched.setBusinessId(CHANGE_ID);
        SysTodo other = new SysTodo();
        other.setTodoId(8L);
        other.setReceiverId(RECEIVER_ID);
        other.setBusinessId(101L);
        when(sysTodoService.selectTodoList(any())).thenReturn(Arrays.asList(matched, other));
        OaProcessInstance processInstance = new OaProcessInstance();
        processInstance.setProcInstId(PROC_INST_ID);
        when(oaProcessInstanceMapper.selectOaProcessInstanceList(any()))
                .thenReturn(Collections.singletonList(processInstance));

        assertEquals(1, service.approveChange(CHANGE_ID, "task-1", "通过"));

        ArgumentCaptor<SamStudent> studentCaptor = ArgumentCaptor.forClass(SamStudent.class);
        verify(samStudentMapper).updateSamStudent(studentCaptor.capture());
        assertEquals("1", studentCaptor.getValue().getStudentStatus());
        verify(samLinkageMapper).freezeEnrollment(STUDENT_ID);
        verify(samLinkageMapper).flagGradeRecords(eq(STUDENT_ID), eq("学籍异动标记-1"));
        verify(samLinkageMapper).stopPayment(STUDENT_ID);

        ArgumentCaptor<SamStatusChange> updateCaptor = ArgumentCaptor.forClass(SamStatusChange.class);
        verify(samStatusChangeMapper).updateSamStatusChange(updateCaptor.capture());
        assertEquals("1", updateCaptor.getValue().getApproveStatus());
        assertEquals("applicant", updateCaptor.getValue().getApproveBy());
        assertEquals("1", updateCaptor.getValue().getNewStatus());
        verify(sysTodoService).completeTodo(7L, RECEIVER_ID);
        verify(sysTodoService, never()).completeTodo(eq(8L), any());

        ArgumentCaptor<OaProcessInstance> instanceCaptor = ArgumentCaptor.forClass(OaProcessInstance.class);
        verify(oaProcessInstanceMapper).updateOaProcessInstance(instanceCaptor.capture());
        assertEquals("1", instanceCaptor.getValue().getProcessStatus());
        verify(eventPublisher).publishEvent(any(MessagePushedEvent.class));
    }

    @Test
    @DisplayName("审批通过：目标状态为空时跳过学籍回写与联动")
    void approveFinishedWithoutTargetStatus() {
        when(samStatusChangeMapper.selectSamStatusChangeByChangeId(CHANGE_ID)).thenReturn(change("0", null));
        when(oaWorkflowService.listProcessInstances(null, null, "running")).thenReturn(Collections.emptyList());
        when(approvalHandler.resolveTargetStatus("0", null)).thenReturn(null);

        assertEquals(1, service.approveChange(CHANGE_ID, "task-1", null));

        verify(samStudentMapper, never()).updateSamStudent(any());
        verify(samLinkageMapper, never()).freezeEnrollment(any());
        ArgumentCaptor<SamStatusChange> captor = ArgumentCaptor.forClass(SamStatusChange.class);
        verify(samStatusChangeMapper).updateSamStatusChange(captor.capture());
        assertNull(captor.getValue().getNewStatus());
        assertEquals("1", captor.getValue().getApproveStatus());
    }

    @Test
    @DisplayName("审批通过：复学联动执行解冻与恢复缴费")
    void approveResumeLinkage() {
        SamStatusChange resume = change("0", null);
        resume.setChangeType("1");
        when(samStatusChangeMapper.selectSamStatusChangeByChangeId(CHANGE_ID)).thenReturn(resume);
        when(oaWorkflowService.listProcessInstances(null, null, "running")).thenReturn(Collections.emptyList());
        SamStudent student = student();
        when(samStudentMapper.selectSamStudentByStudentId(STUDENT_ID)).thenReturn(student);
        when(approvalHandler.resolveTargetStatus("1", null)).thenReturn("0");
        when(approvalHandler.buildLinkageActions(student, "0")).thenReturn(Arrays.asList(
                "UNFREEZE_ENROLLMENT:" + STUDENT_ID, "RESUME_PAYMENT:" + STUDENT_ID, "UNKNOWN:" + STUDENT_ID));

        service.approveChange(CHANGE_ID, "task-1", "复学");

        verify(samLinkageMapper).unfreezeEnrollment(STUDENT_ID);
        verify(samLinkageMapper).resumePayment(STUDENT_ID);
        verify(samLinkageMapper, never()).freezeEnrollment(any());
    }

    @Test
    @DisplayName("审批通过：待办查询异常被吞掉，主流程仍成功")
    void approveTodoFailure() {
        when(samStatusChangeMapper.selectSamStatusChangeByChangeId(CHANGE_ID)).thenReturn(change("0", null));
        when(oaWorkflowService.listProcessInstances(null, null, "running")).thenReturn(Collections.emptyList());
        when(approvalHandler.resolveTargetStatus("0", null)).thenReturn("1");
        when(sysTodoService.selectTodoList(any())).thenThrow(new RuntimeException("db down"));
        doThrow(new RuntimeException("mq down")).when(eventPublisher).publishEvent(any(Object.class));

        assertEquals(1, service.approveChange(CHANGE_ID, "task-1", "通过"));
    }

    @Test
    @DisplayName("驳回：记录不存在拒绝；成功写驳回状态并按有无意见通知")
    void reject() {
        when(samStatusChangeMapper.selectSamStatusChangeByChangeId(CHANGE_ID)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.rejectChange(CHANGE_ID, "task-1", "意见"));

        when(samStatusChangeMapper.selectSamStatusChangeByChangeId(CHANGE_ID)).thenReturn(change("0", PROC_INST_ID));
        assertEquals(1, service.rejectChange(CHANGE_ID, "task-1", null));

        ArgumentCaptor<SamStatusChange> updateCaptor = ArgumentCaptor.forClass(SamStatusChange.class);
        verify(samStatusChangeMapper).updateSamStatusChange(updateCaptor.capture());
        assertEquals("2", updateCaptor.getValue().getApproveStatus());
        assertEquals("applicant", updateCaptor.getValue().getApproveBy());
        verify(oaWorkflowService).rejectTask("task-1", "applicant", null);

        ArgumentCaptor<MessagePushedEvent> messageCaptor = ArgumentCaptor.forClass(MessagePushedEvent.class);
        verify(eventPublisher).publishEvent(messageCaptor.capture());
        assertTrue(messageCaptor.getValue().getMessage().getContent().contains("意见：无"));

        assertEquals(1, service.rejectChange(CHANGE_ID, "task-2", "材料不全"));
        ArgumentCaptor<MessagePushedEvent> secondCaptor = ArgumentCaptor.forClass(MessagePushedEvent.class);
        verify(eventPublisher, times(2)).publishEvent(secondCaptor.capture());
        assertTrue(secondCaptor.getAllValues().get(1).getMessage().getContent().contains("材料不全"));
        verify(oaWorkflowService).rejectTask("task-2", "applicant", "材料不全");
    }

    @Test
    @DisplayName("待审判断：null/空列表为 false，非空为 true")
    void hasPendingChange() {
        when(samStatusChangeMapper.selectMyStatusChangeList(any())).thenReturn(null);
        assertFalse(service.hasPendingChange(STUDENT_ID));

        when(samStatusChangeMapper.selectMyStatusChangeList(any())).thenReturn(Collections.emptyList());
        assertFalse(service.hasPendingChange(STUDENT_ID));

        when(samStatusChangeMapper.selectMyStatusChangeList(any())).thenReturn(Collections.singletonList(change("0", null)));
        assertTrue(service.hasPendingChange(STUDENT_ID));
    }

    @Test
    @DisplayName("撤销：记录不存在或非待审拒绝")
    void cancelValidation() {
        when(samStatusChangeMapper.selectSamStatusChangeByChangeId(CHANGE_ID)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.cancelByApplicant(CHANGE_ID, "applicant"));

        when(samStatusChangeMapper.selectSamStatusChangeByChangeId(CHANGE_ID)).thenReturn(change("1", PROC_INST_ID));
        assertThrows(ServiceException.class, () -> service.cancelByApplicant(CHANGE_ID, "applicant"));
    }

    @Test
    @DisplayName("撤销：无流程实例只落库；有流程实例撤销并更新实例状态")
    void cancelWithAndWithoutProcess() {
        when(samStatusChangeMapper.selectSamStatusChangeByChangeId(CHANGE_ID)).thenReturn(change("0", null));
        assertEquals(1, service.cancelByApplicant(CHANGE_ID, "applicant"));
        verify(oaWorkflowService, never()).cancelProcessInstance(anyString(), anyString());

        when(samStatusChangeMapper.selectSamStatusChangeByChangeId(CHANGE_ID)).thenReturn(change("0", PROC_INST_ID));
        OaProcessInstance instance = new OaProcessInstance();
        instance.setProcInstId(PROC_INST_ID);
        when(oaProcessInstanceMapper.selectOaProcessInstanceList(any())).thenReturn(Collections.singletonList(instance));
        assertEquals(1, service.cancelByApplicant(CHANGE_ID, "applicant"));

        verify(oaWorkflowService).cancelProcessInstance(PROC_INST_ID, "申请人撤销");
        assertEquals("3", instance.getProcessStatus());
        assertNotNull(instance.getEndTime());
        ArgumentCaptor<SamStatusChange> captor = ArgumentCaptor.forClass(SamStatusChange.class);
        verify(samStatusChangeMapper, times(2)).updateSamStatusChange(captor.capture());
        assertEquals("3", captor.getAllValues().get(1).getApproveStatus());
        assertEquals("申请人撤销", captor.getAllValues().get(1).getApproveOpinion());
    }

    @Test
    @DisplayName("撤销：流程取消失败仍继续落库，实例查询为空不更新")
    void cancelProcessFailureAndEmptyInstance() {
        when(samStatusChangeMapper.selectSamStatusChangeByChangeId(CHANGE_ID)).thenReturn(change("0", PROC_INST_ID));
        when(oaProcessInstanceMapper.selectOaProcessInstanceList(any())).thenReturn(Collections.emptyList());
        org.mockito.Mockito.doThrow(new RuntimeException("flowable down"))
                .when(oaWorkflowService).cancelProcessInstance(PROC_INST_ID, "申请人撤销");

        assertEquals(1, service.cancelByApplicant(CHANGE_ID, "applicant"));
        verify(oaProcessInstanceMapper, never()).updateOaProcessInstance(any());
    }

    @Test
    @DisplayName("流程追踪：记录/流程实例缺失返回 null，否则返回详情")
    void traceChange() {
        when(samStatusChangeMapper.selectSamStatusChangeByChangeId(CHANGE_ID)).thenReturn(null);
        assertNull(service.traceChange(CHANGE_ID));

        when(samStatusChangeMapper.selectSamStatusChangeByChangeId(CHANGE_ID)).thenReturn(change("0", null));
        assertNull(service.traceChange(CHANGE_ID));

        when(samStatusChangeMapper.selectSamStatusChangeByChangeId(CHANGE_ID)).thenReturn(change("0", PROC_INST_ID));
        when(oaWorkflowService.getProcessInstanceDetail(PROC_INST_ID))
                .thenReturn(Collections.singletonMap("processInstanceId", PROC_INST_ID));
        assertEquals(PROC_INST_ID, service.traceChange(CHANGE_ID).get("processInstanceId"));
    }

    @Test
    @DisplayName("提交审批：审批人解析为空或异常时静默跳过推送")
    void submitNotifyReceiverMissingOrThrows() {
        when(samStatusChangeMapper.selectSamStatusChangeByChangeId(CHANGE_ID)).thenReturn(change("0", null));
        when(approvalHandler.validate(any())).thenReturn(null);
        when(samStudentMapper.selectSamStudentByStudentId(STUDENT_ID)).thenReturn(null);
        ProcessInstance processInstance = processInstance(PROC_INST_ID);
        when(oaWorkflowService.startProcessInstance(anyString(), anyString(), anyMap()))
                .thenReturn(processInstance);

        when(sysUserService.selectUserByUserName(anyString())).thenReturn(null);
        assertEquals(1, service.submitForApproval(CHANGE_ID));

        when(sysUserService.selectUserByUserName(anyString())).thenThrow(new RuntimeException("db down"));
        assertEquals(1, service.submitForApproval(CHANGE_ID));

        verify(eventPublisher, never()).publishEvent(any(TodoPushedEvent.class));
        verify(eventPublisher, never()).publishEvent(any(MessagePushedEvent.class));
    }

    @Test
    @DisplayName("审批通过：申请人为空时不推送结果消息")
    void approveFinishedWithoutApplicant() {
        SamStatusChange noApplicant = change("0", null);
        noApplicant.setCreateBy(null);
        when(samStatusChangeMapper.selectSamStatusChangeByChangeId(CHANGE_ID)).thenReturn(noApplicant);
        when(oaWorkflowService.listProcessInstances(null, null, "running")).thenReturn(Collections.emptyList());
        when(approvalHandler.resolveTargetStatus("0", null)).thenReturn(null);

        assertEquals(1, service.approveChange(CHANGE_ID, "task-1", "通过"));

        verify(eventPublisher, never()).publishEvent(any(MessagePushedEvent.class));
        verify(samStatusChangeMapper).updateSamStatusChange(any());
    }

    @Test
    @DisplayName("流程结束判断：存在同实例待办且实例已结束则放行回写")
    void processFinishedWithRemainingTask() {
        when(samStatusChangeMapper.selectSamStatusChangeByChangeId(CHANGE_ID)).thenReturn(change("0", PROC_INST_ID));
        Task task = mock(Task.class);
        when(task.getProcessInstanceId()).thenReturn(PROC_INST_ID);
        when(oaWorkflowService.listTodoTasks("applicant", null)).thenReturn(Collections.singletonList(task));
        when(oaWorkflowService.listProcessInstances(null, null, "running"))
                .thenReturn(Collections.singletonList(Collections.singletonMap("processInstanceId", PROC_INST_ID)));
        Map<String, Object> detail = new HashMap<>();
        detail.put("endTime", "2026-12-11");
        when(oaWorkflowService.getProcessInstanceDetail(PROC_INST_ID)).thenReturn(detail);
        when(approvalHandler.resolveTargetStatus("0", null)).thenReturn(null);

        assertEquals(1, service.approveChange(CHANGE_ID, "task-1", "通过"));

        verify(samStatusChangeMapper).updateSamStatusChange(any());
    }
    @Test
    @DisplayName("流程结束判断：实例详情为空或已有 endTime 均视为结束")
    void processFinishedByDetail() {
        when(samStatusChangeMapper.selectSamStatusChangeByChangeId(CHANGE_ID)).thenReturn(change("0", PROC_INST_ID));
        when(oaWorkflowService.listProcessInstances(null, null, "running"))
                .thenReturn(Collections.singletonList(Collections.singletonMap("processInstanceId", PROC_INST_ID)));
        when(oaWorkflowService.getProcessInstanceDetail(PROC_INST_ID)).thenReturn(null);
        when(approvalHandler.resolveTargetStatus(any(), any())).thenReturn(null);

        service.approveChange(CHANGE_ID, "task-1", "通过");
        verify(samStatusChangeMapper).updateSamStatusChange(any());

        Map<String, Object> finished = new HashMap<>();
        finished.put("endTime", "2026-12-11");
        when(oaWorkflowService.getProcessInstanceDetail(PROC_INST_ID)).thenReturn(finished);
        service.approveChange(CHANGE_ID, "task-1", "通过");
        verify(samStatusChangeMapper, times(2)).updateSamStatusChange(any());
    }
}
