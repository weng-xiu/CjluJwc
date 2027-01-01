package com.yu.oa.workflow.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.flowable.engine.HistoryService;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.engine.history.HistoricProcessInstanceQuery;
import org.flowable.task.api.Task;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.exception.ServiceException;
import com.yu.oa.workflow.domain.OaCountersignBatch;
import com.yu.oa.workflow.domain.OaCountersignItem;
import com.yu.oa.workflow.mapper.OaCountersignMapper;
import com.yu.system.facade.SystemCollaborationFacade;

/**
 * 协同批次与明细支撑逻辑测试：模式互斥、办理人归一、批次计数、齐备判定与取消/定位明细。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OaCountersignBatchSupportTest
{
    private static final String OPERATOR = "zhang3";
    private static final String USER_A = "li4";
    private static final String USER_B = "wang5";

    @Mock
    private OaCountersignMapper mapper;

    @Mock
    private HistoryService historyService;

    @Mock
    private HistoricProcessInstanceQuery historicQuery;

    @Mock
    private HistoricProcessInstance historicProcessInstance;

    @Mock
    private SystemCollaborationFacade sysUserService;

    private static OaCountersignBatch batch(Long id, String mode)
    {
        OaCountersignBatch b = new OaCountersignBatch();
        b.setBatchId(id);
        b.setTaskId("t-1");
        b.setMode(mode);
        b.setRule(OaCountersignServiceImpl.RULE_ALL);
        b.setStatus("0");
        return b;
    }

    private static OaCountersignItem item(Long itemId, Long batchId, String handler, String status, String vote)
    {
        OaCountersignItem it = new OaCountersignItem();
        it.setItemId(itemId);
        it.setBatchId(batchId);
        it.setHandler(handler);
        it.setStatus(status);
        it.setVote(vote);
        return it;
    }

    private static SysUser user(String name)
    {
        SysUser u = new SysUser();
        u.setUserName(name);
        u.setNickName(name + "-昵称");
        u.setUserId(100L);
        return u;
    }

    private Task task(String procId)
    {
        Task task = mock(Task.class);
        when(task.getId()).thenReturn("t-1");
        when(task.getProcessInstanceId()).thenReturn(procId);
        when(task.getTaskDefinitionKey()).thenReturn("node-1");
        when(task.getName()).thenReturn("部门审批");
        return task;
    }

    // ------------------------------------------------------------ assertNoHoldBatch

    @Test
    @DisplayName("进行中批次为委托模式时拒绝再次持有，其他模式放行")
    void assertNoHoldBatchRejectsOnlyDelegate()
    {
        when(mapper.selectActiveBatchByTaskId("t-1")).thenReturn(Collections.singletonList(batch(1L, "3")));
        ServiceException ex = assertThrows(ServiceException.class,
                () -> OaCountersignBatchSupport.assertNoHoldBatch(mapper, "t-1"));
        assertEquals("该任务已处于委托代办中", ex.getMessage());

        when(mapper.selectActiveBatchByTaskId("t-1")).thenReturn(Arrays.asList(batch(1L, "0"), batch(2L, "1")));
        OaCountersignBatchSupport.assertNoHoldBatch(mapper, "t-1");

        when(mapper.selectActiveBatchByTaskId("t-1")).thenReturn(Collections.emptyList());
        OaCountersignBatchSupport.assertNoHoldBatch(mapper, "t-1");
    }

    // ------------------------------------------------------------ normalizeHandlers

    @Test
    @DisplayName("办理人为空集合或 null 时拒绝")
    void normalizeRejectsEmptyHandlers()
    {
        ServiceException nullEx = assertThrows(ServiceException.class,
                () -> OaCountersignBatchSupport.normalizeHandlers(sysUserService, null, OPERATOR));
        assertEquals("请至少选择一名协同办理人", nullEx.getMessage());

        ServiceException emptyEx = assertThrows(ServiceException.class,
                () -> OaCountersignBatchSupport.normalizeHandlers(sysUserService, Collections.emptyList(), OPERATOR));
        assertEquals("请至少选择一名协同办理人", emptyEx.getMessage());
    }

    @Test
    @DisplayName("办理人去空、去重、剔本人并去掉首尾空格")
    void normalizeTrimsDedupesAndRemovesOperator()
    {
        when(sysUserService.selectUserByUserName(anyString())).thenAnswer(inv -> user(inv.getArgument(0)));

        List<String> result = OaCountersignBatchSupport.normalizeHandlers(sysUserService,
                Arrays.asList(USER_A, "  " + USER_A + "  ", "", "   ", OPERATOR, USER_B), OPERATOR);

        assertEquals(Arrays.asList(USER_A, USER_B), result);
        verify(sysUserService, never()).selectUserByUserName(OPERATOR);
    }

    @Test
    @DisplayName("办理人不全是本人时，仅剩本人或空白项会被拒绝")
    void normalizeRejectsOnlySelf()
    {
        ServiceException ex = assertThrows(ServiceException.class,
                () -> OaCountersignBatchSupport.normalizeHandlers(sysUserService,
                        Arrays.asList(OPERATOR, "   ", OPERATOR), OPERATOR));
        assertEquals("协同办理人不能仅为本人", ex.getMessage());
    }

    @Test
    @DisplayName("办理人不存在时拒绝并指明用户名")
    void normalizeRejectsUnknownUser()
    {
        when(sysUserService.selectUserByUserName(USER_A)).thenReturn(null);
        ServiceException ex = assertThrows(ServiceException.class,
                () -> OaCountersignBatchSupport.normalizeHandlers(sysUserService,
                        Collections.singletonList(USER_A), OPERATOR));
        assertEquals("协同办理人不存在：" + USER_A, ex.getMessage());
    }

    // ------------------------------------------------------------ createBatch

    @Test
    @DisplayName("createBatch：填充批次元数据并从历史流程取流程名称")
    void createBatchFillsMetadataAndProcessName()
    {
        when(historyService.createHistoricProcessInstanceQuery()).thenReturn(historicQuery);
        when(historicQuery.processInstanceId("p-1")).thenReturn(historicQuery);
        when(historicQuery.singleResult()).thenReturn(historicProcessInstance);
        when(historicProcessInstance.getProcessDefinitionName()).thenReturn("请假流程");

        OaCountersignBatch created = OaCountersignBatchSupport.createBatch(mapper, historyService, task("p-1"),
                "0", "ALL", OPERATOR, 2, "请尽快");

        assertEquals("t-1", created.getTaskId());
        assertEquals("p-1", created.getProcessInstanceId());
        assertEquals("请假流程", created.getProcessDefinitionName());
        assertEquals("node-1", created.getNodeId());
        assertEquals("部门审批", created.getNodeName());
        assertEquals("0", created.getMode());
        assertEquals("ALL", created.getRule());
        assertEquals(OPERATOR, created.getInitiator());
        assertEquals(2, created.getTotalCount());
        assertEquals(0, created.getDoneCount());
        assertEquals(0, created.getAgreeCount());
        assertEquals(0, created.getDisagreeCount());
        assertEquals("0", created.getStatus());
        assertEquals(OPERATOR, created.getCreateBy());
        assertNotNull(created.getCreateTime());
        assertEquals("请尽快", created.getRemark());
        verify(mapper).insertBatch(created);
    }

    @Test
    @DisplayName("createBatch：流程实例为空或历史查不到时不设置流程名称")
    void createBatchProcessNameNullCases()
    {
        OaCountersignBatch noProc = OaCountersignBatchSupport.createBatch(mapper, historyService, task(""),
                "0", "ALL", OPERATOR, 1, null);
        assertNull(noProc.getProcessDefinitionName());
        verify(historyService, never()).createHistoricProcessInstanceQuery();

        when(historyService.createHistoricProcessInstanceQuery()).thenReturn(historicQuery);
        when(historicQuery.processInstanceId("p-2")).thenReturn(historicQuery);
        when(historicQuery.singleResult()).thenReturn(null);
        OaCountersignBatch missing = OaCountersignBatchSupport.createBatch(mapper, historyService, task("p-2"),
                "0", "ALL", OPERATOR, 1, null);
        assertNull(missing.getProcessDefinitionName());
    }

    @Test
    @DisplayName("createBatch：委托模式需先做互斥检查，前加签模式不做")
    void createBatchDelegateModeChecksHoldBatch()
    {
        when(mapper.selectActiveBatchByTaskId("t-1")).thenReturn(Collections.singletonList(batch(1L, "3")));
        ServiceException ex = assertThrows(ServiceException.class,
                () -> OaCountersignBatchSupport.createBatch(mapper, historyService, task(null),
                        OaCountersignServiceImpl.MODE_DELEGATE, "ALL", OPERATOR, 1, "r"));
        assertEquals("该任务已处于委托代办中", ex.getMessage());

        when(mapper.selectActiveBatchByTaskId("t-1")).thenReturn(Collections.emptyList());
        OaCountersignBatch created = OaCountersignBatchSupport.createBatch(mapper, historyService, task(null),
                OaCountersignServiceImpl.MODE_DELEGATE, "ALL", OPERATOR, 1, "r");
        assertNotNull(created);
        verify(mapper).insertBatch(created);

        OaCountersignBatchSupport.createBatch(mapper, historyService, task(null),
                OaCountersignServiceImpl.MODE_PRE_SIGN, "ALL", OPERATOR, 1, "r");
        verify(mapper, times(2)).insertBatch(any());
    }

    // ------------------------------------------------------------ createItems

    @Test
    @DisplayName("createItems：每条明细解析昵称（无昵称回退登录名）并写入批次归属")
    void createItemsResolvesNickName()
    {
        when(sysUserService.selectUserByUserName(USER_A)).thenReturn(user(USER_A));
        when(sysUserService.selectUserByUserName(USER_B)).thenReturn(null);
        OaCountersignBatch batch = batch(10L, "2");

        OaCountersignBatchSupport.createItems(mapper, sysUserService, batch,
                Arrays.asList(USER_A, USER_B), "说明", OPERATOR);

        ArgumentCaptor<OaCountersignItem> cap = ArgumentCaptor.forClass(OaCountersignItem.class);
        verify(mapper, times(2)).insertItem(cap.capture());
        List<OaCountersignItem> saved = cap.getAllValues();
        assertEquals(10L, saved.get(0).getBatchId());
        assertEquals("t-1", saved.get(0).getTaskId());
        assertEquals(USER_A, saved.get(0).getHandler());
        assertEquals(USER_A + "-昵称", saved.get(0).getHandlerName());
        assertEquals("0", saved.get(0).getVote());
        assertEquals("0", saved.get(0).getStatus());
        assertEquals(OPERATOR, saved.get(0).getCreateBy());
        assertEquals("说明", saved.get(0).getRemark());
        assertEquals(USER_B, saved.get(1).getHandler());
        assertEquals(USER_B, saved.get(1).getHandlerName());
    }

    // ------------------------------------------------------------ refreshBatchCounters

    @Test
    @DisplayName("refreshBatchCounters：仅统计已处理明细，投票 1/2 分别累计同意与拒绝")
    void refreshBatchCountersCountsSettledVotes()
    {
        OaCountersignBatch batch = batch(10L, "2");
        when(mapper.selectItemsByBatchId(10L)).thenReturn(Arrays.asList(
                item(1L, 10L, USER_A, "0", "1"),
                item(2L, 10L, USER_B, "1", "1"),
                item(3L, 10L, USER_A, "1", "2"),
                item(4L, 10L, USER_B, "1", "0")));

        OaCountersignBatchSupport.refreshBatchCounters(mapper, batch);

        ArgumentCaptor<OaCountersignBatch> cap = ArgumentCaptor.forClass(OaCountersignBatch.class);
        verify(mapper).updateBatch(cap.capture());
        OaCountersignBatch update = cap.getValue();
        assertEquals(10L, update.getBatchId());
        assertEquals(3, update.getDoneCount());
        assertEquals(1, update.getAgreeCount());
        assertEquals(1, update.getDisagreeCount());
        assertNotNull(update.getUpdateTime());
    }

    // ------------------------------------------------------------ isSatisfied

    @Test
    @DisplayName("isSatisfied：空批次或非进行中批次一律不齐备")
    void isSatisfiedRejectsNullAndClosed()
    {
        assertFalse(OaCountersignBatchSupport.isSatisfied(null));
        OaCountersignBatch closed = batch(1L, "2");
        closed.setStatus("1");
        assertFalse(OaCountersignBatchSupport.isSatisfied(closed));
    }

    @Test
    @DisplayName("isSatisfied：ALL 规则需全部表态，计数字段为空按 0 处理")
    void isSatisfiedAllRule()
    {
        OaCountersignBatch notDone = batch(1L, "2");
        notDone.setRule(OaCountersignServiceImpl.RULE_ALL);
        notDone.setTotalCount(2);
        notDone.setDoneCount(1);
        assertFalse(OaCountersignBatchSupport.isSatisfied(notDone));

        OaCountersignBatch done = batch(1L, "2");
        done.setRule(OaCountersignServiceImpl.RULE_ALL);
        done.setTotalCount(2);
        done.setDoneCount(2);
        assertTrue(OaCountersignBatchSupport.isSatisfied(done));

        OaCountersignBatch nullCounts = batch(1L, "2");
        nullCounts.setRule(OaCountersignServiceImpl.RULE_ALL);
        assertTrue(OaCountersignBatchSupport.isSatisfied(nullCounts), "0/0 视为齐备");
    }

    @Test
    @DisplayName("isSatisfied：ANY 规则一人同意即齐备，全部表态也齐备，否则不齐备")
    void isSatisfiedAnyRule()
    {
        OaCountersignBatch agreed = batch(1L, "2");
        agreed.setRule(OaCountersignServiceImpl.RULE_ANY);
        agreed.setTotalCount(3);
        agreed.setDoneCount(1);
        agreed.setAgreeCount(1);
        assertTrue(OaCountersignBatchSupport.isSatisfied(agreed));

        OaCountersignBatch allDone = batch(1L, "2");
        allDone.setRule(OaCountersignServiceImpl.RULE_ANY);
        allDone.setTotalCount(2);
        allDone.setDoneCount(2);
        allDone.setAgreeCount(0);
        assertTrue(OaCountersignBatchSupport.isSatisfied(allDone));

        OaCountersignBatch pending = batch(1L, "2");
        pending.setRule(OaCountersignServiceImpl.RULE_ANY);
        pending.setTotalCount(2);
        pending.setDoneCount(1);
        assertFalse(OaCountersignBatchSupport.isSatisfied(pending));
    }

    // ------------------------------------------------------------ close/cancel/resolve

    @Test
    @DisplayName("closeBatch：置状态 1 并记录释放时间")
    void closeBatchMarksReleased()
    {
        OaCountersignBatchSupport.closeBatch(mapper, 50L);

        ArgumentCaptor<OaCountersignBatch> cap = ArgumentCaptor.forClass(OaCountersignBatch.class);
        verify(mapper).updateBatch(cap.capture());
        assertEquals(50L, cap.getValue().getBatchId());
        assertEquals("1", cap.getValue().getStatus());
        assertNotNull(cap.getValue().getReleaseTime());
    }

    @Test
    @DisplayName("cancelPendingItems：只作废待处理明细，已处理明细保持不变")
    void cancelPendingItemsCancelsOnlyPending()
    {
        when(mapper.selectItemsByBatchId(50L)).thenReturn(Arrays.asList(
                item(1L, 50L, USER_A, "0", "0"),
                item(2L, 50L, USER_B, "1", "1")));

        OaCountersignBatchSupport.cancelPendingItems(mapper, 50L, OPERATOR);

        ArgumentCaptor<OaCountersignItem> cap = ArgumentCaptor.forClass(OaCountersignItem.class);
        verify(mapper, times(1)).updateItem(cap.capture());
        assertEquals(1L, cap.getValue().getItemId());
        assertEquals("2", cap.getValue().getStatus());
        assertEquals(OPERATOR, cap.getValue().getUpdateBy());
    }

    @Test
    @DisplayName("resolveItemId：命中办理人返回明细ID，否则回退批次ID")
    void resolveItemIdFallsBackToBatchId()
    {
        when(mapper.selectItemsByBatchId(50L)).thenReturn(Arrays.asList(
                item(1L, 50L, USER_A, "0", "0"),
                item(2L, 50L, USER_B, "0", "0")));

        assertEquals(2L, OaCountersignBatchSupport.resolveItemId(mapper, 50L, USER_B));
        assertEquals(50L, OaCountersignBatchSupport.resolveItemId(mapper, 50L, "nobody"));
    }
}
