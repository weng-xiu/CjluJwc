package com.yu.sam.service.impl;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;

import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.sam.domain.SamStatusChange;
import com.yu.system.domain.SysMessage;
import com.yu.system.domain.SysTodo;
import com.yu.system.notify.MessagePushedEvent;
import com.yu.system.notify.TodoPushedEvent;
import com.yu.system.service.impl.SysTodoServiceImpl;
import com.yu.system.service.impl.SysUserServiceImpl;

/**
 * 学籍异动通知与待办（A-9：从 {@link SamStatusChangeServiceImpl} 拆出）。
 *
 * @author yu
 */
final class SamStatusChangeNotifySupport
{
    private static final Logger log = LoggerFactory.getLogger(SamStatusChangeNotifySupport.class);

    private static final String BUSINESS_TYPE = "statusChange";

    private SamStatusChangeNotifySupport()
    {
    }

    /** P1：向院系审批人推送待办+消息（异常不影响主流程） */
    static void notifyApprovalTodo(SysUserServiceImpl sysUserService, ApplicationEventPublisher eventPublisher,
            SamStatusChange change, String approver)
    {
        try
        {
            Long receiverId = resolveUserId(sysUserService, approver);
            if (receiverId == null)
            {
                return;
            }
            String title = "学籍异动待审批（编号" + change.getChangeId() + "）";
            SysTodo todo = new SysTodo();
            todo.setReceiverId(receiverId);
            todo.setTodoType("1");
            todo.setTitle(title);
            todo.setBusinessType(BUSINESS_TYPE);
            todo.setBusinessId(change.getChangeId());
            todo.setCreateBy(SecurityUtils.getUsername());
            eventPublisher.publishEvent(new TodoPushedEvent(todo));

            SysMessage msg = new SysMessage();
            msg.setReceiverId(receiverId);
            msg.setMsgType("1");
            msg.setTitle(title);
            msg.setContent("您有一条学籍异动申请待审批，学生ID=" + change.getStudentId() + "，异动类型="
                    + change.getChangeType());
            msg.setBusinessType(BUSINESS_TYPE);
            msg.setBusinessId(change.getChangeId());
            msg.setCreateBy(SecurityUtils.getUsername());
            eventPublisher.publishEvent(new MessagePushedEvent(msg));
        }
        catch (Exception e)
        {
            log.error("异动待办推送失败（changeId={}）", change.getChangeId(), e);
        }
    }

    /** P1：向申请发起人推送审批结果消息 */
    static void notifyApplicant(SysUserServiceImpl sysUserService, ApplicationEventPublisher eventPublisher,
            SamStatusChange change, String title, String content)
    {
        try
        {
            String applicant = change.getCreateBy();
            Long receiverId = resolveUserId(sysUserService, applicant);
            if (receiverId == null)
            {
                return;
            }
            SysMessage msg = new SysMessage();
            msg.setReceiverId(receiverId);
            msg.setMsgType("1");
            msg.setTitle(title);
            msg.setContent(content);
            msg.setBusinessType(BUSINESS_TYPE);
            msg.setBusinessId(change.getChangeId());
            msg.setCreateBy(SecurityUtils.getUsername());
            eventPublisher.publishEvent(new MessagePushedEvent(msg));
        }
        catch (Exception e)
        {
            log.error("异动结果消息推送失败（changeId={}）", change.getChangeId(), e);
        }
    }

    /** P1：办结该异动相关的未办待办 */
    static void completeStatusChangeTodos(SysTodoServiceImpl sysTodoService, Long changeId)
    {
        try
        {
            SysTodo query = new SysTodo();
            query.setBusinessType(BUSINESS_TYPE);
            query.setStatus("0");
            List<SysTodo> todos = sysTodoService.selectTodoList(query);
            if (todos != null)
            {
                for (SysTodo t : todos)
                {
                    if (changeId.equals(t.getBusinessId()))
                    {
                        sysTodoService.completeTodo(t.getTodoId(), t.getReceiverId());
                    }
                }
            }
        }
        catch (Exception e)
        {
            log.error("办结异动待办失败（changeId={}）", changeId, e);
        }
    }

    private static Long resolveUserId(SysUserServiceImpl sysUserService, String userName)
    {
        if (userName == null || userName.trim().isEmpty())
        {
            return null;
        }
        try
        {
            SysUser user = sysUserService.selectUserByUserName(userName);
            return user != null ? user.getUserId() : null;
        }
        catch (Exception e)
        {
            log.warn("解析用户[{}]失败：{}", userName, e.getMessage());
            return null;
        }
    }
}
