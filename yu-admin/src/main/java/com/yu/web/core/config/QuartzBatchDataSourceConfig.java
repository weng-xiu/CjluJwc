package com.yu.web.core.config;

import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.quartz.JobListener;
import org.springframework.boot.quartz.autoconfigure.SchedulerFactoryBeanCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.yu.common.enums.DataSourceType;
import com.yu.framework.datasource.DynamicDataSourceContextHolder;

/**
 * Quartz 后台任务连接池隔离（A-2 运行期隔离）。
 *
 * <p>定时任务在 Quartz 自有线程池中执行，本配置给每个 Job 线程切换 {@link DataSourceType#BATCH}
 * 连接池，避免定时任务与 Web 请求争抢主库连接；任务结束后恢复线程原上下文。</p>
 *
 * @author cjlu
 */
@Configuration
public class QuartzBatchDataSourceConfig
{
    @Bean
    public SchedulerFactoryBeanCustomizer batchDataSourceSchedulerCustomizer()
    {
        return factory -> factory.setGlobalJobListeners(new BatchDataSourceJobListener());
    }

    /**
     * Job 执行前后切换/恢复批处理连接池。prevContext 用 ThreadLocal 保存，Quartz 可并发执行多个 Job。
     */
    static class BatchDataSourceJobListener implements JobListener
    {
        private static final ThreadLocal<String> PREVIOUS_CONTEXT = new ThreadLocal<>();

        @Override
        public String getName()
        {
            return "batchDataSourceJobListener";
        }

        @Override
        public void jobToBeExecuted(JobExecutionContext context)
        {
            PREVIOUS_CONTEXT.set(DynamicDataSourceContextHolder.getDataSourceType());
            DynamicDataSourceContextHolder.setDataSourceType(DataSourceType.BATCH.name());
        }

        @Override
        public void jobExecutionVetoed(JobExecutionContext context)
        {
            restore();
        }

        @Override
        public void jobWasExecuted(JobExecutionContext context, JobExecutionException jobException)
        {
            restore();
        }

        private static void restore()
        {
            String previous = PREVIOUS_CONTEXT.get();
            PREVIOUS_CONTEXT.remove();
            if (previous == null)
            {
                DynamicDataSourceContextHolder.clearDataSourceType();
            }
            else
            {
                DynamicDataSourceContextHolder.setDataSourceType(previous);
            }
        }
    }
}
