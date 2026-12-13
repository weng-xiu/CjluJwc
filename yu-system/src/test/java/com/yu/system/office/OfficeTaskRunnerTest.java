package com.yu.system.office;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executor;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import com.alibaba.fastjson2.JSON;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.office.OfficeTask;
import com.yu.common.office.OfficeTaskContext;
import com.yu.common.office.OfficeTaskHandler;
import com.yu.common.office.OfficeTaskHandlerRegistry;
import com.yu.common.office.OfficeTaskPrincipal;
import com.yu.common.office.OfficeTaskResult;
import com.yu.common.office.OfficeTaskStore;
import com.yu.common.utils.security.SecurityUtils;

/**
 * 异步任务执行器测试：条件抢占、安全上下文还原、进度与失败终态。
 */
@ExtendWith(MockitoExtension.class)
class OfficeTaskRunnerTest
{
    @Mock
    private OfficeTaskStore officeTaskStore;

    @Mock
    private OfficeTaskHandlerRegistry officeTaskHandlerRegistry;

    @Mock
    private Executor exportTaskExecutor;

    @Mock
    private Executor aiTaskExecutor;

    @InjectMocks
    private OfficeTaskRunner runner;

    @BeforeEach
    void setUp()
    {
        ReflectionTestUtils.setField(runner, "dispatchBatchSize", 5);
        ReflectionTestUtils.setField(runner, "cleanupBatchSize", 3);
    }

