package com.yu.sam.service.impl;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;

import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.utils.date.DateUtils;
import com.yu.common.utils.text.StringUtils;
import com.yu.sam.domain.SamThesis;
import com.yu.sam.domain.SamThesisProcess;
import com.yu.sam.mapper.SamThesisProcessMapper;
import com.yu.system.domain.SysMessage;
import com.yu.system.domain.SysTodo;
import com.yu.system.notify.MessagePushedEvent;
import com.yu.system.notify.TodoPushedEvent;
import com.yu.system.service.impl.SysTodoServiceImpl;
import com.yu.system.service.impl.SysUserServiceImpl;

/**
 * 论文环节留痕与消息待办（A-9：从 {@link SamThesisServiceImpl} 拆出）。
 *
 * @author yu
 */
final class SamThesisNotifySupport
{
    private static final Logger log = LoggerFactory.getLogger(SamThesisNotifySupport.class);

    /** 消息与待办的业务类型 */
    private static final String TODO_TYPE = "thesisStage";

    private SamThesisNotifySupport()
    {
    }

    /** 写入环节留痕 */
    static void recordProcess(SamThesisProcessMapper processMapper, SysUserServiceImpl sysUserService,
            SamThesis thesis, String stage, String action, String title, String content, String attachment,
            String result, Double score, String opinion, String operator)
    {
        SamThesisProcess process = new SamThesisProcess();
        process.setThesisId(thesis.getThesisId());
        process.setStage(stage);
        process.setAction(action);
        process.setTitle(title);
        process.setContent(content);
        process.setAttachment(attachment);
        process.setResult(result);
        process.setScore(score);
        process.setOpinion(opinion);
        process.setOperator(operator);
        process.setOperatorName(resolveNickName(sysUserService, operator));
        process.setOperateTime(DateUtils.getNowDate());
        process.setCreateBy(operator);
        process.setCreateTime(DateUtils.getNowDate());
        processMapper.insertSamThesisProcess(process);
    }

    /** 站内消息（可选同时生成待办），失败不影响主流程 */
    static void notifyUser(SysUserServiceImpl sysUserService, SysTodoServiceImpl sysTodoService,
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
            SysMessage msg = new SysMessage();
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
            log.warn("毕业论文消息推送失败（user={}, thesisId={}）：{}", userName, businessId, e.getMessage());
        }
    }

    /** 完成指定论文、指定接收人的待办 */
    static void finishTodo(SysUserServiceImpl sysUserService, SysTodoServiceImpl sysTodoService, Long thesisId,
            String userName)
    {
        try
        {
            Long receiverId = resolveUserId(sysUserService, userName);
            if (receiverId == null)
            {
                return;
            }
            SysTodo query = new SysTodo();
            query.setReceiverId(receiverId);
            query.setStatus("0");
            List<SysTodo> todos = sysTodoService.selectTodoList(query);
            if (todos != null)
            {
                for (SysTodo todo : todos)
                {
                    if (TODO_TYPE.equals(todo.getBusinessType()) && thesisId.equals(todo.getBusinessId()))
                    {
                        sysTodoService.completeTodo(todo.getTodoId(), receiverId);
                    }
                }
            }
        }
        catch (Exception e)
        {
            log.warn("毕业论文待办核销失败（thesisId={}）：{}", thesisId, e.getMessage());
        }
    }

    private static Long resolveUserId(SysUserServiceImpl sysUserService, String userName)
    {
        if (StringUtils.isEmpty(userName))
        {
            return null;
        }
        SysUser user = sysUserService.selectUserByUserName(userName);
        return user == null ? null : user.getUserId();
    }

    private static String resolveNickName(SysUserServiceImpl sysUserService, String userName)
    {
        if (StringUtils.isEmpty(userName))
        {
            return null;
        }
        SysUser user = sysUserService.selectUserByUserName(userName);
        return user == null ? userName : user.getNickName();
    }
}
