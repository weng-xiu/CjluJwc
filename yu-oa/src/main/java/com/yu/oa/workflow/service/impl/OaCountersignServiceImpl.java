package com.yu.oa.workflow.service.impl;

import java.util.List;
import java.util.Map;

import org.flowable.engine.HistoryService;
import org.flowable.engine.TaskService;
import org.flowable.task.api.Task;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.yu.common.exception.ServiceException;
import com.yu.common.utils.date.DateUtils;
import com.yu.common.utils.text.StringUtils;
import com.yu.oa.workflow.domain.OaCountersignBatch;
import com.yu.oa.workflow.domain.OaCountersignItem;
import com.yu.oa.workflow.mapper.OaCountersignMapper;
import com.yu.system.domain.SysMessage;
import com.yu.system.domain.SysTodo;
import com.yu.system.service.impl.SysMessageServiceImpl;
import com.yu.system.service.impl.SysTodoServiceImpl;
import org.springframework.context.ApplicationEventPublisher;
import com.yu.system.service.impl.SysUserServiceImpl;

/**
 * 通用工作流协同服务实现（加签 / 会签 / 委托）
 *
 * @author ruoyi
 * @date 2026-09-26
 */
@Service
public class OaCountersignServiceImpl
{
    /** 加签模式：前加签 */
    public static final String MODE_PRE_SIGN = "0";

    /** 加签模式：后加签 */
    public static final String MODE_POST_SIGN = "1";

    /** 加签模式：会签 */
    public static final String MODE_COUNTER_SIGN = "2";

    /** 加签模式：委托 */
    public static final String MODE_DELEGATE = "3";

    /** 表决规则：全部同意 */
    public static final String RULE_ALL = "ALL";

    /** 表决规则：一人同意即定论 */
    public static final String RULE_ANY = "ANY";

    private static final Logger log = LoggerFactory.getLogger(OaCountersignServiceImpl.class);

    /** 待办业务类型，用于协同待办的创建与办结 */
    private static final String TODO_TYPE = "workflowCoSign";

    @Autowired
    private OaCountersignMapper oaCountersignMapper;

    @Autowired
    private TaskService taskService;

    @Autowired
    private HistoryService historyService;

    @Autowired
    private SysUserServiceImpl sysUserService;

    @Autowired
    private SysMessageServiceImpl sysMessageService;

    @Autowired
    private SysTodoServiceImpl sysTodoService;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Transactional(rollbackFor = Exception.class)
    public Long addSign(String taskId, String operator, String mode, List<String> handlers, String reason)
    {
        if (!MODE_PRE_SIGN.equals(mode) && !MODE_POST_SIGN.equals(mode))
        {
            throw new ServiceException("加签类型不合法");
        }
        Task task = requireOwnedTask(taskId, operator);
        List<String> users = OaCountersignBatchSupport.normalizeHandlers(sysUserService, handlers, operator);
        OaCountersignBatch batch = OaCountersignBatchSupport.createBatch(oaCountersignMapper, historyService, task,
                mode, RULE_ALL, operator, users.size(), reason);
        OaCountersignBatchSupport.createItems(oaCountersignMapper, sysUserService, batch, users, reason, operator);
        OaCountersignNotifySupport.addTaskComment(taskService, task,
                (MODE_PRE_SIGN.equals(mode) ? "前加签：" : "后加签：") + StringUtils.join(users, "、")
                        + (StringUtils.isNotEmpty(reason) ? "；说明：" + reason : ""));
        String actionName = MODE_PRE_SIGN.equals(mode) ? "前加签" : "后加签";
        for (String user : users)
        {
            OaCountersignNotifySupport.notify(sysUserService, sysTodoService, eventPublisher, user,
                    "【" + actionName + "】" + batch.getNodeName() + " 待您发表意见",
                    "流程节点「" + batch.getNodeName() + "」由 " + operator + " 发起" + actionName
                            + (StringUtils.isNotEmpty(reason) ? "，说明：" + reason : "")
                            + "，请在流程待办中发表意见。",
                    OaCountersignBatchSupport.resolveItemId(oaCountersignMapper, batch.getBatchId(), user), true);
        }
        return batch.getBatchId();
    }

