package com.yu.aem.service.impl;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;

import com.yu.aem.domain.AemGradeReview;
import com.yu.aem.mapper.AemGradeReviewMapper;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.system.domain.SysMessage;
import com.yu.system.domain.SysTodo;
import com.yu.system.facade.SystemCollaborationFacade;
import com.yu.system.notify.MessagePushedEvent;
import com.yu.system.notify.TodoPushedEvent;

/**
 * 成绩复核通知与待办支撑逻辑测试：待办/消息推送、申请人及学生通知、待办办结与异常容错。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AemGradeReviewNotifySupportTest
{
    private static final Long REVIEW_ID = 300L;

    @Mock
    private SystemCollaborationFacade sysUserService;

    @Mock
    private SystemCollaborationFacade sysTodoService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private AemGradeReviewMapper reviewMapper;

    private MockedStatic<SecurityUtils> security;

    @BeforeEach
    void setUp()
    {
        security = mockStatic(SecurityUtils.class);
        security.when(SecurityUtils::getUsername).thenReturn("tester");
    }

    @AfterEach
    void tearDown()
    {
        security.close();
    }

    private static SysUser user(Long id)
    {
        SysUser u = new SysUser();
        u.setUserId(id);
        u.setUserName("u" + id);
        return u;
    }

    private static AemGradeReview review(String createBy, Long studentId)
    {
        AemGradeReview r = new AemGradeReview();
        r.setReviewId(REVIEW_ID);
        r.setCreateBy(createBy);
        r.setStudentId(studentId);
        r.setCourseId(600L);
        r.setOriginalScore(70.5);
        r.setNewScore(88.0);
        return r;
    }

    // ------------------------------------------------------------ notifyTodo

    @Test
    @DisplayName("notifyTodo：接收人不存在或用户名为空时不发任何事件")
    void notifyTodoSkipsWhenReceiverMissing()
    {
        when(sysUserService.selectUserByUserName("ghost")).thenReturn(null);
        AemGradeReviewNotifySupport.notifyTodo(sysUserService, eventPublisher, "ghost", REVIEW_ID, "标题", "内容");
        AemGradeReviewNotifySupport.notifyTodo(sysUserService, eventPublisher, "", REVIEW_ID, "标题", "内容");

        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    @DisplayName("notifyTodo：解析到审批人后同时推送待办与消息，业务类型为成绩复核")
    void notifyTodoPublishesTodoAndMessage()
    {
        when(sysUserService.selectUserByUserName("approver")).thenReturn(user(9L));

        AemGradeReviewNotifySupport.notifyTodo(sysUserService, eventPublisher, "approver", REVIEW_ID, "待审批", "请处理");

        ArgumentCaptor<TodoPushedEvent> todoCap = ArgumentCaptor.forClass(TodoPushedEvent.class);
        verify(eventPublisher).publishEvent(todoCap.capture());
        SysTodo todo = todoCap.getValue().getTodo();
        assertEquals(9L, todo.getReceiverId());
        assertEquals("1", todo.getTodoType());
        assertEquals("待审批", todo.getTitle());
        assertEquals("gradeReview", todo.getBusinessType());
        assertEquals(REVIEW_ID, todo.getBusinessId());
        assertEquals("tester", todo.getCreateBy());

        ArgumentCaptor<MessagePushedEvent> msgCap = ArgumentCaptor.forClass(MessagePushedEvent.class);
        verify(eventPublisher).publishEvent(msgCap.capture());
        SysMessage msg = msgCap.getValue().getMessage();
        assertEquals(9L, msg.getReceiverId());
        assertEquals("1", msg.getMsgType());
        assertEquals("请处理", msg.getContent());
        assertEquals("gradeReview", msg.getBusinessType());
        assertEquals(REVIEW_ID, msg.getBusinessId());
    }

    @Test
    @DisplayName("notifyTodo：用户查询或事件总线异常均被捕获不外溢")
    void notifyTodoSwallowsFailures()
    {
        when(sysUserService.selectUserByUserName("boom")).thenThrow(new RuntimeException("user service down"));
        assertDoesNotThrow(() -> AemGradeReviewNotifySupport.notifyTodo(sysUserService, eventPublisher, "boom",
                REVIEW_ID, "标题", "内容"));

        when(sysUserService.selectUserByUserName("approver")).thenReturn(user(9L));
        doThrow(new RuntimeException("event bus down")).when(eventPublisher).publishEvent(any());
        assertDoesNotThrow(() -> AemGradeReviewNotifySupport.notifyTodo(sysUserService, eventPublisher, "approver",
                REVIEW_ID, "标题", "内容"));
    }

    // ------------------------------------------------------------ notifyResult

    @Test
    @DisplayName("notifyResult：申请人不存在或成功用户为空时静默返回")
    void notifyResultSkipsApplicantWhenMissing()
    {
        AemGradeReview noCreator = review(null, null);
        AemGradeReviewNotifySupport.notifyResult(sysUserService, eventPublisher, reviewMapper, noCreator, "驳回", "原因",
                false);

        AemGradeReview unknown = review("ghost", null);
        when(sysUserService.selectUserByUserName("ghost")).thenReturn(null);
        AemGradeReviewNotifySupport.notifyResult(sysUserService, eventPublisher, reviewMapper, unknown, "驳回", "原因",
                false);

        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    @DisplayName("notifyResult：仅通知申请人，不通知学生")
    void notifyResultNotifiesApplicantOnly()
    {
        when(sysUserService.selectUserByUserName("applicant")).thenReturn(user(11L));
        AemGradeReview r = review("applicant", 500L);

        AemGradeReviewNotifySupport.notifyResult(sysUserService, eventPublisher, reviewMapper, r, "已驳回", "理由",
                false);

        ArgumentCaptor<MessagePushedEvent> cap = ArgumentCaptor.forClass(MessagePushedEvent.class);
        verify(eventPublisher).publishEvent(cap.capture());
        SysMessage msg = cap.getValue().getMessage();
        assertEquals(11L, msg.getReceiverId());
        assertEquals("1", msg.getMsgType());
        assertEquals("已驳回", msg.getTitle());
        assertEquals("理由", msg.getContent());
        assertEquals(REVIEW_ID, msg.getBusinessId());
    }

    @Test
    @DisplayName("notifyResult：学生用户不存在时不发学生通知")
    void notifyResultSkipsStudentWhenNoUserMapping()
    {
        when(sysUserService.selectUserByUserName("applicant")).thenReturn(user(11L));
        when(reviewMapper.selectStudentUserId(500L)).thenReturn(null);
        AemGradeReview r = review("applicant", 500L);

        AemGradeReviewNotifySupport.notifyResult(sysUserService, eventPublisher, reviewMapper, r, "已通过", "理由", true);

        verify(eventPublisher, times(1)).publishEvent(any(MessagePushedEvent.class));
    }

    @Test
    @DisplayName("notifyResult：通过且学生存在用户时同时通知学生（含课程与分数变更内容）")
    void notifyResultAlsoNotifiesStudent()
    {
        when(sysUserService.selectUserByUserName("applicant")).thenReturn(user(11L));
        when(reviewMapper.selectStudentUserId(500L)).thenReturn(22L);
        AemGradeReview r = review("applicant", 500L);

        AemGradeReviewNotifySupport.notifyResult(sysUserService, eventPublisher, reviewMapper, r, "已通过", "理由", true);

        ArgumentCaptor<MessagePushedEvent> cap = ArgumentCaptor.forClass(MessagePushedEvent.class);
        verify(eventPublisher, times(2)).publishEvent(cap.capture());
        SysMessage studentMsg = cap.getAllValues().get(1).getMessage();
        assertEquals(22L, studentMsg.getReceiverId());
        assertEquals("0", studentMsg.getMsgType());
        assertEquals("成绩变更通知", studentMsg.getTitle());
        assertTrue(studentMsg.getContent().contains("ID=600"));
        assertTrue(studentMsg.getContent().contains("88.0"));
        assertTrue(studentMsg.getContent().contains("70.5"));
        assertTrue(studentMsg.getContent().contains("已通过"));
        assertEquals(REVIEW_ID, studentMsg.getBusinessId());
    }

    @Test
    @DisplayName("notifyResult：学生ID为空跳过学生通知；用户服务与Mapper异常均被捕获")
    void notifyResultHandlesMissingStudentAndSwallowsFailures()
    {
        when(sysUserService.selectUserByUserName("applicant")).thenReturn(user(11L));
        AemGradeReview noStudent = review("applicant", null);
        AemGradeReviewNotifySupport.notifyResult(sysUserService, eventPublisher, reviewMapper, noStudent, "已通过", "理由",
                true);
        verify(reviewMapper, never()).selectStudentUserId(null);

        when(reviewMapper.selectStudentUserId(500L)).thenThrow(new RuntimeException("mapper down"));
        AemGradeReview r = review("applicant", 500L);
        assertDoesNotThrow(() -> AemGradeReviewNotifySupport.notifyResult(sysUserService, eventPublisher, reviewMapper,
                r, "已通过", "理由", true));

        when(sysUserService.selectUserByUserName("boom")).thenThrow(new RuntimeException("user service down"));
        AemGradeReview badApplicant = review("boom", null);
        assertDoesNotThrow(() -> AemGradeReviewNotifySupport.notifyResult(sysUserService, eventPublisher, reviewMapper,
                badApplicant, "已通过", "理由", false));
    }

    // ------------------------------------------------------------ completeTodos

    @Test
    @DisplayName("completeTodos：待办列表为空时不报错；只办结业务ID匹配的待办")
    void completeTodosCompletesMatchingOnly()
    {
        when(sysTodoService.selectTodoList(any())).thenReturn(null);
        assertDoesNotThrow(() -> AemGradeReviewNotifySupport.completeTodos(sysTodoService, REVIEW_ID));

        SysTodo match = new SysTodo();
        match.setTodoId(801L);
        match.setReceiverId(9L);
        match.setBusinessId(REVIEW_ID);
        SysTodo other = new SysTodo();
        other.setTodoId(802L);
        other.setReceiverId(8L);
        other.setBusinessId(999L);
        when(sysTodoService.selectTodoList(any())).thenReturn(Arrays.asList(match, other));

        AemGradeReviewNotifySupport.completeTodos(sysTodoService, REVIEW_ID);

        verify(sysTodoService).completeTodo(801L, 9L);
        verify(sysTodoService, never()).completeTodo(eq(802L), anyLong());
        ArgumentCaptor<SysTodo> queryCap = ArgumentCaptor.forClass(SysTodo.class);
        verify(sysTodoService, times(2)).selectTodoList(queryCap.capture());
        assertEquals("gradeReview", queryCap.getValue().getBusinessType());
        assertEquals("0", queryCap.getValue().getStatus());
    }

    @Test
    @DisplayName("completeTodos：查询待办抛异常时仅记录错误，不外溢")
    void completeTodosSwallowsFailure()
    {
        when(sysTodoService.selectTodoList(any())).thenThrow(new RuntimeException("todo service down"));
        assertDoesNotThrow(() -> AemGradeReviewNotifySupport.completeTodos(sysTodoService, REVIEW_ID));
    }
}
