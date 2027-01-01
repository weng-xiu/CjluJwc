package com.yu.oa.workflow.service.impl;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;

import org.flowable.engine.TaskService;
import org.flowable.task.api.Task;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;

import com.yu.common.core.domain.entity.SysUser;
import com.yu.system.domain.SysMessage;
import com.yu.system.domain.SysTodo;
import com.yu.system.facade.SystemCollaborationFacade;
import com.yu.system.notify.MessagePushedEvent;
import com.yu.system.notify.TodoPushedEvent;

/**
 * 协同通知、待办办结、模式名称与昵称解析测试（纯 Mockito，不连 Flowable 与数据库）。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OaCountersignNotifySupportTest
{
    @Mock
    private TaskService taskService;

    @Mock
    private SystemCollaborationFacade sysUserService;

    @Mock
    private SystemCollaborationFacade sysTodoService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private static SysUser user(Long id, String nickName)
    {
        SysUser u = new SysUser();
        u.setUserId(id);
        u.setUserName("u" + id);
        u.setNickName(nickName);
        return u;
    }

    @Test
    @DisplayName("addTaskComment：按任务与流程实例写入意见留痕，异常被吞掉不外溢")
    void addTaskCommentDelegatesAndSwallowsFailure()
    {
        Task task = mock(Task.class);
        when(task.getId()).thenReturn("t-1");
        when(task.getProcessInstanceId()).thenReturn("p-1");

        OaCountersignNotifySupport.addTaskComment(taskService, task, "同意");
        verify(taskService).addComment("t-1", "p-1", "同意");

        doThrow(new RuntimeException("Flowable down")).when(taskService).addComment(anyString(), anyString(), anyString());
        assertDoesNotThrow(() -> OaCountersignNotifySupport.addTaskCommentById(taskService, "t-1", "p-1", "同意"));
    }

    @Test
    @DisplayName("notify：接收人不存在时直接返回，不发布任何事件")
    void notifySkipsWhenReceiverMissing()
    {
        when(sysUserService.selectUserByUserName("ghost")).thenReturn(null);

        OaCountersignNotifySupport.notify(sysUserService, sysTodoService, eventPublisher, "ghost", "标题", "内容", 1L, true);

        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    @DisplayName("notify：withTodo=true 同时发布待办与消息事件，并填充协同业务类型")
    void notifyPublishesTodoAndMessage()
    {
        when(sysUserService.selectUserByUserName("li4")).thenReturn(user(9L, "李四"));

        OaCountersignNotifySupport.notify(sysUserService, sysTodoService, eventPublisher, "li4", "前加签", "请处理", 66L, true);

        ArgumentCaptor<TodoPushedEvent> todoCap = ArgumentCaptor.forClass(TodoPushedEvent.class);
        verify(eventPublisher).publishEvent(todoCap.capture());
        SysTodo todo = todoCap.getValue().getTodo();
        assertEquals(9L, todo.getReceiverId());
        assertEquals("1", todo.getTodoType());
        assertEquals("前加签", todo.getTitle());
        assertEquals("workflowCoSign", todo.getBusinessType());
        assertEquals(66L, todo.getBusinessId());
        assertEquals("system", todo.getCreateBy());

        ArgumentCaptor<MessagePushedEvent> msgCap = ArgumentCaptor.forClass(MessagePushedEvent.class);
        verify(eventPublisher).publishEvent(msgCap.capture());
        SysMessage msg = msgCap.getValue().getMessage();
        assertEquals(9L, msg.getReceiverId());
        assertEquals("1", msg.getMsgType());
        assertEquals("请处理", msg.getContent());
        assertEquals("workflowCoSign", msg.getBusinessType());
        assertEquals(66L, msg.getBusinessId());
        assertEquals("system", msg.getCreateBy());
    }

    @Test
    @DisplayName("notify：withTodo=false 只发消息事件；通道异常被捕获不外溢")
    void notifyWithoutTodoAndSwallowsFailure()
    {
        when(sysUserService.selectUserByUserName("li4")).thenReturn(user(9L, "李四"));

        OaCountersignNotifySupport.notify(sysUserService, sysTodoService, eventPublisher, "li4", "标题", "内容", 1L, false);
        verify(eventPublisher, never()).publishEvent(any(TodoPushedEvent.class));
        verify(eventPublisher).publishEvent(any(MessagePushedEvent.class));

        doThrow(new RuntimeException("event bus down")).when(eventPublisher).publishEvent(any());
        assertDoesNotThrow(() -> OaCountersignNotifySupport.notify(sysUserService, sysTodoService, eventPublisher,
                "li4", "标题", "内容", 1L, true));

        when(sysUserService.selectUserByUserName("boom")).thenThrow(new RuntimeException("user service down"));
        assertDoesNotThrow(() -> OaCountersignNotifySupport.notify(sysUserService, sysTodoService, eventPublisher,
                "boom", "标题", "内容", 1L, true));
    }

    @Test
    @DisplayName("closeTodo：接收人或业务ID为空时直接返回，不查询待办")
    void closeTodoSkipsWhenReceiverOrBusinessMissing()
    {
        when(sysUserService.selectUserByUserName("ghost")).thenReturn(null);
        OaCountersignNotifySupport.closeTodo(sysUserService, sysTodoService, "ghost", 1L);
        verify(sysTodoService, never()).selectTodoList(any());

        when(sysUserService.selectUserByUserName("li4")).thenReturn(user(9L, "李四"));
        OaCountersignNotifySupport.closeTodo(sysUserService, sysTodoService, "li4", null);
        verify(sysTodoService, never()).selectTodoList(any());
    }

    @Test
    @DisplayName("closeTodo：只办结业务ID匹配的待办，非匹配项保持原样")
    void closeTodoCompletesMatchingTodoOnly()
    {
        when(sysUserService.selectUserByUserName("li4")).thenReturn(user(9L, "李四"));
        SysTodo match = new SysTodo();
        match.setTodoId(701L);
        match.setBusinessId(66L);
        SysTodo other = new SysTodo();
        other.setTodoId(702L);
        other.setBusinessId(99L);
        when(sysTodoService.selectTodoList(any())).thenReturn(Arrays.asList(match, other));

        OaCountersignNotifySupport.closeTodo(sysUserService, sysTodoService, "li4", 66L);

        verify(sysTodoService).completeTodo(701L, 9L);
        verify(sysTodoService, never()).completeTodo(eq(702L), anyLong());
        ArgumentCaptor<SysTodo> queryCap = ArgumentCaptor.forClass(SysTodo.class);
        verify(sysTodoService).selectTodoList(queryCap.capture());
        assertEquals(9L, queryCap.getValue().getReceiverId());
        assertEquals("workflowCoSign", queryCap.getValue().getBusinessType());
        assertEquals("0", queryCap.getValue().getStatus());
    }

    @Test
    @DisplayName("closeTodo：查询或办结抛异常时仅告警，不影响主流程")
    void closeTodoSwallowsFailure()
    {
        when(sysUserService.selectUserByUserName("li4")).thenReturn(user(9L, "李四"));
        when(sysTodoService.selectTodoList(any())).thenThrow(new RuntimeException("db down"));

        assertDoesNotThrow(() -> OaCountersignNotifySupport.closeTodo(sysUserService, sysTodoService, "li4", 66L));
    }

    @Test
    @DisplayName("modeName：四种协同模式映射中文名，未知模式兜底为协同")
    void modeNameMapsAllModes()
    {
        assertEquals("前加签", OaCountersignNotifySupport.modeName(OaCountersignServiceImpl.MODE_PRE_SIGN));
        assertEquals("后加签", OaCountersignNotifySupport.modeName(OaCountersignServiceImpl.MODE_POST_SIGN));
        assertEquals("会签", OaCountersignNotifySupport.modeName(OaCountersignServiceImpl.MODE_COUNTER_SIGN));
        assertEquals("委托", OaCountersignNotifySupport.modeName(OaCountersignServiceImpl.MODE_DELEGATE));
        assertEquals("协同", OaCountersignNotifySupport.modeName("9"));
        assertEquals("协同", OaCountersignNotifySupport.modeName(null));
    }

    @Test
    @DisplayName("resolveNickName：用户为空回退登录名，昵称为空也回退登录名")
    void resolveNickNameFallsBackToUserName()
    {
        when(sysUserService.selectUserByUserName("ghost")).thenReturn(null);
        assertEquals("ghost", OaCountersignNotifySupport.resolveNickName(sysUserService, "ghost"));

        when(sysUserService.selectUserByUserName("nonick")).thenReturn(user(3L, null));
        assertEquals("nonick", OaCountersignNotifySupport.resolveNickName(sysUserService, "nonick"));

        when(sysUserService.selectUserByUserName("li4")).thenReturn(user(9L, "李四"));
        assertEquals("李四", OaCountersignNotifySupport.resolveNickName(sysUserService, "li4"));
    }
}