    @Transactional(rollbackFor = Exception.class)
    public Long counterSign(String taskId, String operator, List<String> handlers, String rule, String reason)
    {
        String finalRule = StringUtils.isEmpty(rule) ? RULE_ALL : rule.toUpperCase();
        if (!RULE_ALL.equals(finalRule) && !RULE_ANY.equals(finalRule))
        {
            throw new ServiceException("会签规则不合法");
        }
        Task task = requireOwnedTask(taskId, operator);
        List<String> users = OaCountersignBatchSupport.normalizeHandlers(sysUserService, handlers, operator);
        if (users.size() < 2)
        {
            throw new ServiceException("会签人数不足，至少需要 2 名非本人办理人");
        }
        OaCountersignBatch batch = OaCountersignBatchSupport.createBatch(oaCountersignMapper, historyService, task,
                MODE_COUNTER_SIGN, finalRule, operator, users.size(), reason);
        OaCountersignBatchSupport.createItems(oaCountersignMapper, sysUserService, batch, users, reason, operator);
        OaCountersignNotifySupport.addTaskComment(taskService, task,
                "发起会签（" + (RULE_ALL.equals(finalRule) ? "全部同意" : "一人即决") + "）："
                        + StringUtils.join(users, "、") + (StringUtils.isNotEmpty(reason) ? "；说明：" + reason : ""));
        for (String user : users)
        {
            OaCountersignNotifySupport.notify(sysUserService, sysTodoService, eventPublisher, user,
                    "【会签】" + batch.getNodeName() + " 待您表决",
                    "流程节点「" + batch.getNodeName() + "」由 " + operator + " 发起会签，共 " + users.size()
                            + " 人表决，规则：" + (RULE_ALL.equals(finalRule) ? "全部同意方为通过" : "任一人同意即定论")
                            + (StringUtils.isNotEmpty(reason) ? "；说明：" + reason : "") + "。",
                    OaCountersignBatchSupport.resolveItemId(oaCountersignMapper, batch.getBatchId(), user), true);
        }
        return batch.getBatchId();
    }

