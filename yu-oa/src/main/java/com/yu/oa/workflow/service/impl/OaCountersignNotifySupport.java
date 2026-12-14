package com.yu.oa.workflow.service.impl;

import org.flowable.engine.TaskService;
import org.flowable.task.api.Task;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;

import com.yu.common.utils.text.StringUtils;
import com.yu.oa.workflow.service.impl.OaCountersignServiceImpl;
import com.yu.system.domain.SysTodo;
import com.yu.system.notify.MessagePushedEvent;
import com.yu.system.notify.TodoPushedEvent;
import com.yu.system.service.impl.SysTodoServiceImpl;
import com.yu.system.service.impl.SysUserServiceImpl;

/**
 * 工作流协同通知与意见留痕（A-9：从 {@link OaCountersignServiceImpl} 拆出）。
 *
 * @author yu
 */
final class OaCountersignNotifySupport
{
    private static final Logger log = LoggerFactory.getLogger(OaCountersignNotifySupport.class);

    /** 待办业务类型，用于协同待办的创建与办结 */
    private static final String TODO_TYPE = "workflowCoSign";

    private OaCountersignNotifySupport()
    {
    }

    /**
     * 写入流程意见留痕；失败只告警，不影响主流程。
     */
    static void addTaskComment(TaskService taskService, Task task, String message)
    {
        addTaskCommentById(taskService, task.getId(), task.getProcessInstanceId(), message);
    }

    static void addTaskCommentById(TaskService taskService, String taskId, String processInstanceId, String message)
    {
        try
        {
            taskService.addComment(taskId, processInstanceId, message);
        }
        catch (Exception e)
        {
            log.warn("写入流程意见留痕失败 taskId={}：{}", taskId, e.getMessage());
        }
    }

    /**
     * 推送站内消息，withTodo 时同步生成待办。
     */
    static void notify(SysUserServiceImpl sysUserService, SysTodoServiceImpl sysTodoService,
            ApplicationEventPublisher eventPublisher, String userName, String title, String content, Long businessId,
            boolean withTodo)
    {
        try
        {
            Long receiverId = resolveUserId(sysUserService, userName);
            if (receiverId == null)
            {
                return;
            }
            if (withTodo)
            {
                SysTodo todo = new SysTodo();
                todo.setReceiverId(receiverId);
                todo.setTodoType("1");
                todo.setTitle(title);
                todo.setBusinessType(TODO_TYPE);
                todo.setBusinessId(businessId);
                todo.setCreateBy("system");
                eventPublisher.publishEvent(new TodoPushedEvent(todo));
            }
            com.yu.system.domain.SysMessage msg = new com.yu.system.domain.SysMessage();
            msg.setReceiverId(receiverId);
            msg.setMsgType("1");
            msg.setTitle(title);
            msg.setContent(content);
            msg.setBusinessType(TODO_TYPE);
            msg.setBusinessId(businessId);
            msg.setCreateBy("system");
            eventPublisher.publishEvent(new MessagePushedEvent(msg));
        }
        catch (Exception e)
        {
            log.error("工作流协同通知推送失败（user={}, title={}）", userName, title, e);
        }
    }

    /**
     * 办结指定明细对应的协同待办。
     */
    static void closeTodo(SysUserServiceImpl sysUserService, SysTodoServiceImpl sysTodoService, String userName,
            Long businessId)
    {
        try
        {
            Long receiverId = resolveUserId(sysUserService, userName);
            if (receiverId == null || businessId == null)
            {
                return;
            }
            SysTodo query = new SysTodo();
            query.setReceiverId(receiverId);
            query.setBusinessType(TODO_TYPE);
            query.setStatus("0");
            for (SysTodo todo : sysTodoService.selectTodoList(query))
            {
                if (businessId.equals(todo.getBusinessId()))
                {
                    sysTodoService.completeTodo(todo.getTodoId(), receiverId);
                }
            }
        }
        catch (Exception e)
        {
            log.warn("办结协同待办失败 user={} itemId={}：{}", userName, businessId, e.getMessage());
        }
    }

    static String modeName(String mode)
    {
        if (OaCountersignServiceImpl.MODE_PRE_SIGN.equals(mode))
        {
            return "前加签";
        }
        if (OaCountersignServiceImpl.MODE_POST_SIGN.equals(mode))
        {
            return "后加签";
        }
        if (OaCountersignServiceImpl.MODE_COUNTER_SIGN.equals(mode))
        {
            return "会签";
        }
        if (OaCountersignServiceImpl.MODE_DELEGATE.equals(mode))
        {
            return "委托";
        }
        return "协同";
    }

    private static Long resolveUserId(SysUserServiceImpl sysUserService, String userName)
    {
        com.yu.common.core.domain.entity.SysUser user = sysUserService.selectUserByUserName(userName);
        return user == null ? null : user.getUserId();
    }

    static String resolveNickName(SysUserServiceImpl sysUserService, String userName)
    {
        com.yu.common.core.domain.entity.SysUser user = sysUserService.selectUserByUserName(userName);
        return user == null ? userName : StringUtils.nvl(user.getNickName(), userName);
    }
}
