package com.yu.oa.workflow.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.flowable.engine.HistoryService;
import org.flowable.engine.TaskService;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.engine.history.HistoricProcessInstanceQuery;
import org.flowable.task.api.Task;
import org.flowable.task.api.TaskQuery;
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
import org.springframework.context.ApplicationEventPublisher;

import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.exception.ServiceException;
import com.yu.oa.workflow.domain.OaCountersignBatch;
import com.yu.oa.workflow.domain.OaCountersignItem;
import com.yu.oa.workflow.mapper.OaCountersignMapper;
import com.yu.system.domain.SysMessage;
import com.yu.system.domain.SysTodo;
import com.yu.system.notify.MessagePushedEvent;
import com.yu.system.notify.TodoPushedEvent;
import com.yu.system.service.impl.SysMessageServiceImpl;
import com.yu.system.service.impl.SysTodoServiceImpl;
import com.yu.system.service.impl.SysUserServiceImpl;

/**
 * 通用工作流协同服务测试（G5 覆盖率爬坡 · V6.31 · yu-oa）。
 *
 * <p>锁定真实协同规则：加签类型/会签规则/委托对象的入参守卫；任务归属与委托互斥校验；
 * 办理人去空去重剔本人且必须存在；会签 ALL/ANY 的齐备判定（{@code isSatisfied}）；
 * 收回委托的 owner/assignee 双身份校验；submitOpinion 的归属/重复表态/批次状态守卫与计数刷新；
 * completeTask 门禁 {@code assertGatePassed} 仅拦截前加签/会签的未表态意见；任务办结时未表态意见作废、
 * 委托办结知会原办理人；通知经事件发布器解耦、通道异常不外溢。所有 Flowable 引擎、Mapper、
 * 系统服务与事件发布器全部 Mock，不触 Spring 容器、不连库不连 Redis。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OaCountersignServiceImplTest
{
    private static final String TASK_ID = "task-1001";
    private static final String PROC_INST_ID = "proc-2002";
    private static final String NODE_NAME = "部门审批";
    private static final String OPERATOR = "zhang3";
    private static final String USER_A = "li4";
    private static final String USER_B = "wang5";

    @Mock
    private OaCountersignMapper oaCountersignMapper;

    @Mock
    private TaskService taskService;

    @Mock
    private HistoryService historyService;

    @Mock
    private SysUserServiceImpl sysUserService;

    @Mock
    private SysMessageServiceImpl sysMessageService;

    @Mock
    private SysTodoServiceImpl sysTodoService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private TaskQuery taskQuery;

    @Mock
    private HistoricProcessInstanceQuery historicQuery;

    @Mock
    private HistoricProcessInstance historicProcessInstance;

    @InjectMocks
    private OaCountersignServiceImpl service;

    /** 模拟自增主键，insertBatch 后回填 batchId，供后续明细关联断言 */
    private long batchSeq = 500L;

    /** 模拟自增明细主键 */
    private long itemSeq = 9000L;

    @BeforeEach
    void setUp()
    {
        // 任务查询链：taskService.createTaskQuery().taskId(id).singleResult()
        when(taskService.createTaskQuery()).thenReturn(taskQuery);
        when(taskQuery.taskId(anyString())).thenReturn(taskQuery);
        // 历史流程名查询链
        when(historyService.createHistoricProcessInstanceQuery()).thenReturn(historicQuery);
        when(historicQuery.processInstanceId(anyString())).thenReturn(historicQuery);
        when(historicQuery.singleResult()).thenReturn(historicProcessInstance);
        when(historicProcessInstance.getProcessDefinitionName()).thenReturn("请假流程");

        // 办理人默认存在，昵称回退为登录名
        when(sysUserService.selectUserByUserName(anyString())).thenAnswer(inv -> buildUser(inv.getArgument(0)));

        // 模拟入库主键回填
        org.mockito.Mockito.doAnswer(inv ->
        {
            OaCountersignBatch b = inv.getArgument(0);
            b.setBatchId(++batchSeq);
            return 1;
        }).when(oaCountersignMapper).insertBatch(any());
        org.mockito.Mockito.doAnswer(inv ->
        {
            OaCountersignItem it = inv.getArgument(0);
            it.setItemId(++itemSeq);
            return 1;
        }).when(oaCountersignMapper).insertItem(any());
    }

    private SysUser buildUser(String userName)
    {
        SysUser user = new SysUser();
        user.setUserName(userName);
        user.setNickName(userName + "-昵称");
        user.setUserId(7000L + userName.hashCode() % 1000);
        return user;
    }

    /** 构造一个由 OPERATOR 持有的 Flowable 任务 */
    private Task ownedTask()
    {
        Task task = org.mockito.Mockito.mock(Task.class);
        when(task.getId()).thenReturn(TASK_ID);
        when(task.getAssignee()).thenReturn(OPERATOR);
        when(task.getOwner()).thenReturn(OPERATOR);
        when(task.getProcessInstanceId()).thenReturn(PROC_INST_ID);
        when(task.getTaskDefinitionKey()).thenReturn("node-dept");
        when(task.getName()).thenReturn(NODE_NAME);
        when(taskQuery.singleResult()).thenReturn(task);
        return task;
    }

    // ---------------------------------------------------------------- addSign

    @Nested
    @DisplayName("addSign 加签")
    class AddSign
    {
        @Test
        @DisplayName("非法加签类型直接拒绝，不查任务不写库")
        void rejectIllegalMode()
        {
            ServiceException ex = assertThrows(ServiceException.class,
                    () -> service.addSign(TASK_ID, OPERATOR, "9", Arrays.asList(USER_A), "r"));
            assertEquals("加签类型不合法", ex.getMessage());
            verify(oaCountersignMapper, never()).insertBatch(any());
        }

        @Test
        @DisplayName("任务不存在时抛业务异常")
        void rejectWhenTaskMissing()
        {
            when(taskQuery.singleResult()).thenReturn(null);
            ServiceException ex = assertThrows(ServiceException.class,
                    () -> service.addSign(TASK_ID, OPERATOR, "0", Arrays.asList(USER_A), "r"));
            assertEquals("任务不存在或已办结", ex.getMessage());
        }

        @Test
        @DisplayName("任务不在当前用户待办中时拒绝")
        void rejectWhenNotAssignee()
        {
            Task task = org.mockito.Mockito.mock(Task.class);
            when(task.getAssignee()).thenReturn("someone-else");
            when(taskQuery.singleResult()).thenReturn(task);
            ServiceException ex = assertThrows(ServiceException.class,
                    () -> service.addSign(TASK_ID, OPERATOR, "0", Arrays.asList(USER_A), "r"));
            assertEquals("当前任务不在您的待办中，无法发起协同", ex.getMessage());
        }

        @Test
        @DisplayName("办理人为空集合时拒绝")
        void rejectEmptyHandlers()
        {
            ownedTask();
            assertThrows(ServiceException.class,
                    () -> service.addSign(TASK_ID, OPERATOR, "0", Collections.emptyList(), "r"));
        }

        @Test
        @DisplayName("办理人仅为本人（去重剔本人后为空）时拒绝")
        void rejectOnlySelf()
        {
            ownedTask();
            ServiceException ex = assertThrows(ServiceException.class,
                    () -> service.addSign(TASK_ID, OPERATOR, "0",
                            Arrays.asList(OPERATOR, "  " + OPERATOR + "  "), "r"));
            assertEquals("协同办理人不能仅为本人", ex.getMessage());
        }

        @Test
        @DisplayName("办理人不存在时拒绝")
        void rejectUnknownUser()
        {
            ownedTask();
            when(sysUserService.selectUserByUserName("ghost")).thenReturn(null);
            ServiceException ex = assertThrows(ServiceException.class,
                    () -> service.addSign(TASK_ID, OPERATOR, "0", Arrays.asList("ghost"), "r"));
            assertEquals("协同办理人不存在：ghost", ex.getMessage());
        }

        @Test
        @DisplayName("前加签 happy path：建批次+明细+留痕+按人通知待办，去重剔本人")
        void preSignHappyPath()
        {
            ownedTask();
            Long batchId = service.addSign(TASK_ID, OPERATOR, "0",
                    new ArrayList<>(Arrays.asList(USER_A, USER_A, OPERATOR, USER_B)), "请尽快");

            // 去重剔本人后只剩 A、B 两人
            ArgumentCaptor<OaCountersignBatch> batchCap = ArgumentCaptor.forClass(OaCountersignBatch.class);
            verify(oaCountersignMapper).insertBatch(batchCap.capture());
            OaCountersignBatch saved = batchCap.getValue();
            assertEquals("0", saved.getMode());
            assertEquals("ALL", saved.getRule());
            assertEquals(2, saved.getTotalCount());
            assertEquals(OPERATOR, saved.getInitiator());
            assertEquals(PROC_INST_ID, saved.getProcessInstanceId());
            assertEquals(NODE_NAME, saved.getNodeName());
            assertEquals(batchId, saved.getBatchId());

            verify(oaCountersignMapper, times(2)).insertItem(any());
            verify(taskService).addComment(eq(TASK_ID), eq(PROC_INST_ID), anyString());
            // 每人一条待办事件 + 一条消息事件
            verify(eventPublisher, times(2)).publishEvent(any(TodoPushedEvent.class));
            verify(eventPublisher, times(2)).publishEvent(any(MessagePushedEvent.class));
        }

        @Test
        @DisplayName("后加签 happy path 模式标记为 1，无说明也能留痕")
        void postSignHappyPath()
        {
            ownedTask();
            Long batchId = service.addSign(TASK_ID, OPERATOR, "1", Arrays.asList(USER_A), null);
            assertTrue(batchId > 0);
            ArgumentCaptor<OaCountersignBatch> cap = ArgumentCaptor.forClass(OaCountersignBatch.class);
            verify(oaCountersignMapper).insertBatch(cap.capture());
            assertEquals("1", cap.getValue().getMode());
            verify(eventPublisher).publishEvent(any(TodoPushedEvent.class));
        }
    }

    // ------------------------------------------------------------ counterSign

    @Nested
    @DisplayName("counterSign 会签")
    class CounterSign
    {
        @Test
        @DisplayName("非法会签规则拒绝（空规则回落 ALL 不报错）")
        void rejectIllegalRule()
        {
            ownedTask();
            ServiceException ex = assertThrows(ServiceException.class,
                    () -> service.counterSign(TASK_ID, OPERATOR, Arrays.asList(USER_A, USER_B), "MAJ", "r"));
            assertEquals("会签规则不合法", ex.getMessage());
        }

        @Test
        @DisplayName("非本人有效办理人不足 2 人时拒绝")
        void rejectLessThanTwo()
        {
            ownedTask();
            ServiceException ex = assertThrows(ServiceException.class,
                    () -> service.counterSign(TASK_ID, OPERATOR, Arrays.asList(USER_A, OPERATOR), "ALL", "r"));
            assertEquals("会签人数不足，至少需要 2 名非本人办理人", ex.getMessage());
        }

        @Test
        @DisplayName("ALL 会签 happy path：规则大写归一、按人数建明细并通知")
        void allRuleHappyPath()
        {
            ownedTask();
            Long batchId = service.counterSign(TASK_ID, OPERATOR, Arrays.asList(USER_A, USER_B), "all", "r");
            ArgumentCaptor<OaCountersignBatch> cap = ArgumentCaptor.forClass(OaCountersignBatch.class);
            verify(oaCountersignMapper).insertBatch(cap.capture());
            assertEquals("2", cap.getValue().getMode());
            assertEquals("ALL", cap.getValue().getRule());
            assertEquals(2, cap.getValue().getTotalCount());
            verify(oaCountersignMapper, times(2)).insertItem(any());
            verify(eventPublisher, times(2)).publishEvent(any(TodoPushedEvent.class));
            assertTrue(batchId > 0);
        }

        @Test
        @DisplayName("ANY 会签（一人即决）规则正确落库")
        void anyRuleHappyPath()
        {
            ownedTask();
            service.counterSign(TASK_ID, OPERATOR, Arrays.asList(USER_A, USER_B), "ANY", null);
            ArgumentCaptor<OaCountersignBatch> cap = ArgumentCaptor.forClass(OaCountersignBatch.class);
            verify(oaCountersignMapper).insertBatch(cap.capture());
            assertEquals("ANY", cap.getValue().getRule());
        }
    }

    // ---------------------------------------------------------------- delegate

    @Nested
    @DisplayName("delegate 委托")
    class Delegate
    {
        @Test
        @DisplayName("未指定代办人时拒绝")
        void rejectBlankHandler()
        {
            ServiceException ex = assertThrows(ServiceException.class,
                    () -> service.delegate(TASK_ID, OPERATOR, "  ", "r"));
            assertEquals("请指定代办人", ex.getMessage());
        }

        @Test
        @DisplayName("委托对象是本人时拒绝")
        void rejectSelf()
        {
            ServiceException ex = assertThrows(ServiceException.class,
                    () -> service.delegate(TASK_ID, OPERATOR, "  " + OPERATOR + " ", "r"));
            assertEquals("委托对象不能是本人", ex.getMessage());
        }

        @Test
        @DisplayName("任务已处于委托中时互斥拒绝")
        void rejectWhenHoldDelegate()
        {
            ownedTask();
            OaCountersignBatch hold = new OaCountersignBatch();
            hold.setMode("3");
            when(oaCountersignMapper.selectActiveBatchByTaskId(TASK_ID))
                    .thenReturn(Arrays.asList(hold));
            ServiceException ex = assertThrows(ServiceException.class,
                    () -> service.delegate(TASK_ID, OPERATOR, USER_A, "r"));
            assertEquals("该任务已处于委托代办中", ex.getMessage());
        }

        @Test
        @DisplayName("委托对象不存在时拒绝")
        void rejectUnknownTarget()
        {
            ownedTask();
            when(oaCountersignMapper.selectActiveBatchByTaskId(TASK_ID)).thenReturn(Collections.emptyList());
            when(sysUserService.selectUserByUserName(USER_A)).thenReturn(null);
            ServiceException ex = assertThrows(ServiceException.class,
                    () -> service.delegate(TASK_ID, OPERATOR, USER_A, "r"));
            assertEquals("委托对象不存在：" + USER_A, ex.getMessage());
        }

        @Test
        @DisplayName("委托 happy path：保留 owner、移交 assignee、建单批次并通知代办人")
        void delegateHappyPath()
        {
            ownedTask();
            when(oaCountersignMapper.selectActiveBatchByTaskId(TASK_ID)).thenReturn(Collections.emptyList());
            Long batchId = service.delegate(TASK_ID, OPERATOR, "  " + USER_A + "  ", "出差");

            verify(taskService).setOwner(TASK_ID, OPERATOR);
            verify(taskService).setAssignee(TASK_ID, USER_A);
            ArgumentCaptor<OaCountersignBatch> cap = ArgumentCaptor.forClass(OaCountersignBatch.class);
            verify(oaCountersignMapper).insertBatch(cap.capture());
            assertEquals("3", cap.getValue().getMode());
            assertEquals(1, cap.getValue().getTotalCount());
            verify(oaCountersignMapper).insertItem(any());
            verify(eventPublisher).publishEvent(any(TodoPushedEvent.class));
            assertTrue(batchId > 0);
        }
    }

    // ---------------------------------------------------------- reclaimDelegate

    @Nested
    @DisplayName("reclaimDelegate 收回委托")
    class Reclaim
    {
        @Test
        @DisplayName("任务不存在时拒绝")
        void rejectMissingTask()
        {
            when(taskQuery.singleResult()).thenReturn(null);
            ServiceException ex = assertThrows(ServiceException.class,
                    () -> service.reclaimDelegate(TASK_ID, OPERATOR, "r"));
            assertEquals("任务不存在或已办结", ex.getMessage());
        }

        @Test
        @DisplayName("非 owner 且非 assignee 无权收回")
        void rejectOutsider()
        {
            Task task = org.mockito.Mockito.mock(Task.class);
            when(task.getOwner()).thenReturn("owner-x");
            when(task.getAssignee()).thenReturn("assignee-y");
            when(taskQuery.singleResult()).thenReturn(task);
            ServiceException ex = assertThrows(ServiceException.class,
                    () -> service.reclaimDelegate(TASK_ID, OPERATOR, "r"));
            assertEquals("仅原办理人可收回委托", ex.getMessage());
        }

        @Test
        @DisplayName("无进行中委托批次时拒绝")
        void rejectNoDelegate()
        {
            Task task = ownedTask();
            when(oaCountersignMapper.selectActiveBatchByTaskId(TASK_ID))
                    .thenReturn(Arrays.asList(batch(1L, "0"))); // 前加签，非委托
            ServiceException ex = assertThrows(ServiceException.class,
                    () -> service.reclaimDelegate(TASK_ID, OPERATOR, "r"));
            assertEquals("该任务当前不存在委托", ex.getMessage());
        }

        @Test
        @DisplayName("收回 happy path：关批次、作废明细、归还 assignee/清空 owner、办结待办")
        void reclaimHappyPath()
        {
            Task task = ownedTask();
            OaCountersignBatch delegateBatch = batch(88L, "3");
            OaCountersignItem pending = item(901L, 88L, USER_A, "0");
            when(oaCountersignMapper.selectActiveBatchByTaskId(TASK_ID))
                    .thenReturn(Arrays.asList(delegateBatch));
            when(oaCountersignMapper.selectItemsByBatchId(88L)).thenReturn(Arrays.asList(pending));
            when(sysTodoService.selectTodoList(any())).thenReturn(Collections.emptyList());

            service.reclaimDelegate(TASK_ID, OPERATOR, "收回");

            verify(oaCountersignMapper).updateBatch(any());
            verify(oaCountersignMapper).updateItem(any());
            verify(taskService).setAssignee(TASK_ID, OPERATOR);
            verify(taskService).setOwner(TASK_ID, null);
            verify(taskService).addComment(eq(TASK_ID), eq(PROC_INST_ID), anyString());
        }
    }

    // ------------------------------------------------------------- submitOpinion

    @Nested
    @DisplayName("submitOpinion 提交意见")
    class SubmitOpinion
    {
        @Test
        @DisplayName("意见明细不存在时拒绝")
        void rejectMissingItem()
        {
            when(oaCountersignMapper.selectItemById(1L)).thenReturn(null);
            ServiceException ex = assertThrows(ServiceException.class,
                    () -> service.submitOpinion(1L, OPERATOR, true, "ok"));
            assertEquals("协同意见不存在", ex.getMessage());
        }

        @Test
        @DisplayName("意见不属于当前用户时拒绝")
        void rejectOtherHandler()
        {
            when(oaCountersignMapper.selectItemById(1L)).thenReturn(item(1L, 10L, USER_A, "0"));
            ServiceException ex = assertThrows(ServiceException.class,
                    () -> service.submitOpinion(1L, OPERATOR, true, "ok"));
            assertEquals("该意见不属于当前用户", ex.getMessage());
        }

        @Test
        @DisplayName("已表态的意见不可重复提交")
        void rejectDuplicate()
        {
            when(oaCountersignMapper.selectItemById(1L)).thenReturn(item(1L, 10L, OPERATOR, "1"));
            ServiceException ex = assertThrows(ServiceException.class,
                    () -> service.submitOpinion(1L, OPERATOR, true, "ok"));
            assertEquals("意见已提交，不可重复表态", ex.getMessage());
        }

        @Test
        @DisplayName("所属批次已结束/取消时拒绝")
        void rejectBatchClosed()
        {
            when(oaCountersignMapper.selectItemById(1L)).thenReturn(item(1L, 10L, OPERATOR, "0"));
            OaCountersignBatch closed = batch(10L, "2");
            closed.setStatus("1");
            when(oaCountersignMapper.selectBatchById(10L)).thenReturn(closed);
            ServiceException ex = assertThrows(ServiceException.class,
                    () -> service.submitOpinion(1L, OPERATOR, true, "ok"));
            assertEquals("所属协同已取消或已结束", ex.getMessage());
        }

        @Test
        @DisplayName("ALL 规则最后一人表态后批次齐备：更新意见、刷新计数、关批次并通知发起人")
        void allRuleSatisfied()
        {
            Long itemId = 1L, batchId = 10L;
            when(oaCountersignMapper.selectItemById(itemId)).thenReturn(item(itemId, batchId, OPERATOR, "0"));
            OaCountersignBatch active = batch(batchId, "2");
            active.setRule("ALL");
            active.setTotalCount(2);
            when(oaCountersignMapper.selectBatchById(batchId)).thenReturn(active);
            // 批次内两条明细：一条已同意、当前待表态一条
            OaCountersignItem done = item(2L, batchId, USER_A, "1");
            done.setVote("1");
            when(oaCountersignMapper.selectItemsByBatchId(batchId))
                    .thenReturn(Arrays.asList(done, item(itemId, batchId, OPERATOR, "0")));
            when(sysTodoService.selectTodoList(any())).thenReturn(Collections.emptyList());
            // 刷新后再次查询批次，返回齐备态
            OaCountersignBatch latest = batch(batchId, "2");
            latest.setRule("ALL");
            latest.setTotalCount(2);
            latest.setDoneCount(2);
            latest.setAgreeCount(2);
            when(oaCountersignMapper.selectBatchById(batchId)).thenReturn(active, latest);

            service.submitOpinion(itemId, OPERATOR, true, "同意");

            // 意见更新为同意、已处理
            ArgumentCaptor<OaCountersignItem> itemCap = ArgumentCaptor.forClass(OaCountersignItem.class);
            verify(oaCountersignMapper).updateItem(itemCap.capture());
            assertEquals("1", itemCap.getValue().getVote());
            assertEquals("1", itemCap.getValue().getStatus());
            // 计数刷新 + 批次释放各一次 updateBatch
            verify(oaCountersignMapper, times(2)).updateBatch(any());
            // 意见齐备通知发起人（无待办）
            verify(eventPublisher).publishEvent(any(MessagePushedEvent.class));
            verify(eventPublisher, never()).publishEvent(any(TodoPushedEvent.class));
        }

        @Test
        @DisplayName("ANY 规则出现首个同意即定论，齐备并通知")
        void anyRuleSatisfiedOnFirstAgree()
        {
            Long itemId = 1L, batchId = 20L;
            when(oaCountersignMapper.selectItemById(itemId)).thenReturn(item(itemId, batchId, OPERATOR, "0"));
            OaCountersignBatch active = batch(batchId, "2");
            active.setRule("ANY");
            active.setTotalCount(3);
            OaCountersignItem current = item(itemId, batchId, OPERATOR, "0");
            when(oaCountersignMapper.selectItemsByBatchId(batchId)).thenReturn(Arrays.asList(current));
            when(sysTodoService.selectTodoList(any())).thenReturn(Collections.emptyList());
            OaCountersignBatch latest = batch(batchId, "2");
            latest.setRule("ANY");
            latest.setTotalCount(3);
            latest.setDoneCount(1);
            latest.setAgreeCount(1);
            when(oaCountersignMapper.selectBatchById(batchId)).thenReturn(active, latest);

            service.submitOpinion(itemId, OPERATOR, true, null);

            verify(eventPublisher).publishEvent(any(MessagePushedEvent.class));
        }

        @Test
        @DisplayName("ALL 规则尚未齐人时只刷新计数、不释放批次、不发齐备通知")
        void allRuleNotYetSatisfied()
        {
            Long itemId = 1L, batchId = 30L;
            when(oaCountersignMapper.selectItemById(itemId)).thenReturn(item(itemId, batchId, OPERATOR, "0"));
            OaCountersignBatch active = batch(batchId, "2");
            active.setRule("ALL");
            active.setTotalCount(3);
            when(oaCountersignMapper.selectItemsByBatchId(batchId))
                    .thenReturn(Arrays.asList(item(itemId, batchId, OPERATOR, "0")));
            when(sysTodoService.selectTodoList(any())).thenReturn(Collections.emptyList());
            OaCountersignBatch latest = batch(batchId, "2");
            latest.setRule("ALL");
            latest.setTotalCount(3);
            latest.setDoneCount(1);
            latest.setAgreeCount(1);
            when(oaCountersignMapper.selectBatchById(batchId)).thenReturn(active, latest);

            service.submitOpinion(itemId, OPERATOR, false, "不同意");

            // 仅计数刷新一次 updateBatch，无释放
            verify(oaCountersignMapper, times(1)).updateBatch(any());
            verify(eventPublisher, never()).publishEvent(any(MessagePushedEvent.class));
        }
    }

    // ----------------------------------------------------------- 简单查询与门禁

    @Test
    @DisplayName("listMyPending 透传 Mapper")
    void listMyPending()
    {
        List<OaCountersignItem> expected = Arrays.asList(item(1L, 2L, USER_A, "0"));
        when(oaCountersignMapper.selectPendingItemsByHandler(USER_A)).thenReturn(expected);
        assertSame(expected, service.listMyPending(USER_A));
    }

    @Test
    @DisplayName("listByProcessInstance 透传 Mapper")
    void listByProcessInstance()
    {
        when(oaCountersignMapper.selectItemsByProcessInstanceId(PROC_INST_ID))
                .thenReturn(Collections.emptyList());
        assertTrue(service.listByProcessInstance(PROC_INST_ID).isEmpty());
    }

    @Test
    @DisplayName("listHandlerOptions 透传 Mapper")
    void listHandlerOptions()
    {
        when(oaCountersignMapper.selectHandlerOptions()).thenReturn(Collections.emptyList());
        assertTrue(service.listHandlerOptions().isEmpty());
    }

    @Nested
    @DisplayName("assertGatePassed 提交门禁")
    class Gate
    {
        @Test
        @DisplayName("无进行中批次直接放行")
        void passWhenNoBatch()
        {
            when(oaCountersignMapper.selectActiveBatchByTaskId(TASK_ID)).thenReturn(Collections.emptyList());
            service.assertGatePassed(TASK_ID);
            verify(oaCountersignMapper, never()).countPendingByTaskAndMode(anyString(), anyString());
        }

        @Test
        @DisplayName("后加签/委托不阻塞提交（仅前加签/会签阻塞）")
        void passNonBlockingMode()
        {
            when(oaCountersignMapper.selectActiveBatchByTaskId(TASK_ID))
                    .thenReturn(Arrays.asList(batch(1L, "1"), batch(1L, "3")));
            service.assertGatePassed(TASK_ID);
            verify(oaCountersignMapper, never()).countPendingByTaskAndMode(anyString(), anyString());
        }

        @Test
        @DisplayName("前加签存在未表态意见时拦截")
        void blockOnPendingPreSign()
        {
            when(oaCountersignMapper.selectActiveBatchByTaskId(TASK_ID))
                    .thenReturn(Arrays.asList(batch(1L, "0")));
            when(oaCountersignMapper.countPendingByTaskAndMode(TASK_ID, "0")).thenReturn(2);
            ServiceException ex = assertThrows(ServiceException.class,
                    () -> service.assertGatePassed(TASK_ID));
            assertTrue(ex.getMessage().contains("前加签"));
        }

        @Test
        @DisplayName("会签未表态数为 0 时放行")
        void passWhenNoPending()
        {
            when(oaCountersignMapper.selectActiveBatchByTaskId(TASK_ID))
                    .thenReturn(Arrays.asList(batch(1L, "2")));
            when(oaCountersignMapper.countPendingByTaskAndMode(TASK_ID, "2")).thenReturn(0);
            service.assertGatePassed(TASK_ID);
        }
    }

    // ------------------------------------------------------- afterTaskCompleted

    @Nested
    @DisplayName("afterTaskCompleted 办结收尾")
    class AfterCompleted
    {
        @Test
        @DisplayName("委托批次办结：关批次并知会原办理人，无待表态明细不产生作废")
        void delegateCompletedNotifyOwner()
        {
            OaCountersignBatch delegateBatch = batch(77L, "3");
            delegateBatch.setInitiator(OPERATOR);
            when(oaCountersignMapper.selectActiveBatchByTaskId(TASK_ID))
                    .thenReturn(Arrays.asList(delegateBatch));
            when(oaCountersignMapper.selectItemsByBatchId(77L)).thenReturn(Collections.emptyList());

            service.afterTaskCompleted(TASK_ID, USER_A);

            verify(oaCountersignMapper).updateBatch(any()); // closeBatch
            verify(eventPublisher).publishEvent(any(MessagePushedEvent.class)); // 知会原办理人
        }

        @Test
        @DisplayName("会签批次办结：未表态明细作废（status=2）并办结其待办，已处理明细不动")
        void cancelPendingItemsOnComplete()
        {
            OaCountersignBatch counterBatch = batch(78L, "2");
            OaCountersignItem pending = item(901L, 78L, USER_A, "0");
            OaCountersignItem done = item(902L, 78L, USER_B, "1");
            when(oaCountersignMapper.selectActiveBatchByTaskId(TASK_ID))
                    .thenReturn(Arrays.asList(counterBatch));
            when(oaCountersignMapper.selectItemsByBatchId(78L)).thenReturn(Arrays.asList(pending, done));
            when(sysTodoService.selectTodoList(any())).thenReturn(Collections.emptyList());

            service.afterTaskCompleted(TASK_ID, OPERATOR);

            ArgumentCaptor<OaCountersignItem> cap = ArgumentCaptor.forClass(OaCountersignItem.class);
            verify(oaCountersignMapper, times(1)).updateItem(cap.capture());
            assertEquals("2", cap.getValue().getStatus());
            assertEquals(901L, cap.getValue().getItemId());
        }
    }

    @Test
    @DisplayName("cancelByProcessInstance 透传 Mapper 取消进行中批次")
    void cancelByProcessInstance()
    {
        service.cancelByProcessInstance(PROC_INST_ID);
        verify(oaCountersignMapper).cancelBatchByProcessInstanceId(PROC_INST_ID);
    }

    // ------------------------------------------------------------- 通知容错

    @Test
    @DisplayName("通知通道抛异常不外溢：addSign 主流程仍成功返回批次号")
    void notifyFailureDoesNotBreakMainFlow()
    {
        ownedTask();
        org.mockito.Mockito.doThrow(new RuntimeException("事件总线故障"))
                .when(eventPublisher).publishEvent(any());
        Long batchId = service.addSign(TASK_ID, OPERATOR, "0", Arrays.asList(USER_A), "r");
        assertTrue(batchId > 0);
        verify(oaCountersignMapper).insertBatch(any());
    }

    @Test
    @DisplayName("流程意见留痕失败被吞掉不外溢，加签主流程仍成功")
    void commentFailureDoesNotBreakMainFlow()
    {
        ownedTask();
        org.mockito.Mockito.doThrow(new RuntimeException("Flowable 不可用"))
                .when(taskService).addComment(anyString(), anyString(), anyString());
        Long batchId = service.addSign(TASK_ID, OPERATOR, "0", Arrays.asList(USER_A), "r");
        assertTrue(batchId > 0);
    }

    // ------------------------------------------------------------------ 夹具

    private OaCountersignBatch batch(Long id, String mode)
    {
        OaCountersignBatch b = new OaCountersignBatch();
        b.setBatchId(id);
        b.setTaskId(TASK_ID);
        b.setProcessInstanceId(PROC_INST_ID);
        b.setNodeName(NODE_NAME);
        b.setMode(mode);
        b.setRule("ALL");
        b.setInitiator(OPERATOR);
        b.setStatus("0");
        b.setTotalCount(1);
        return b;
    }

    private OaCountersignItem item(Long itemId, Long batchId, String handler, String status)
    {
        OaCountersignItem it = new OaCountersignItem();
        it.setItemId(itemId);
        it.setBatchId(batchId);
        it.setTaskId(TASK_ID);
        it.setProcessInstanceId(PROC_INST_ID);
        it.setHandler(handler);
        it.setStatus(status);
        it.setVote("0");
        return it;
    }
}
