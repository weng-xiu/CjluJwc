package com.yu.framework.manager;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import com.yu.common.utils.spring.SpringUtils;

/**
 * 停机管理器测试（G5 覆盖率爬坡 · V8.15 · yu-framework）。
 *
 * <p>应用退出时必须关闭后台审计/批处理线程池，否则任务被硬杀会丢日志。锁定：① 停机调用异步池 shutdown；
 * ② 关闭本身抛异常时被吞掉，不阻断应用退出流程。</p>
 *
 * @author G5
 */
class ShutdownManagerTest
{
    private MockedStatic<SpringUtils> spring;

    private MockedStatic<AsyncManager> async;

    private AsyncManager asyncManager;

    @BeforeEach
    void setUp()
    {
        spring = mockStatic(SpringUtils.class);
        spring.when(() -> SpringUtils.getBean("asyncLogExecutor")).thenReturn(mock(ThreadPoolTaskExecutor.class));
        async = mockStatic(AsyncManager.class);
        asyncManager = mock(AsyncManager.class);
        async.when(AsyncManager::me).thenReturn(asyncManager);
    }

    @AfterEach
    void tearDown()
    {
        async.close();
        spring.close();
    }

    @Test
    @DisplayName("停机时关闭后台异步线程池")
    void destroyShutsDownAsyncManager()
    {
        new ShutdownManager().destroy();

        verify(asyncManager).shutdown();
    }

    @Test
    @DisplayName("关闭线程池抛异常时被吞掉，不影响应用退出")
    void destroySwallowsShutdownFailure()
    {
        doThrow(new IllegalStateException("shutdown failed")).when(asyncManager).shutdown();

        new ShutdownManager().destroy();

        verify(asyncManager).shutdown();
    }
}
