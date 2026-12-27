package com.yu.framework.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import com.yu.common.enums.DataSourceType;
import com.yu.common.utils.log.MdcUtils;
import com.yu.framework.datasource.DynamicDataSourceContextHolder;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

/**
 * 线程池拆池（T-6）的语义测试。
 *
 * <p>钉住四件事：① 队列真的有限（不能靠 1000 深队列掩盖积压）；
 * ② 长任务池队满即拒绝，不回落请求线程（否则"异步"会悄悄变"同步超时"）；
 * ③ 审计日志池队满时回压到提交线程，绝不丢弃；
 * ④ 拒绝次数被计数（这是运维判断"池到底够不够"的唯一依据），且 traceId 能跨线程传递。
 */
class ThreadPoolConfigTest
{
    private final List<ThreadPoolTaskExecutor> started = new ArrayList<>();

    @AfterEach
    void stopPools()
    {
        started.forEach(ThreadPoolTaskExecutor::shutdown);
        MDC.clear();
        DynamicDataSourceContextHolder.clearDataSourceType();
    }

    @Test
    @DisplayName("长任务池：并发+队列都占满后拒绝提交（不再有无界积压）")
    void lotteryPool_rejectsWhenSaturated() throws Exception
    {
        ThreadPoolConfig config = newConfig();
        ThreadPoolTaskExecutor executor = start(config.lotteryTaskExecutor());
        CountDownLatch release = new CountDownLatch(1);
        // 1 核心 + 8 队列 + 1 扩容 = 10 个任务可被接纳
        int accepted = 10;
        for (int i = 0; i < accepted; i++)
        {
            executor.execute(() -> awaitQuietly(release));
        }

        RejectedExecutionException ex = assertThrows(RejectedExecutionException.class,
                () -> executor.execute(() -> { }));
        release.countDown();
        // Spring 的 ThreadPoolTaskExecutor 会把拒绝包一层 TaskRejectedException，池名在 cause 里
        String reason = ex.getCause() == null ? ex.getMessage() : ex.getCause().getMessage();
        assertTrue(reason != null && reason.contains("lottery"), "异常需指明是哪个池拒绝的，实际=" + reason);
        assertEquals(1L, config.rejectedCount("lottery"), "拒绝次数必须被计数（T-6 告警口径）");
    }

    @Test
    @DisplayName("审计日志池：队满时回压到提交线程执行，不丢日志")
    void asyncLogPool_backpressuresInsteadOfDropping() throws Exception
    {
        ThreadPoolConfig config = newConfig();
        ThreadPoolTaskExecutor executor = start(config.asyncLogExecutor());
        CountDownLatch release = new CountDownLatch(1);
        // 4 核心 + 512 队列 + 4 扩容 = 520 个任务可被接纳，第 521 个触发回压
        for (int i = 0; i < 520; i++)
        {
            executor.execute(() -> awaitQuietly(release));
        }
        AtomicBoolean ranOnSubmittingThread = new AtomicBoolean(false);

        executor.execute(() -> ranOnSubmittingThread.set(true));
        release.countDown();

        assertTrue(ranOnSubmittingThread.get(), "队满时审计日志必须回压到提交线程执行，而不是被丢弃");
        assertEquals(1L, config.rejectedCount("async-log"), "回压同样要计数：它是池容量不足的信号");
    }

    @Test
    @DisplayName("traceId 跨线程传递：异步任务能看到提交线程的 traceId，执行完不残留")
    void mdcTraceIdPropagatesToWorkerThread() throws Exception
    {
        ThreadPoolConfig config = newConfig();
        ThreadPoolTaskExecutor executor = start(config.exportTaskExecutor());
        MdcUtils.put("trace-abc-123");
        AtomicReference<String> seen = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);

        executor.execute(() -> {
            seen.set(MDC.get(MdcUtils.TRACE_ID));
            done.countDown();
        });

