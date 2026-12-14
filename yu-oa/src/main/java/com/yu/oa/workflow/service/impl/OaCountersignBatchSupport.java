package com.yu.oa.workflow.service.impl;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.flowable.engine.HistoryService;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.task.api.Task;

import com.yu.common.exception.ServiceException;
import com.yu.common.utils.date.DateUtils;
import com.yu.common.utils.text.StringUtils;
import com.yu.oa.workflow.domain.OaCountersignBatch;
import com.yu.oa.workflow.domain.OaCountersignItem;
import com.yu.oa.workflow.mapper.OaCountersignMapper;
import com.yu.oa.workflow.service.impl.OaCountersignServiceImpl;
import com.yu.system.facade.SystemCollaborationFacade;

/**
 * 协同批次与明细的创建、计数、关闭逻辑（A-9：从 {@link OaCountersignServiceImpl} 拆出）。
 *
 * @author yu
 */
final class OaCountersignBatchSupport
{
    private OaCountersignBatchSupport()
    {
    }

    /**
     * 同一任务允许并存前加签与后加签，但委托与协同互斥（避免办理人归属歧义）。
     */
    static void assertNoHoldBatch(OaCountersignMapper mapper, String taskId)
    {
        for (OaCountersignBatch batch : mapper.selectActiveBatchByTaskId(taskId))
        {
            if (OaCountersignServiceImpl.MODE_DELEGATE.equals(batch.getMode()))
            {
                throw new ServiceException("该任务已处于委托代办中");
            }
        }
    }

    /**
     * 去空、去重、剔除本人，并校验用户存在。
     */
    static List<String> normalizeHandlers(SystemCollaborationFacade sysUserService, List<String> handlers, String operator)
    {
        if (handlers == null || handlers.isEmpty())
        {
            throw new ServiceException("请至少选择一名协同办理人");
        }
        Set<String> set = new LinkedHashSet<>();
        for (String handler : handlers)
        {
            if (StringUtils.isEmpty(handler))
            {
                continue;
            }
            String user = handler.trim();
            if (user.equals(operator))
            {
                continue;
            }
            if (sysUserService.selectUserByUserName(user) == null)
            {
                throw new ServiceException("协同办理人不存在：" + user);
            }
            set.add(user);
        }
        if (set.isEmpty())
        {
            throw new ServiceException("协同办理人不能仅为本人");
        }
        return new ArrayList<>(set);
    }

    static OaCountersignBatch createBatch(OaCountersignMapper mapper, HistoryService historyService, Task task,
            String mode, String rule, String initiator, int total, String reason)
    {
        assertNoHoldBatchIfDelegate(mapper, task.getId(), mode);
        OaCountersignBatch batch = new OaCountersignBatch();
        batch.setTaskId(task.getId());
        batch.setProcessInstanceId(task.getProcessInstanceId());
        batch.setProcessDefinitionName(resolveProcessName(historyService, task.getProcessInstanceId()));
        batch.setNodeId(task.getTaskDefinitionKey());
        batch.setNodeName(task.getName());
        batch.setMode(mode);
        batch.setRule(rule);
        batch.setInitiator(initiator);
        batch.setTotalCount(total);
        batch.setDoneCount(0);
        batch.setAgreeCount(0);
        batch.setDisagreeCount(0);
        batch.setStatus("0");
        batch.setCreateBy(initiator);
        batch.setCreateTime(DateUtils.getNowDate());
        batch.setRemark(reason);
        mapper.insertBatch(batch);
        return batch;
    }

    /**
     * 前加签/会签进行中不允许再委托，防止办理权归属歧义。
     */
    private static void assertNoHoldBatchIfDelegate(OaCountersignMapper mapper, String taskId, String mode)
    {
        if (!OaCountersignServiceImpl.MODE_DELEGATE.equals(mode))
        {
            return;
        }
        assertNoHoldBatch(mapper, taskId);
    }

