package com.yu.web.core.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.quartz.JobListener;
import org.springframework.scheduling.quartz.SchedulerFactoryBean;

import com.yu.common.enums.DataSourceType;
import com.yu.framework.datasource.DynamicDataSourceContextHolder;

/**
 * A-2 运行期隔离：Quartz 任务连接池切换测试。
 *
 * @author cjlu
 */
class QuartzBatchDataSourceConfigTest
{
    private final QuartzBatchDataSourceConfig.BatchDataSourceJobListener listener =
            new QuartzBatchDataSourceConfig.BatchDataSourceJobListener();

    @AfterEach
    void clearContext()
    {
        DynamicDataSourceContextHolder.clearDataSourceType();
    }

    @Test
    @DisplayName("Job 执行切到 batch 数据源，执行完恢复原上下文")
    void job_routesToBatchAndRestoresPrevious()
    {
        DynamicDataSourceContextHolder.setDataSourceType(DataSourceType.MASTER.name());

        listener.jobToBeExecuted(null);
        assertEquals(DataSourceType.BATCH.name(), DynamicDataSourceContextHolder.getDataSourceType());

        listener.jobWasExecuted(null, null);
        assertEquals(DataSourceType.MASTER.name(), DynamicDataSourceContextHolder.getDataSourceType());
    }

    @Test
    @DisplayName("Job 执行前无上下文，执行完清空而不是残留 batch")
    void job_clearsContextWhenNoPrevious()
    {
        listener.jobToBeExecuted(null);
        assertEquals(DataSourceType.BATCH.name(), DynamicDataSourceContextHolder.getDataSourceType());

        listener.jobWasExecuted(null, null);
        assertNull(DynamicDataSourceContextHolder.getDataSourceType());
    }

    @Test
    @DisplayName("Job 被否决时同样恢复上下文")
    void vetoedJob_restoresPrevious()
    {
        DynamicDataSourceContextHolder.setDataSourceType(DataSourceType.SLAVE.name());

        listener.jobToBeExecuted(null);
        listener.jobExecutionVetoed(null);

        assertEquals(DataSourceType.SLAVE.name(), DynamicDataSourceContextHolder.getDataSourceType());
    }

    @Test
    @DisplayName("Quartz 定制器注册批处理连接池监听器")
    void customizer_registersJobListener()
    {
        SchedulerFactoryBean factory = mock(SchedulerFactoryBean.class);

        new QuartzBatchDataSourceConfig().batchDataSourceSchedulerCustomizer().customize(factory);

        verify(factory).setGlobalJobListeners(any(JobListener[].class));
    }
}