        assertTrue(done.await(5, TimeUnit.SECONDS), "任务应在 5 秒内完成");
        assertEquals("trace-abc-123", seen.get(), "异步日志必须带得上 traceId，否则链路在池边界断开");
        // 线程复用不能串号：提交线程先清掉自己的 traceId，worker 线程也不应把上个任务的值带过来
        AtomicReference<String> leaked = new AtomicReference<>("unset");
        CountDownLatch done2 = new CountDownLatch(1);
        MdcUtils.clear();
        executor.execute(() -> {
            leaked.set(String.valueOf(MDC.get(MdcUtils.TRACE_ID)));
            done2.countDown();
        });
        assertTrue(done2.await(5, TimeUnit.SECONDS));
        assertEquals("null", leaked.get(), "上一个任务的 traceId 不能残留到下一个任务");
    }

    @Test
    @DisplayName("任务异常逃逸到池边界时被记录，不产生无主线程（失败不拖垮池）")
    void taskFailureIsContained() throws Exception
    {
        ThreadPoolConfig config = newConfig();
        ThreadPoolTaskExecutor executor = start(config.exportTaskExecutor());
        CountDownLatch done = new CountDownLatch(1);

        executor.execute(() -> {
            done.countDown();
            throw new IllegalStateException("boom");
        });

        assertTrue(done.await(5, TimeUnit.SECONDS));
        // 池仍可用：一次任务异常不应影响后续提交
        CountDownLatch after = new CountDownLatch(1);
        executor.execute(after::countDown);
        assertTrue(after.await(5, TimeUnit.SECONDS), "单个任务抛异常不应让池失去可用性");
    }

    @Test
    @DisplayName("后台池任务切到 batch 数据源，且不污染提交线程上下文")
    void exportPool_routesToBatchDataSource() throws Exception
    {
        ThreadPoolConfig config = newConfig();
        ThreadPoolTaskExecutor executor = start(config.exportTaskExecutor());
        DynamicDataSourceContextHolder.setDataSourceType(DataSourceType.MASTER.name());
        AtomicReference<String> seen = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);

        executor.execute(() -> {
            seen.set(DynamicDataSourceContextHolder.getDataSourceType());
            done.countDown();
        });

        assertTrue(done.await(5, TimeUnit.SECONDS), "任务应在 5 秒内完成");
        assertEquals(DataSourceType.BATCH.name(), seen.get(), "导出任务必须走后台批处理连接池");
        assertEquals(DataSourceType.MASTER.name(), DynamicDataSourceContextHolder.getDataSourceType(),
                "池线程切换不能污染提交线程的请求上下文");
    }

    @Test
    @DisplayName("审计日志池不切 batch，避免与长任务争抢后台连接")
    void asyncLogPool_keepsDefaultDataSource() throws Exception
    {
        ThreadPoolConfig config = newConfig();
        ThreadPoolTaskExecutor executor = start(config.asyncLogExecutor());
        AtomicReference<String> seen = new AtomicReference<>("unset");
        CountDownLatch done = new CountDownLatch(1);

        executor.execute(() -> {
            seen.set(DynamicDataSourceContextHolder.getDataSourceType());
            done.countDown();
        });

        assertTrue(done.await(5, TimeUnit.SECONDS), "任务应在 5 秒内完成");
        assertNull(seen.get(), "审计日志池不应切到 batch 数据源");
    }

    @Test
    @DisplayName("指标绑定：队列/活跃/拒绝水位可读，未初始化时按未就绪返回 -1")
    void metricsRegisteredAndUnknownPoolCountIsZero() throws Exception
    {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        ObjectProvider<MeterRegistry> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(registry);
        ThreadPoolConfig config = new ThreadPoolConfig(provider);

        ThreadPoolTaskExecutor lottery = config.lotteryTaskExecutor();
        assertEquals(-1D, registry.find("yu.executor.queue.size").tag("pool", "lottery").gauge().value(),
                "线程池尚未初始化时队列水位应按未就绪返回 -1");
        assertEquals(-1D, registry.find("yu.executor.active").tag("pool", "lottery").gauge().value(),
                "线程池尚未初始化时活跃线程数应按未就绪返回 -1");
        assertEquals(0D, registry.find("yu.executor.rejected").tag("pool", "lottery").gauge().value());

        // 其余池 bean 工厂方法也走同一有界构建路径
        assertNotNull(config.aiTaskExecutor());
        assertNotNull(config.applicationTaskExecutor());

        start(lottery);
        assertEquals(0D, registry.find("yu.executor.queue.size").tag("pool", "lottery").gauge().value());
        assertEquals(0D, registry.find("yu.executor.active").tag("pool", "lottery").gauge().value());
        assertEquals(0L, config.rejectedCount("no-such-pool"), "未知池的拒绝计数按 0 返回");
    }

    @Test
    @DisplayName("拒绝处理器：长任务池第 1 次与第 100 次拒绝均告警并抛出，累计次数持续递增")
    void overloadHandlerAbortCountsAndThrows()
    {
        Map<String, AtomicLong> counters = new ConcurrentHashMap<>();
        ThreadPoolConfig.OverloadHandler handler = new ThreadPoolConfig.OverloadHandler("lottery",
                ThreadPoolConfig.Overflow.ABORT, counters);
        ThreadPoolExecutor executor = new ThreadPoolExecutor(1, 1, 0L, TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<>(1));
        try
        {
            for (int i = 1; i <= 100; i++)
            {
                int expected = i;
                RejectedExecutionException ex = assertThrows(RejectedExecutionException.class,
                        () -> handler.rejectedExecution(() -> { }, executor));
                assertTrue(ex.getMessage().contains("累计 " + expected + " 次"), ex.getMessage());
            }
            assertEquals(100L, counters.get("lottery").get());
        }
        finally
        {
            executor.shutdownNow();
        }
    }

    @Test
    @DisplayName("拒绝处理器：审计池已关闭时回压任务不再假装执行")
    void overloadHandlerBackpressureAfterShutdownDoesNotRunTask()
    {
        ThreadPoolConfig.OverloadHandler handler = new ThreadPoolConfig.OverloadHandler("async-log",
                ThreadPoolConfig.Overflow.BACKPRESSURE, new ConcurrentHashMap<>());
        ThreadPoolExecutor executor = new ThreadPoolExecutor(1, 1, 0L, TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<>(1));
        executor.shutdown();
        AtomicBoolean ran = new AtomicBoolean(false);

        handler.rejectedExecution(() -> ran.set(true), executor);

        assertFalse(ran.get(), "池已关闭时不能假装任务已执行成功");
    }

    @Test
    @DisplayName("装饰器：提交线程已有数据源时，任务结束后恢复原数据源")
    void decoratorRestoresPreviousDataSource()
    {
        ThreadPoolConfig.MdcTaskDecorator decorator = new ThreadPoolConfig.MdcTaskDecorator("test", true);
        DynamicDataSourceContextHolder.setDataSourceType(DataSourceType.MASTER.name());
        AtomicReference<String> seen = new AtomicReference<>();
        Runnable decorated = decorator.decorate(
                () -> seen.set(DynamicDataSourceContextHolder.getDataSourceType()));

        decorated.run();

        assertEquals(DataSourceType.BATCH.name(), seen.get(), "后台任务执行期间应切到批处理数据源");
        assertEquals(DataSourceType.MASTER.name(), DynamicDataSourceContextHolder.getDataSourceType(),
                "任务结束后必须恢复提交线程原有的数据源上下文");
    }

    /** 走真实配置方法，但不经过 Spring 容器；MeterRegistry 缺省（单测环境），指标绑定应静默跳过。 */
    private ThreadPoolConfig newConfig()
    {
        ObjectProvider<MeterRegistry> noRegistry = new DefaultListableBeanFactory()
                .getBeanProvider(MeterRegistry.class);
        return new ThreadPoolConfig(noRegistry);
    }

    private ThreadPoolTaskExecutor start(ThreadPoolTaskExecutor executor)
    {
        executor.initialize();
        started.add(executor);
        return executor;
    }

    private static void awaitQuietly(CountDownLatch latch)
    {
        try
        {
            latch.await(10, TimeUnit.SECONDS);
        }
        catch (InterruptedException e)
        {
            Thread.currentThread().interrupt();
        }
    }
}
