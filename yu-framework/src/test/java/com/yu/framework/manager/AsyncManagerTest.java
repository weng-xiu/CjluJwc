package com.yu.framework.manager;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;

import java.util.TimerTask;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.common.utils.spring.SpringUtils;

/**
 * 异步任务管理器测试（G5 覆盖率爬坡 · V8.16 · yu-framework）。
 *
 * <p>锁定审计任务必须投递到独立审计池、停机时关闭同一个池，避免任务落到无界池或停机排空失败。</p>
 *
 * @author G5
 */
class AsyncManagerTest
{
    private MockedStatic<SpringUtils> spring;

    private ThreadPoolTaskExecutor executor;

    @BeforeEach
    void setUp()
    {
        executor = mock(ThreadPoolTaskExecutor.class);
        spring = mockStatic(SpringUtils.class);
        spring.when(() -> SpringUtils.getBean("asyncLogExecutor")).thenReturn(executor);
    }

    @AfterEach
    void tearDown()
    {
        spring.close();
    }

    @Test
    @DisplayName("执行任务投递到审计专用池")
    void executeDelegatesToAsyncLogExecutor()
    {
        AsyncManager manager = AsyncManager.me();
        ReflectionTestUtils.setField(manager, "executor", executor);
        TimerTask task = new TimerTask()
        {
            @Override
            public void run()
            {
            }
        };

        manager.execute(task);

        verify(executor).execute(task);
    }

    @Test
    @DisplayName("停机关闭审计专用池")
    void shutdownDelegatesToExecutorShutdown()
    {
        AsyncManager manager = AsyncManager.me();
        ReflectionTestUtils.setField(manager, "executor", executor);

        manager.shutdown();

        verify(executor).shutdown();
    }
}