    @AfterEach
    void tearDown()
    {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("抢占成功后恢复身份、写进度和成功终态，并还原原线程上下文")
    void execute_successRestoresSecurityContext() throws Exception
    {
        OfficeTask task = task(1L);
        OfficeTaskHandler handler = mock(OfficeTaskHandler.class);
        OfficeTaskResult result = OfficeTaskResult.message("{\"processed\":2}", 2, 2);
        SecurityContext previous = SecurityContextHolder.createEmptyContext();
        previous.setAuthentication(new UsernamePasswordAuthenticationToken("previous", null));
        SecurityContextHolder.setContext(previous);

        when(officeTaskStore.findById(1L)).thenReturn(task);
        when(officeTaskStore.markRunning(eq(1L), any(Date.class))).thenReturn(true);
        when(officeTaskHandlerRegistry.require("grade-import")).thenReturn(handler);
        when(handler.execute(any(OfficeTaskContext.class))).thenAnswer(invocation ->
        {
            OfficeTaskContext context = invocation.getArgument(0);
            assertEquals(1L, context.getTaskId());
            assertEquals("grade-record", context.getBizKey());
            assertEquals("tester", SecurityUtils.getUsername());
            context.updateProgress(1, 2);
            return result;
        });
        when(officeTaskStore.complete(eq(1L), eq(result), any(Date.class))).thenReturn(1);

        runner.execute(1L);

        verify(officeTaskStore).updateProgress(1L, 1, 2);
        verify(officeTaskStore).complete(eq(1L), eq(result), any(Date.class));
        assertSame(previous, SecurityContextHolder.getContext());
    }

    @Test
    @DisplayName("状态抢占失败时不再执行处理器")
    void execute_alreadyClaimedSkipsHandler()
    {
        when(officeTaskStore.findById(1L)).thenReturn(task(1L));
        when(officeTaskStore.markRunning(eq(1L), any(Date.class))).thenReturn(false);

        runner.execute(1L);

        verifyNoInteractions(officeTaskHandlerRegistry);
    }

    @Test
    @DisplayName("业务异常写失败终态并截断错误，最后还原线程上下文")
    void execute_failureWritesTerminalAndRestoresContext() throws Exception
    {
        OfficeTask task = task(1L);
        OfficeTaskHandler handler = mock(OfficeTaskHandler.class);
        SecurityContext previous = SecurityContextHolder.createEmptyContext();
        SecurityContextHolder.setContext(previous);
        String message = "x".repeat(1200);

        when(officeTaskStore.findById(1L)).thenReturn(task);
        when(officeTaskStore.markRunning(eq(1L), any(Date.class))).thenReturn(true);
        when(officeTaskHandlerRegistry.require("grade-import")).thenReturn(handler);
        when(handler.execute(any(OfficeTaskContext.class))).thenThrow(new IllegalStateException(message));
        when(officeTaskStore.fail(eq(1L), any(String.class), any(Date.class))).thenReturn(1);

        runner.execute(1L);

        ArgumentCaptor<String> error = ArgumentCaptor.forClass(String.class);
        verify(officeTaskStore).fail(eq(1L), error.capture(), any(Date.class));
        assertEquals(1000, error.getValue().length());
        assertSame(previous, SecurityContextHolder.getContext());
    }

    @Test
    @DisplayName("身份快照缺失时任务收敛失败，不泄露堆栈给前端")
    void execute_missingPrincipalFailsTask()
    {
        OfficeTask task = task(1L);
        task.setPrincipalJson(null);
        when(officeTaskStore.findById(1L)).thenReturn(task);
        when(officeTaskStore.markRunning(eq(1L), any(Date.class))).thenReturn(true);
        when(officeTaskStore.fail(eq(1L), eq("异步任务身份快照缺失"), any(Date.class))).thenReturn(1);

        runner.execute(1L);

        verify(officeTaskStore).fail(eq(1L), eq("异步任务身份快照缺失"), any(Date.class));
        verifyNoInteractions(officeTaskHandlerRegistry);
    }

    @Test
    @DisplayName("非法进度不会被 Store 接收，任务转失败")
    void execute_invalidProgressFailsTask() throws Exception
    {
        OfficeTaskHandler handler = mock(OfficeTaskHandler.class);
        when(officeTaskStore.findById(1L)).thenReturn(task(1L));
        when(officeTaskStore.markRunning(eq(1L), any(Date.class))).thenReturn(true);
        when(officeTaskHandlerRegistry.require("grade-import")).thenReturn(handler);
        when(handler.execute(any(OfficeTaskContext.class))).thenAnswer(invocation ->
        {
            OfficeTaskContext context = invocation.getArgument(0);
            context.updateProgress(2, 1);
            return OfficeTaskResult.message("{}", 0, 0);
        });
        when(officeTaskStore.fail(eq(1L), eq("异步任务进度不合法"), any(Date.class))).thenReturn(1);

        runner.execute(1L);

        verify(officeTaskStore).fail(eq(1L), eq("异步任务进度不合法"), any(Date.class));
    }

    @Test
    @DisplayName("正常提交按 Handler 路由到 AI 池，不占用导出池")
    void executeAsync_routesAiTaskToAiExecutor()
    {
        when(officeTaskHandlerRegistry.executor("ai-chat")).thenReturn(OfficeTaskHandler.EXECUTOR_AI);

        runner.executeAsync(7L, "ai-chat");

        verify(aiTaskExecutor).execute(any(Runnable.class));
        verifyNoInteractions(exportTaskExecutor);
    }

    @Test
    @DisplayName("Quartz 重派读取持久化类型后仍路由到 AI 池")
    void dispatchPending_routesRecoveredAiTaskToAiExecutor()
    {
        OfficeTask task = task(7L);
        task.setTaskType("ai-chat");
        when(officeTaskStore.findPendingBefore(any(Date.class), eq(5))).thenReturn(List.of(7L));
        when(officeTaskStore.findById(7L)).thenReturn(task);
        when(officeTaskHandlerRegistry.executor("ai-chat")).thenReturn(OfficeTaskHandler.EXECUTOR_AI);

        runner.dispatchPending();

        verify(aiTaskExecutor).execute(any(Runnable.class));
        verifyNoInteractions(exportTaskExecutor);
    }

    @Test
    @DisplayName("未知执行池配置直接失败，不静默回落到导出池")
    void executeAsync_rejectsUnknownExecutor()
    {
        when(officeTaskHandlerRegistry.executor("ai-chat")).thenReturn("unknown");

        assertThrows(IllegalStateException.class, () -> runner.executeAsync(7L, "ai-chat"));
        verifyNoInteractions(exportTaskExecutor, aiTaskExecutor);
    }

    @Test
    @DisplayName("维护入口按超时收敛、重派、清理顺序执行")
    void maintain_recoversDispatchesAndCleans()
    {
        when(officeTaskStore.findPendingBefore(any(Date.class), eq(5))).thenReturn(List.of(2L));
        when(officeTaskStore.deleteExpired(any(Date.class), eq(3))).thenReturn(0);

        runner.maintain();

        InOrder order = inOrder(officeTaskStore);
        order.verify(officeTaskStore).failStalePending(any(Date.class), any(String.class), any(Date.class));
        order.verify(officeTaskStore).failStaleRunning(any(Date.class), any(String.class), any(Date.class));
        order.verify(officeTaskStore).findPendingBefore(any(Date.class), eq(5));
        order.verify(officeTaskStore).deleteExpired(any(Date.class), eq(3));
        verify(exportTaskExecutor).execute(any(Runnable.class));
    }

    @Test
    @DisplayName("未知任务类型在启动期配置错误之外仍能收敛为失败")
    void execute_unknownHandlerFailsTask()
    {
        when(officeTaskStore.findById(1L)).thenReturn(task(1L));
        when(officeTaskStore.markRunning(eq(1L), any(Date.class))).thenReturn(true);
        when(officeTaskHandlerRegistry.require("grade-import"))
                .thenThrow(new IllegalArgumentException("未注册的异步 Office 任务类型：grade-import"));
        when(officeTaskStore.fail(eq(1L), any(String.class), any(Date.class))).thenReturn(1);

        assertDoesNotThrow(() -> runner.execute(1L));
        verify(officeTaskStore).fail(eq(1L), eq("未注册的异步 Office 任务类型：grade-import"), any(Date.class));
    }

    private OfficeTask task(Long taskId)
    {
        SysUser user = new SysUser();
        user.setUserId(1L);
        user.setDeptId(10L);
        user.setUserName("tester");
        user.setRoles(List.of());
        LoginUser loginUser = new LoginUser(1L, 10L, user, Set.of());
        OfficeTaskPrincipal principal = OfficeTaskPrincipal.capture(loginUser);
        OfficeTask task = new OfficeTask();
        task.setTaskId(taskId);
        task.setTaskType("grade-import");
        task.setBizKey("grade-record");
        task.setInputFileName("grades.xlsx");
        task.setPrincipalJson(JSON.toJSONString(principal));
        return task;
    }

    private void assertDoesNotThrow(Runnable action)
    {
        try
        {
            action.run();
        }
        catch (Exception e)
        {
            throw new AssertionError(e);
        }
    }
}