    @Transactional(rollbackFor = Exception.class)
    public Long delegate(String taskId, String operator, String handler, String reason)
    {
        if (StringUtils.isEmpty(handler))
        {
            throw new ServiceException("请指定代办人");
        }
        if (handler.trim().equals(operator))
        {
            throw new ServiceException("委托对象不能是本人");
        }
        Task task = requireOwnedTask(taskId, operator);
        OaCountersignBatchSupport.assertNoHoldBatch(oaCountersignMapper, taskId);
        String target = handler.trim();
        if (sysUserService.selectUserByUserName(target) == null)
        {
            throw new ServiceException("委托对象不存在：" + target);
        }
        OaCountersignBatch batch = OaCountersignBatchSupport.createBatch(oaCountersignMapper, historyService, task,
                MODE_DELEGATE, RULE_ALL, operator, 1, reason);
        OaCountersignBatchSupport.createItems(oaCountersignMapper, sysUserService, batch,
                java.util.Collections.singletonList(target), reason, operator);
        // 委托保留 owner 为原办理人，仅移交 assignee，办结后自动知会原办理人
        taskService.setOwner(taskId, operator);
        taskService.setAssignee(taskId, target);
        OaCountersignNotifySupport.addTaskComment(taskService, task,
                "委托 " + target + " 代办" + (StringUtils.isNotEmpty(reason) ? "：" + reason : ""));
        OaCountersignNotifySupport.notify(sysUserService, sysTodoService, eventPublisher, target,
                "【委托代办】" + batch.getNodeName(),
                operator + " 将流程节点「" + batch.getNodeName() + "」委托您代办"
                        + (StringUtils.isNotEmpty(reason) ? "，说明：" + reason : "")
                        + "，办理完成后系统会自动知会原办理人。",
                OaCountersignBatchSupport.resolveItemId(oaCountersignMapper, batch.getBatchId(), target), true);
        return batch.getBatchId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void reclaimDelegate(String taskId, String operator, String reason)
    {
        Task task = taskService.createTaskQuery().taskId(taskId).singleResult();
        if (task == null)
        {
            throw new ServiceException("任务不存在或已办结");
        }
        if (!operator.equals(task.getOwner()) && !operator.equals(task.getAssignee()))
        {
            throw new ServiceException("仅原办理人可收回委托");
        }
        List<OaCountersignBatch> batches = oaCountersignMapper.selectActiveBatchByTaskId(taskId);
        boolean reclaimed = false;
        for (OaCountersignBatch batch : batches)
        {
            if (!MODE_DELEGATE.equals(batch.getMode()))
            {
                continue;
            }
            OaCountersignBatchSupport.closeBatch(oaCountersignMapper, batch.getBatchId());
            OaCountersignBatchSupport.cancelPendingItems(oaCountersignMapper, batch.getBatchId(), operator);
            taskService.setAssignee(taskId, operator);
            taskService.setOwner(taskId, null);
            OaCountersignNotifySupport.addTaskComment(taskService, task,
                    "收回委托" + (StringUtils.isNotEmpty(reason) ? "：" + reason : ""));
            for (OaCountersignItem item : oaCountersignMapper.selectItemsByBatchId(batch.getBatchId()))
            {
                OaCountersignNotifySupport.closeTodo(sysUserService, sysTodoService, item.getHandler(),
                        OaCountersignBatchSupport.resolveItemId(oaCountersignMapper, batch.getBatchId(),
                                item.getHandler()));
            }
            reclaimed = true;
        }
        if (!reclaimed)
        {
            throw new ServiceException("该任务当前不存在委托");
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void submitOpinion(Long itemId, String operator, boolean agree, String opinion)
    {
        OaCountersignItem item = oaCountersignMapper.selectItemById(itemId);
        if (item == null)
        {
            throw new ServiceException("协同意见不存在");
        }
        if (!operator.equals(item.getHandler()))
        {
            throw new ServiceException("该意见不属于当前用户");
        }
        if (!"0".equals(item.getStatus()))
        {
            throw new ServiceException("意见已提交，不可重复表态");
        }
        OaCountersignBatch batch = oaCountersignMapper.selectBatchById(item.getBatchId());
        if (batch == null || !"0".equals(batch.getStatus()))
        {
            throw new ServiceException("所属协同已取消或已结束");
        }
        OaCountersignItem update = new OaCountersignItem();
        update.setItemId(itemId);
        update.setVote(agree ? "1" : "2");
        update.setOpinion(opinion);
        update.setStatus("1");
        update.setHandleTime(DateUtils.getNowDate());
        update.setUpdateBy(operator);
        oaCountersignMapper.updateItem(update);

        OaCountersignNotifySupport.addTaskCommentById(taskService, batch.getTaskId(), batch.getProcessInstanceId(),
                (MODE_COUNTER_SIGN.equals(batch.getMode()) ? "会签表决" : "加签意见") + "（" + operator + "）："
                        + (agree ? "同意" : "不同意") + (StringUtils.isNotEmpty(opinion) ? " " + opinion : ""));
        OaCountersignNotifySupport.closeTodo(sysUserService, sysTodoService, operator, itemId);

        OaCountersignBatchSupport.refreshBatchCounters(oaCountersignMapper, batch);
        OaCountersignBatch latest = oaCountersignMapper.selectBatchById(batch.getBatchId());
        if (OaCountersignBatchSupport.isSatisfied(latest))
        {
            OaCountersignBatch release = new OaCountersignBatch();
            release.setBatchId(latest.getBatchId());
            release.setStatus("1");
            release.setReleaseTime(DateUtils.getNowDate());
            release.setUpdateBy(operator);
            oaCountersignMapper.updateBatch(release);
            OaCountersignNotifySupport.notify(sysUserService, sysTodoService, eventPublisher, latest.getInitiator(),
                    "【协同意见已齐】" + latest.getNodeName(),
                    "节点「" + latest.getNodeName() + "」的" + OaCountersignNotifySupport.modeName(latest.getMode())
                            + "意见已齐：" + "同意 " + latest.getAgreeCount() + " 人、不同意 " + latest.getDisagreeCount()
                            + " 人（共 " + latest.getTotalCount() + " 人），请继续提交处理结果。",
                    latest.getBatchId(), false);
        }
    }

    public List<OaCountersignItem> listMyPending(String handler)
    {
        return oaCountersignMapper.selectPendingItemsByHandler(handler);
    }

    public List<OaCountersignItem> listByProcessInstance(String processInstanceId)
    {
        return oaCountersignMapper.selectItemsByProcessInstanceId(processInstanceId);
    }

    public List<Map<String, Object>> listHandlerOptions()
    {
        return oaCountersignMapper.selectHandlerOptions();
    }

    public void assertGatePassed(String taskId)
    {
        List<OaCountersignBatch> batches = oaCountersignMapper.selectActiveBatchByTaskId(taskId);
        for (OaCountersignBatch batch : batches)
        {
            boolean blocking = MODE_PRE_SIGN.equals(batch.getMode()) || MODE_COUNTER_SIGN.equals(batch.getMode());
            if (!blocking)
            {
                continue;
            }
            int pending = oaCountersignMapper.countPendingByTaskAndMode(taskId, batch.getMode());
            if (pending > 0)
            {
                throw new ServiceException("该节点存在未回复的"
                        + OaCountersignNotifySupport.modeName(batch.getMode()) + "意见（" + pending
                        + " 条待表态），请等待意见返回后再提交");
            }
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void afterTaskCompleted(String taskId, String operator)
    {
        List<OaCountersignBatch> batches = oaCountersignMapper.selectActiveBatchByTaskId(taskId);
        for (OaCountersignBatch batch : batches)
        {
            OaCountersignBatchSupport.closeBatch(oaCountersignMapper, batch.getBatchId());
            if (MODE_DELEGATE.equals(batch.getMode()))
            {
                // 委托办结：知会保留为 owner 的原办理人
                OaCountersignNotifySupport.notify(sysUserService, sysTodoService, eventPublisher,
                        batch.getInitiator(), "【委托已办结】" + batch.getNodeName(),
                        operator + " 已代办完成流程节点「" + batch.getNodeName() + "」。",
                        batch.getBatchId(), false);
            }
            // 前加签/后加签/会签未表态意见随任务办结作废，清理其待办
            List<OaCountersignItem> items = oaCountersignMapper.selectItemsByBatchId(batch.getBatchId());
            for (OaCountersignItem item : items)
            {
                if ("0".equals(item.getStatus()))
                {
                    OaCountersignItem cancel = new OaCountersignItem();
                    cancel.setItemId(item.getItemId());
                    cancel.setStatus("2");
                    cancel.setUpdateBy(operator);
                    oaCountersignMapper.updateItem(cancel);
                    OaCountersignNotifySupport.closeTodo(sysUserService, sysTodoService, item.getHandler(),
                            item.getItemId());
                }
            }
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void cancelByProcessInstance(String processInstanceId)
    {
        oaCountersignMapper.cancelBatchByProcessInstanceId(processInstanceId);
    }

    // ------------------------------------------------------------------ 内部方法

    /**
     * 校验任务存在且由操作人办理
     */
    private Task requireOwnedTask(String taskId, String operator)
    {
        Task task = taskService.createTaskQuery().taskId(taskId).singleResult();
        if (task == null)
        {
            throw new ServiceException("任务不存在或已办结");
        }
        if (!operator.equals(task.getAssignee()))
        {
            throw new ServiceException("当前任务不在您的待办中，无法发起协同");
        }
        return task;
    }
}
