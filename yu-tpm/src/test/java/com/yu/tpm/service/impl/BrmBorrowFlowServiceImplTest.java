package com.yu.tpm.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.flowable.engine.runtime.ProcessInstance;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.brm.domain.BrmClassroomBorrow;
import com.yu.brm.facade.BrmCollaborationFacade;
import com.yu.common.core.domain.entity.SysDept;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.exception.ServiceException;
import com.yu.oa.domain.OaProcessInstance;
import com.yu.oa.mapper.OaProcessInstanceMapper;
import com.yu.oa.workflow.service.impl.OaWorkflowServiceImpl;
import com.yu.system.domain.SysTodo;
import com.yu.system.service.impl.SysDeptServiceImpl;
import com.yu.system.service.impl.SysMessageServiceImpl;
import com.yu.system.service.impl.SysTodoServiceImpl;
import com.yu.system.service.impl.SysUserServiceImpl;

/**
 * 教室借用审批流程服务单元测试（G5 覆盖率爬坡 · V6.61）。
 *
 * <p>纯 Mockito 隔离借用单服务、工作流引擎、流程实例 Mapper 与消息待办通道，
 * 覆盖提交冲突校验、院系/教务处两级审批状态机、撤销、轨迹查询与通知降级。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BrmBorrowFlowServiceImplTest {

    private static final Long BORROW_ID = 301L;
    private static final String PROC_INST_ID = "proc-1";

    @Mock
    private BrmCollaborationFacade brmClassroomBorrowService;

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

    @Mock
    private SysDeptServiceImpl sysDeptService;

    @Mock
    private ProcessInstance processInstance;

    @InjectMocks
    private BrmBorrowFlowServiceImpl service;

    @BeforeEach
    void setUp() {
        SysUser admin = new SysUser();
        admin.setUserId(1L);
        admin.setUserName("admin");
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(1L);
        loginUser.setUser(admin);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(loginUser, null, Collections.emptyList()));

        ReflectionTestUtils.setField(service, "aaApproverConfig", "aa01");
        when(processInstance.getId()).thenReturn(PROC_INST_ID);
        when(oaWorkflowService.startProcessInstance(anyString(), anyString(), any())).thenReturn(processInstance);
        when(brmClassroomBorrowService.updateBrmClassroomBorrow(any())).thenReturn(1);
        when(brmClassroomBorrowService.checkConflict(any(), any(), any(), any(), any())).thenReturn(Collections.emptyList());
        when(oaProcessInstanceMapper.insertOaProcessInstance(any())).thenReturn(1);
        when(oaProcessInstanceMapper.selectOaProcessInstanceList(any())).thenReturn(Collections.emptyList());
        when(sysTodoService.selectTodoList(any())).thenReturn(Collections.emptyList());
        when(sysUserService.selectUserByUserName("admin")).thenReturn(admin);
        when(sysUserService.selectUserByUserName("leader01")).thenReturn(user(2L, "leader01"));
        when(sysUserService.selectUserByUserName("aa01")).thenReturn(user(3L, "aa01"));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private SysUser user(Long userId, String userName) {
        SysUser user = new SysUser();
        user.setUserId(userId);
        user.setUserName(userName);
        return user;
    }

    private SysDept dept(String leader) {
        SysDept dept = new SysDept();
        dept.setDeptId(10L);
        dept.setLeader(leader);
        return dept;
    }

    private BrmClassroomBorrow borrow(String status, String procInstId) {
        BrmClassroomBorrow borrow = new BrmClassroomBorrow();
        borrow.setBorrowId(BORROW_ID);
        borrow.setClassroomId(88L);
        borrow.setApproveStatus(status);
        borrow.setProcInstId(procInstId);
        borrow.setPurpose("社团活动");
        return borrow;
    }

    private Map<String, Object> detailWithTask(String taskId, String assignee, boolean ended) {
        Map<String, Object> task = new HashMap<>();
        task.put("taskId", taskId);
        task.put("assignee", assignee);
        task.put("endTime", ended ? "2026-12-12" : null);
        Map<String, Object> detail = new HashMap<>();
        detail.put("tasks", Collections.singletonList(task));
        return detail;
    }

    private OaProcessInstance instance(String procInstId) {
        OaProcessInstance instance = new OaProcessInstance();
        instance.setProcInstId(procInstId);
        instance.setProcessStatus("0");
        return instance;
    }

    @Test
    @DisplayName("提交：申请不存在或已进入流程时拒绝")
    void submitValidation() {
        when(brmClassroomBorrowService.selectBrmClassroomBorrowByBorrowId(BORROW_ID)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.submit(BORROW_ID));

        when(brmClassroomBorrowService.selectBrmClassroomBorrowByBorrowId(BORROW_ID)).thenReturn(borrow("1", null));
        assertTrue(assertThrows(ServiceException.class, () -> service.submit(BORROW_ID))
                .getMessage().contains("不能重复提交"));
    }

    @Test
    @DisplayName("提交：时段冲突时拒绝")
    void submitConflict() {
        when(brmClassroomBorrowService.selectBrmClassroomBorrowByBorrowId(BORROW_ID)).thenReturn(borrow(null, null));
        when(brmClassroomBorrowService.checkConflict(any(), any(), any(), any(), any()))
                .thenReturn(Arrays.asList("教室已被排课占用"));

        ServiceException ex = assertThrows(ServiceException.class, () -> service.submit(BORROW_ID));
        assertTrue(ex.getMessage().contains("教室已被排课占用"));
        verify(oaWorkflowService, never()).startProcessInstance(anyString(), anyString(), any());
    }

    @Test
    @DisplayName("提交：启动流程、写流程实例并推送院系审批待办")
    void submitSuccess() {
        when(brmClassroomBorrowService.selectBrmClassroomBorrowByBorrowId(BORROW_ID)).thenReturn(borrow("0", null));
        when(sysUserService.selectUserByUserName("admin")).thenReturn(userWithDept(1L, "admin", 10L));
        when(sysDeptService.selectDeptById(10L)).thenReturn(dept("leader01"));

        BrmClassroomBorrow result = service.submit(BORROW_ID);

        assertEquals("0", result.getApproveStatus());
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> variables = ArgumentCaptor.forClass(Map.class);
        verify(oaWorkflowService).startProcessInstance(eq("brm-classroom-borrow-flow"),
                eq("classroomBorrow:" + BORROW_ID), variables.capture());
        assertEquals("leader01", variables.getValue().get("deptApprover"));
        assertEquals("aa01", variables.getValue().get("aaApprover"));

        ArgumentCaptor<OaProcessInstance> instanceCaptor = ArgumentCaptor.forClass(OaProcessInstance.class);
        verify(oaProcessInstanceMapper).insertOaProcessInstance(instanceCaptor.capture());
        assertEquals(PROC_INST_ID, instanceCaptor.getValue().getProcInstId());
        assertEquals(Long.valueOf(1L), instanceCaptor.getValue().getStarterId());
        assertNotNull(instanceCaptor.getValue().getStartTime());

        ArgumentCaptor<BrmClassroomBorrow> updateCaptor = ArgumentCaptor.forClass(BrmClassroomBorrow.class);
        verify(brmClassroomBorrowService).updateBrmClassroomBorrow(updateCaptor.capture());
        assertEquals("0", updateCaptor.getValue().getApproveStatus());
        assertEquals(PROC_INST_ID, updateCaptor.getValue().getProcInstId());
        verify(eventPublisher, times(2)).publishEvent(any(Object.class));
    }

    @Test
    @DisplayName("提交：院系审批人逐级回退 admin，教务处审批人为空也回退 admin")
    void submitApproverFallbacks() {
        ReflectionTestUtils.setField(service, "aaApproverConfig", "  ");
        when(brmClassroomBorrowService.selectBrmClassroomBorrowByBorrowId(BORROW_ID)).thenReturn(borrow(null, null));

        when(sysUserService.selectUserByUserName("admin")).thenReturn(null);
        service.submit(BORROW_ID);

        when(sysUserService.selectUserByUserName("admin")).thenReturn(userWithDept(1L, "admin", null));
        service.submit(BORROW_ID);

        when(sysUserService.selectUserByUserName("admin")).thenReturn(userWithDept(1L, "admin", 10L));
        when(sysDeptService.selectDeptById(10L)).thenReturn(null);
        service.submit(BORROW_ID);

        when(sysDeptService.selectDeptById(10L)).thenReturn(dept(null));
        service.submit(BORROW_ID);

        when(sysDeptService.selectDeptById(10L)).thenReturn(dept("  "));
        service.submit(BORROW_ID);

        when(sysDeptService.selectDeptById(10L)).thenReturn(dept("admin"));
        service.submit(BORROW_ID);

        when(sysUserService.selectUserByUserName("admin")).thenThrow(new RuntimeException("用户服务异常"));
        service.submit(BORROW_ID);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> variables = ArgumentCaptor.forClass(Map.class);
        verify(oaWorkflowService, times(7)).startProcessInstance(anyString(), anyString(), variables.capture());
        for (Map<String, Object> value : variables.getAllValues()) {
            assertEquals("admin", value.get("deptApprover"));
        }
        assertEquals("admin", variables.getAllValues().get(0).get("aaApprover"));
    }

    @Test
    @DisplayName("院系审批：借用单不存在、未提交或阶段不符时拒绝")
    void deptApproveValidation() {
        when(brmClassroomBorrowService.selectBrmClassroomBorrowByBorrowId(BORROW_ID)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.deptApprove(BORROW_ID, true, null));

        when(brmClassroomBorrowService.selectBrmClassroomBorrowByBorrowId(BORROW_ID)).thenReturn(borrow("0", null));
        assertTrue(assertThrows(ServiceException.class, () -> service.deptApprove(BORROW_ID, true, null))
                .getMessage().contains("尚未提交"));

        when(brmClassroomBorrowService.selectBrmClassroomBorrowByBorrowId(BORROW_ID)).thenReturn(borrow("1", PROC_INST_ID));
        assertTrue(assertThrows(ServiceException.class, () -> service.deptApprove(BORROW_ID, true, null))
                .getMessage().contains("审批阶段不匹配"));
    }

    @Test
    @DisplayName("院系审批：通过后进入教务处待审并推送待办")
    void deptApprovePass() {
        when(brmClassroomBorrowService.selectBrmClassroomBorrowByBorrowId(BORROW_ID)).thenReturn(borrow("0", PROC_INST_ID));
        when(oaWorkflowService.getProcessInstanceDetail(PROC_INST_ID))
                .thenReturn(detailWithTask("task-1", "leader01", false));

        service.deptApprove(BORROW_ID, true, "同意");

        verify(oaWorkflowService).completeTask(eq("task-1"), eq("leader01"),
                org.mockito.ArgumentMatchers.<Map<String, Object>>argThat(v -> Boolean.TRUE.equals(v.get("approved"))), eq("同意"));
        ArgumentCaptor<BrmClassroomBorrow> captor = ArgumentCaptor.forClass(BrmClassroomBorrow.class);
        verify(brmClassroomBorrowService).updateBrmClassroomBorrow(captor.capture());
        assertEquals("1", captor.getValue().getApproveStatus());
        assertEquals("admin", captor.getValue().getDeptApproveBy());
        assertNotNull(captor.getValue().getDeptApproveTime());
        verify(eventPublisher, times(2)).publishEvent(any(Object.class));
    }

    @Test
    @DisplayName("院系审批：驳回后置为驳回、结束流程并通知申请人")
    void deptApproveReject() {
        BrmClassroomBorrow rejected = borrow("0", PROC_INST_ID);
        rejected.setApplicantUserId(9L);
        when(brmClassroomBorrowService.selectBrmClassroomBorrowByBorrowId(BORROW_ID)).thenReturn(rejected);
        when(oaWorkflowService.getProcessInstanceDetail(PROC_INST_ID))
                .thenReturn(detailWithTask("task-1", null, false));
        when(oaProcessInstanceMapper.selectOaProcessInstanceList(any()))
                .thenReturn(Collections.singletonList(instance(PROC_INST_ID)));
        SysTodo matched = new SysTodo();
        matched.setTodoId(5L);
        matched.setReceiverId(9L);
        matched.setBusinessId(BORROW_ID);
        when(sysTodoService.selectTodoList(any())).thenReturn(Collections.singletonList(matched));

        service.deptApprove(BORROW_ID, false, null);

        ArgumentCaptor<BrmClassroomBorrow> captor = ArgumentCaptor.forClass(BrmClassroomBorrow.class);
        verify(brmClassroomBorrowService).updateBrmClassroomBorrow(captor.capture());
        assertEquals("3", captor.getValue().getApproveStatus());

        ArgumentCaptor<OaProcessInstance> insCaptor = ArgumentCaptor.forClass(OaProcessInstance.class);
        verify(oaProcessInstanceMapper).updateOaProcessInstance(insCaptor.capture());
        assertEquals("2", insCaptor.getValue().getProcessStatus());
        verify(sysTodoService).completeTodo(5L, 9L);
        verify(eventPublisher).publishEvent(any(Object.class));
    }

    @Test
    @DisplayName("院系审批：流程详情缺失或没有待办任务时拒绝")
    void deptApproveTaskMissing() {
        when(brmClassroomBorrowService.selectBrmClassroomBorrowByBorrowId(BORROW_ID)).thenReturn(borrow("0", PROC_INST_ID));
        when(oaWorkflowService.getProcessInstanceDetail(PROC_INST_ID)).thenReturn(null);
        assertTrue(assertThrows(ServiceException.class, () -> service.deptApprove(BORROW_ID, true, null))
                .getMessage().contains("流程实例不存在"));

        Map<String, Object> noTasks = new HashMap<>();
        when(oaWorkflowService.getProcessInstanceDetail(PROC_INST_ID)).thenReturn(noTasks);
        assertThrows(ServiceException.class, () -> service.deptApprove(BORROW_ID, true, null));

        when(oaWorkflowService.getProcessInstanceDetail(PROC_INST_ID))
                .thenReturn(detailWithTask("task-1", "leader01", true));
        assertTrue(assertThrows(ServiceException.class, () -> service.deptApprove(BORROW_ID, true, null))
                .getMessage().contains("没有待处理的审批任务"));
    }

    @Test
    @DisplayName("教务处终审：通过前二次冲突校验，冲突则拒绝")
    void aaApproveConflict() {
        when(brmClassroomBorrowService.selectBrmClassroomBorrowByBorrowId(BORROW_ID)).thenReturn(borrow("1", PROC_INST_ID));
        when(brmClassroomBorrowService.checkConflict(any(), any(), any(), any(), any()))
                .thenReturn(Arrays.asList("与新的排课冲突"));

        assertTrue(assertThrows(ServiceException.class, () -> service.aaApprove(BORROW_ID, true, null))
                .getMessage().contains("终审冲突"));
        verify(oaWorkflowService, never()).completeTask(anyString(), anyString(), any(), any());
    }

    @Test
    @DisplayName("教务处终审：通过后置为已通过、结束流程并通知申请人")
    void aaApprovePass() {
        BrmClassroomBorrow approved = borrow("1", PROC_INST_ID);
        approved.setApplicantUserId(9L);
        when(brmClassroomBorrowService.selectBrmClassroomBorrowByBorrowId(BORROW_ID)).thenReturn(approved);
        when(oaWorkflowService.getProcessInstanceDetail(PROC_INST_ID))
                .thenReturn(detailWithTask("task-2", "aa01", false));
        when(oaProcessInstanceMapper.selectOaProcessInstanceList(any()))
                .thenReturn(Collections.singletonList(instance(PROC_INST_ID)));

        service.aaApprove(BORROW_ID, true, "同意");

        ArgumentCaptor<BrmClassroomBorrow> captor = ArgumentCaptor.forClass(BrmClassroomBorrow.class);
        verify(brmClassroomBorrowService).updateBrmClassroomBorrow(captor.capture());
        assertEquals("2", captor.getValue().getApproveStatus());
        assertEquals("admin", captor.getValue().getAaApproveBy());

        ArgumentCaptor<OaProcessInstance> insCaptor = ArgumentCaptor.forClass(OaProcessInstance.class);
        verify(oaProcessInstanceMapper).updateOaProcessInstance(insCaptor.capture());
        assertEquals("1", insCaptor.getValue().getProcessStatus());
        verify(eventPublisher).publishEvent(any(Object.class));
    }

    @Test
    @DisplayName("教务处终审：驳回后置为驳回并结束流程")
    void aaApproveReject() {
        BrmClassroomBorrow rejected = borrow("1", PROC_INST_ID);
        rejected.setApplicant("teacher01");
        when(brmClassroomBorrowService.selectBrmClassroomBorrowByBorrowId(BORROW_ID)).thenReturn(rejected);
        when(oaWorkflowService.getProcessInstanceDetail(PROC_INST_ID))
                .thenReturn(detailWithTask("task-2", null, false));
        when(sysUserService.selectUserByUserName("teacher01")).thenReturn(user(4L, "teacher01"));

        service.aaApprove(BORROW_ID, false, "教室已满");

        ArgumentCaptor<BrmClassroomBorrow> captor = ArgumentCaptor.forClass(BrmClassroomBorrow.class);
        verify(brmClassroomBorrowService).updateBrmClassroomBorrow(captor.capture());
        assertEquals("3", captor.getValue().getApproveStatus());
        verify(eventPublisher).publishEvent(any(Object.class));
    }

    @Test
    @DisplayName("撤销：不存在或已办结拒绝")
    void cancelValidation() {
        when(brmClassroomBorrowService.selectBrmClassroomBorrowByBorrowId(BORROW_ID)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.cancel(BORROW_ID));

        when(brmClassroomBorrowService.selectBrmClassroomBorrowByBorrowId(BORROW_ID)).thenReturn(borrow("2", PROC_INST_ID));
        assertTrue(assertThrows(ServiceException.class, () -> service.cancel(BORROW_ID))
                .getMessage().contains("仅审批中的申请可撤销"));
    }

    @Test
    @DisplayName("撤销：取消流程实例、置为已撤销并办结待办")
    void cancelSuccess() {
        when(brmClassroomBorrowService.selectBrmClassroomBorrowByBorrowId(BORROW_ID)).thenReturn(borrow("1", PROC_INST_ID));
        when(oaProcessInstanceMapper.selectOaProcessInstanceList(any()))
                .thenReturn(Collections.singletonList(instance(PROC_INST_ID)));

        service.cancel(BORROW_ID);

        verify(oaWorkflowService).cancelProcessInstance(PROC_INST_ID, "申请人撤销");
        ArgumentCaptor<BrmClassroomBorrow> captor = ArgumentCaptor.forClass(BrmClassroomBorrow.class);
        verify(brmClassroomBorrowService).updateBrmClassroomBorrow(captor.capture());
        assertEquals("4", captor.getValue().getApproveStatus());

        ArgumentCaptor<OaProcessInstance> insCaptor = ArgumentCaptor.forClass(OaProcessInstance.class);
        verify(oaProcessInstanceMapper).updateOaProcessInstance(insCaptor.capture());
        assertEquals("3", insCaptor.getValue().getProcessStatus());
    }

    @Test
    @DisplayName("撤销：未启动流程时跳过引擎调用，取消失败也被吞掉")
    void cancelWithoutProcessAndEngineFailure() {
        when(brmClassroomBorrowService.selectBrmClassroomBorrowByBorrowId(BORROW_ID)).thenReturn(borrow("0", null));
        service.cancel(BORROW_ID);
        verify(oaWorkflowService, never()).cancelProcessInstance(anyString(), anyString());

        when(brmClassroomBorrowService.selectBrmClassroomBorrowByBorrowId(BORROW_ID)).thenReturn(borrow("0", PROC_INST_ID));
        doThrow(new RuntimeException("引擎异常")).when(oaWorkflowService)
                .cancelProcessInstance(PROC_INST_ID, "申请人撤销");
        service.cancel(BORROW_ID);

        ArgumentCaptor<BrmClassroomBorrow> captor = ArgumentCaptor.forClass(BrmClassroomBorrow.class);
        verify(brmClassroomBorrowService, times(2)).updateBrmClassroomBorrow(captor.capture());
        assertEquals("4", captor.getAllValues().get(1).getApproveStatus());
    }

    @Test
    @DisplayName("轨迹：借用单或流程实例缺失返回空，否则直通工作流详情")
    void trace() {
        when(brmClassroomBorrowService.selectBrmClassroomBorrowByBorrowId(BORROW_ID)).thenReturn(null);
        assertNull(service.trace(BORROW_ID));

        when(brmClassroomBorrowService.selectBrmClassroomBorrowByBorrowId(BORROW_ID)).thenReturn(borrow("0", null));
        assertNull(service.trace(BORROW_ID));

        when(brmClassroomBorrowService.selectBrmClassroomBorrowByBorrowId(BORROW_ID)).thenReturn(borrow("0", PROC_INST_ID));
        Map<String, Object> detail = new HashMap<>();
        detail.put("tasks", Collections.emptyList());
        when(oaWorkflowService.getProcessInstanceDetail(PROC_INST_ID)).thenReturn(detail);
        assertEquals(detail, service.trace(BORROW_ID));
    }

    @Test
    @DisplayName("待办办结：按业务ID或标题编号匹配，通知异常不影响主流程")
    void completeTodosBranches() {
        when(brmClassroomBorrowService.selectBrmClassroomBorrowByBorrowId(BORROW_ID)).thenReturn(borrow("0", PROC_INST_ID));
        when(oaWorkflowService.getProcessInstanceDetail(PROC_INST_ID))
                .thenReturn(detailWithTask("task-1", null, false));

        SysTodo byTitle = new SysTodo();
        byTitle.setTodoId(7L);
        byTitle.setReceiverId(2L);
        byTitle.setTitle("教室借用待审批（编号" + BORROW_ID + "）");
        SysTodo unrelated = new SysTodo();
        unrelated.setTodoId(8L);
        unrelated.setReceiverId(2L);
        unrelated.setTitle("其他事项");
        when(sysTodoService.selectTodoList(any())).thenReturn(Arrays.asList(byTitle, unrelated));

        service.deptApprove(BORROW_ID, false, null);

        verify(sysTodoService).completeTodo(7L, 2L);
        verify(sysTodoService, never()).completeTodo(8L, 2L);
    }

    @Test
    @DisplayName("通知：申请人与创建人均为空或待办查询异常时不阻断审批")
    void notificationFallbacks() {
        BrmClassroomBorrow rejected = borrow("1", PROC_INST_ID);
        rejected.setApplicant(null);
        rejected.setCreateBy(null);
        when(brmClassroomBorrowService.selectBrmClassroomBorrowByBorrowId(BORROW_ID)).thenReturn(rejected);
        when(oaWorkflowService.getProcessInstanceDetail(PROC_INST_ID))
                .thenReturn(detailWithTask("task-2", "aa01", false));
        when(sysTodoService.selectTodoList(any())).thenThrow(new RuntimeException("待办服务异常"));

        service.aaApprove(BORROW_ID, false, null);

        ArgumentCaptor<BrmClassroomBorrow> captor = ArgumentCaptor.forClass(BrmClassroomBorrow.class);
        verify(brmClassroomBorrowService).updateBrmClassroomBorrow(captor.capture());
        assertEquals("3", captor.getValue().getApproveStatus());
        verify(eventPublisher, never()).publishEvent(any(Object.class));
    }

    @Test
    @DisplayName("流程状态回写：流程实例列表为空时跳过更新")
    void updateProcessStatusEmpty() {
        BrmClassroomBorrow rejected = borrow("0", PROC_INST_ID);
        rejected.setApplicantUserId(9L);
        when(brmClassroomBorrowService.selectBrmClassroomBorrowByBorrowId(BORROW_ID)).thenReturn(rejected);
        when(oaWorkflowService.getProcessInstanceDetail(PROC_INST_ID))
                .thenReturn(detailWithTask("task-1", "leader01", false));
        when(oaProcessInstanceMapper.selectOaProcessInstanceList(any())).thenReturn(Collections.emptyList());

        service.deptApprove(BORROW_ID, false, null);

        verify(oaProcessInstanceMapper, never()).updateOaProcessInstance(any());
    }

    @Test
    @DisplayName("提交通知：待办推送异常被吞掉，主流程仍返回借用单")
    void submitNotifyFailureSwallowed() {
        when(brmClassroomBorrowService.selectBrmClassroomBorrowByBorrowId(BORROW_ID)).thenReturn(borrow(null, null));
        when(sysUserService.selectUserByUserName("admin")).thenReturn(userWithDept(1L, "admin", 10L));
        when(sysDeptService.selectDeptById(10L)).thenReturn(dept("leader01"));
        doThrow(new RuntimeException("事件总线异常")).when(eventPublisher).publishEvent(any(Object.class));

        assertEquals("0", service.submit(BORROW_ID).getApproveStatus());
    }

    @Test
    @DisplayName("提交：借用单状态为待院系审核时允许重复提交前校验通过")
    void submitStatusDept() {
        when(brmClassroomBorrowService.selectBrmClassroomBorrowByBorrowId(BORROW_ID)).thenReturn(borrow("0", null));
        when(sysUserService.selectUserByUserName("admin")).thenReturn(userWithDept(1L, "admin", 10L));
        when(sysDeptService.selectDeptById(10L)).thenReturn(dept("leader01"));

        assertEquals("0", service.submit(BORROW_ID).getApproveStatus());
    }

    private SysUser userWithDept(Long userId, String userName, Long deptId) {
        SysUser user = user(userId, userName);
        user.setDeptId(deptId);
        return user;
    }
}
