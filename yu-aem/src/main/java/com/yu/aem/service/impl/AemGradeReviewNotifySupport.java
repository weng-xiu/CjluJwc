package com.yu.aem.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;

import com.yu.aem.domain.AemGradeReview;
import com.yu.aem.mapper.AemGradeReviewMapper;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.common.utils.text.StringUtils;
import com.yu.system.domain.SysMessage;
import com.yu.system.domain.SysTodo;
import com.yu.system.notify.MessagePushedEvent;
import com.yu.system.notify.TodoPushedEvent;
import com.yu.system.service.impl.SysTodoServiceImpl;
import com.yu.system.service.impl.SysUserServiceImpl;

/**
 * 成绩复核通知与待办（A-9：从 {@link AemGradeReviewServiceImpl} 拆出）。
 *
 * @author yu
 */
final class AemGradeReviewNotifySupport
{
    private static final Logger log = LoggerFactory.getLogger(AemGradeReviewNotifySupport.class);

    private AemGradeReviewNotifySupport()
    {
    }

    /** 向审批人推送待办+消息（异常不阻断主流程） */
    static void notifyTodo(SysUserServiceImpl sysUserService, ApplicationEventPublisher eventPublisher, String approver,
            Long reviewId, String title, String content)
    {
        try
        {
            Long receiverId = resolveUserId(sysUserService, approver);
            if (receiverId == null)
            {
                return;
            }
            SysTodo todo = new SysTodo();
            todo.setReceiverId(receiverId);
            todo.setTodoType("1");
            todo.setTitle(title);
            todo.setBusinessType(AemGradeReviewServiceImpl.BUSINESS_TYPE);
            todo.setBusinessId(reviewId);
            todo.setCreateBy(SecurityUtils.getUsername());
            eventPublisher.publishEvent(new TodoPushedEvent(todo));

            SysMessage msg = new SysMessage();
            msg.setReceiverId(receiverId);
            msg.setMsgType("1");
            msg.setTitle(title);
            msg.setContent(content);
            msg.setBusinessType(AemGradeReviewServiceImpl.BUSINESS_TYPE);
            msg.setBusinessId(reviewId);
            msg.setCreateBy(SecurityUtils.getUsername());
            eventPublisher.publishEvent(new MessagePushedEvent(msg));
        }
        catch (Exception e)
        {
            log.error("成绩变更待办推送失败（reviewId={}）：{}", reviewId, e.getMessage());
        }
    }

    /** 向申请人推送审批结果消息；通过时同步通知学生 */
    static void notifyResult(SysUserServiceImpl sysUserService, ApplicationEventPublisher eventPublisher,
            AemGradeReviewMapper reviewMapper, AemGradeReview review, String title, String content,
            boolean alsoNotifyStudent)
    {
        try
        {
            Long receiverId = resolveUserId(sysUserService, review.getCreateBy());
            if (receiverId != null)
            {
                SysMessage msg = new SysMessage();
                msg.setReceiverId(receiverId);
                msg.setMsgType("1");
                msg.setTitle(title);
                msg.setContent(content);
                msg.setBusinessType(AemGradeReviewServiceImpl.BUSINESS_TYPE);
                msg.setBusinessId(review.getReviewId());
                msg.setCreateBy(SecurityUtils.getUsername());
                eventPublisher.publishEvent(new MessagePushedEvent(msg));
            }
        }
        catch (Exception e)
        {
            log.error("成绩变更结果消息推送失败（reviewId={}）", review.getReviewId(), e);
        }
        if (alsoNotifyStudent && review.getStudentId() != null)
        {
            try
            {
                Long studentUserId = reviewMapper.selectStudentUserId(review.getStudentId());
                if (studentUserId == null)
                {
                    return;
                }
                SysMessage msg = new SysMessage();
                msg.setReceiverId(studentUserId);
                msg.setMsgType("0");
                msg.setTitle("成绩变更通知");
                msg.setContent("您的课程（ID=" + review.getCourseId() + "）成绩已变更为 "
                        + review.getNewScore() + " 分（原 " + review.getOriginalScore() + " 分）。" + title + "。");
                msg.setBusinessType(AemGradeReviewServiceImpl.BUSINESS_TYPE);
                msg.setBusinessId(review.getReviewId());
                msg.setCreateBy(SecurityUtils.getUsername());
                eventPublisher.publishEvent(new MessagePushedEvent(msg));
            }
            catch (Exception e)
            {
                log.error("成绩变更学生通知失败（reviewId={}）", review.getReviewId(), e);
            }
        }
    }

    /** 办结该申请相关的未办待办 */
    static void completeTodos(SysTodoServiceImpl sysTodoService, Long reviewId)
    {
        try
        {
            SysTodo query = new SysTodo();
            query.setBusinessType(AemGradeReviewServiceImpl.BUSINESS_TYPE);
            query.setStatus("0");
            java.util.List<SysTodo> todos = sysTodoService.selectTodoList(query);
            if (todos != null)
            {
                for (SysTodo t : todos)
                {
                    if (reviewId.equals(t.getBusinessId()))
                    {
                        sysTodoService.completeTodo(t.getTodoId(), t.getReceiverId());
                    }
                }
            }
        }
        catch (Exception e)
        {
            log.error("办结成绩变更待办失败（reviewId={}）", reviewId, e);
        }
    }

    private static Long resolveUserId(SysUserServiceImpl sysUserService, String userName)
    {
        if (StringUtils.isEmpty(userName))
        {
            return null;
        }
        try
        {
            com.yu.common.core.domain.entity.SysUser user = sysUserService.selectUserByUserName(userName);
            return user != null ? user.getUserId() : null;
        }
        catch (Exception e)
        {
            log.warn("解析用户[{}]失败：{}", userName, e.getMessage());
            return null;
        }
    }
}