    static void createItems(OaCountersignMapper mapper, SystemCollaborationFacade sysUserService, OaCountersignBatch batch,
            List<String> users, String reason, String operator)
    {
        for (String user : users)
        {
            OaCountersignItem item = new OaCountersignItem();
            item.setBatchId(batch.getBatchId());
            item.setTaskId(batch.getTaskId());
            item.setProcessInstanceId(batch.getProcessInstanceId());
            item.setHandler(user);
            item.setHandlerName(OaCountersignNotifySupport.resolveNickName(sysUserService, user));
            item.setVote("0");
            item.setStatus("0");
            item.setCreateBy(operator);
            item.setCreateTime(DateUtils.getNowDate());
            item.setRemark(reason);
            mapper.insertItem(item);
        }
    }

    static void refreshBatchCounters(OaCountersignMapper mapper, OaCountersignBatch batch)
    {
        int done = 0;
        int agree = 0;
        int disagree = 0;
        for (OaCountersignItem item : mapper.selectItemsByBatchId(batch.getBatchId()))
        {
            if (!"1".equals(item.getStatus()))
            {
                continue;
            }
            done++;
            if ("1".equals(item.getVote()))
            {
                agree++;
            }
            else if ("2".equals(item.getVote()))
            {
                disagree++;
            }
        }
        OaCountersignBatch update = new OaCountersignBatch();
        update.setBatchId(batch.getBatchId());
        update.setDoneCount(done);
        update.setAgreeCount(agree);
        update.setDisagreeCount(disagree);
        update.setUpdateTime(DateUtils.getNowDate());
        mapper.updateBatch(update);
    }

    /**
     * ALL：全部表态后齐备；ANY：出现同意或全部不同意即定论。
     */
    static boolean isSatisfied(OaCountersignBatch batch)
    {
        if (batch == null || !"0".equals(batch.getStatus()))
        {
            return false;
        }
        int total = batch.getTotalCount() == null ? 0 : batch.getTotalCount();
        int done = batch.getDoneCount() == null ? 0 : batch.getDoneCount();
        int agree = batch.getAgreeCount() == null ? 0 : batch.getAgreeCount();
        if (OaCountersignServiceImpl.RULE_ANY.equals(batch.getRule()))
        {
            return agree > 0 || done >= total;
        }
        return done >= total;
    }

    static void closeBatch(OaCountersignMapper mapper, Long batchId)
    {
        OaCountersignBatch update = new OaCountersignBatch();
        update.setBatchId(batchId);
        update.setStatus("1");
        update.setReleaseTime(DateUtils.getNowDate());
        mapper.updateBatch(update);
    }

    static void cancelPendingItems(OaCountersignMapper mapper, Long batchId, String operator)
    {
        for (OaCountersignItem item : mapper.selectItemsByBatchId(batchId))
        {
            if ("0".equals(item.getStatus()))
            {
                OaCountersignItem cancel = new OaCountersignItem();
                cancel.setItemId(item.getItemId());
                cancel.setStatus("2");
                cancel.setUpdateBy(operator);
                mapper.updateItem(cancel);
            }
        }
    }

    /**
     * 按批次取指定办理人的明细ID（作为待办业务主键，便于精确办结）。
     */
    static Long resolveItemId(OaCountersignMapper mapper, Long batchId, String handler)
    {
        for (OaCountersignItem item : mapper.selectItemsByBatchId(batchId))
        {
            if (handler.equals(item.getHandler()))
            {
                return item.getItemId();
            }
        }
        return batchId;
    }

    private static String resolveProcessName(HistoryService historyService, String processInstanceId)
    {
        if (StringUtils.isEmpty(processInstanceId))
        {
            return null;
        }
        HistoricProcessInstance hpi = historyService.createHistoricProcessInstanceQuery()
                .processInstanceId(processInstanceId).singleResult();
        return hpi == null ? null : hpi.getProcessDefinitionName();
    }
}
