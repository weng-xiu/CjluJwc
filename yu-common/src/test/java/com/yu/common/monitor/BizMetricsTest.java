package com.yu.common.monitor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

/**
 * 业务埋点门面测试（V8.21 覆盖率爬坡 · yu-common）：锁定事件名判空、耗时/成败计数 tag、
 * 预警缺省 unknown 与超卖计数。使用真实 SimpleMeterRegistry，不启容器。
 */
class BizMetricsTest
{
    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final BizMetrics metrics = new BizMetrics(registry);

    @Test
    @DisplayName("事件名为空或空串时不写入任何指标")
    void recordIgnoresBlankEvent()
    {
        metrics.record(null, true, Duration.ofMillis(10));
        metrics.record("", false, Duration.ofMillis(10));
        assertTrue(registry.getMeters().isEmpty());
    }

    @Test
    @DisplayName("成功动作同时写入耗时分布与成功计数")
    void recordSuccessWritesTimerAndCounter()
    {
        metrics.record("selection", true, Duration.ofMillis(150));

        Timer timer = registry.find(BizMetrics.TIMER_BIZ).tag("event", "selection").timer();
        assertNotNull(timer);
        assertEquals(1L, timer.count());
        assertEquals(150.0, timer.totalTime(TimeUnit.MILLISECONDS), 0.001);

        Counter counter = registry.find(BizMetrics.COUNTER_BIZ)
                .tags("event", "selection", "result", "success").counter();
        assertNotNull(counter);
        assertEquals(1.0, counter.count());
    }

    @Test
    @DisplayName("失败动作耗时缺省记零并写入失败计数")
    void recordFailureWithNullDuration()
    {
        metrics.record("approval", false, null);

        Timer timer = registry.find(BizMetrics.TIMER_BIZ).tag("event", "approval").timer();
        assertNotNull(timer);
        assertEquals(1L, timer.count());
        assertEquals(0.0, timer.totalTime(TimeUnit.MILLISECONDS), 0.001);

        Counter counter = registry.find(BizMetrics.COUNTER_BIZ)
                .tags("event", "approval", "result", "fail").counter();
        assertNotNull(counter);
        assertEquals(1.0, counter.count());
    }

    @Test
    @DisplayName("预警计数按类型与级别打标，缺省补 unknown")
    void recordWarningTagsWithUnknownFallback()
    {
        metrics.recordWarning("1", "2");
        metrics.recordWarning(null, null);

        Counter typed = registry.find(BizMetrics.COUNTER_WARNING).tags("type", "1", "level", "2").counter();
        assertNotNull(typed);
        assertEquals(1.0, typed.count());
        Counter unknown = registry.find(BizMetrics.COUNTER_WARNING)
                .tags("type", "unknown", "level", "unknown").counter();
        assertNotNull(unknown);
        assertEquals(1.0, unknown.count());
    }

    @Test
    @DisplayName("超卖计数无维度 tag 且可累计")
    void recordOversellIncrementsCounter()
    {
        metrics.recordOversell();
        metrics.recordOversell();

        Counter counter = registry.find(BizMetrics.COUNTER_OVERSELL).counter();
        assertNotNull(counter);
        assertEquals(2.0, counter.count());
        assertTrue(counter.getId().getTags().isEmpty());
    }
}
