package com.yu.quartz.util;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.quartz.JobExecutionContext;

import com.yu.quartz.domain.SysJob;

/**
 * Quartz 任务入口子类测试（G5 覆盖率爬坡 · V6.39 · yu-quartz）。
 *
 * <p>两个入口子类的唯一职责是把任务交给 JobInvokeUtil，此处锁定委派契约，避免后续把并发语义
 * 误改成执行逻辑。</p>
 *
 * @author G5
 */
class QuartzExecutionTest
{
    @Test
    @DisplayName("允许并发入口委派 JobInvokeUtil")
    void concurrentEntryDelegates() throws Exception
    {
        SysJob job = new SysJob();
        JobExecutionContext context = mock(JobExecutionContext.class);
        try (MockedStatic<JobInvokeUtil> invoke = mockStatic(JobInvokeUtil.class))
        {
            new QuartzJobExecution().doExecute(context, job);

            invoke.verify(() -> JobInvokeUtil.invokeMethod(job));
        }
    }

    @Test
    @DisplayName("禁止并发入口委派 JobInvokeUtil")
    void disallowConcurrentEntryDelegates() throws Exception
    {
        SysJob job = new SysJob();
        JobExecutionContext context = mock(JobExecutionContext.class);
        try (MockedStatic<JobInvokeUtil> invoke = mockStatic(JobInvokeUtil.class))
        {
            new QuartzDisallowConcurrentExecution().doExecute(context, job);

            invoke.verify(() -> JobInvokeUtil.invokeMethod(job));
        }
    }
}
