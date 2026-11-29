package com.yu.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * AI 熔断器状态机测试：失败阈值、冷却、半开探测、目标切换与旧调用结果隔离。
 */
class AiCircuitBreakerTest
{
    @Test
    @DisplayName("连续失败打开熔断，冷却到期后仅允许一个半开探测")
    void opensThenAllowsSingleHalfOpenProbe()
    {
        MutableClock clock = new MutableClock();
        AiCircuitBreaker breaker = new AiCircuitBreaker(clock);

        AiCircuitBreaker.Permit first = breaker.beforeCall("target-a", 1000L, 1);
        breaker.onFailure(first, 2);
        AiCircuitBreaker.Permit second = breaker.beforeCall("target-a", 1000L, 1);
        breaker.onFailure(second, 2);

        assertThrows(AiCircuitBreaker.AiCircuitOpenException.class,
                () -> breaker.beforeCall("target-a", 1000L, 1));
        clock.advanceMillis(999L);
        assertThrows(AiCircuitBreaker.AiCircuitOpenException.class,
                () -> breaker.beforeCall("target-a", 1000L, 1));

        clock.advanceMillis(1L);
        AiCircuitBreaker.Permit probe = breaker.beforeCall("target-a", 1000L, 1);
        assertThrows(AiCircuitBreaker.AiCircuitOpenException.class,
                () -> breaker.beforeCall("target-a", 1000L, 1));
        breaker.onSuccess(probe);
        assertDoesNotThrow(() -> breaker.beforeCall("target-a", 1000L, 1));
    }

    @Test
    @DisplayName("半开探测失败立即重新打开")
    void failedHalfOpenProbeReopensImmediately()
    {
        MutableClock clock = new MutableClock();
        AiCircuitBreaker breaker = new AiCircuitBreaker(clock);
        AiCircuitBreaker.Permit initial = breaker.beforeCall("target-a", 1000L, 1);
        breaker.onFailure(initial, 1);

        clock.advanceMillis(1000L);
        AiCircuitBreaker.Permit probe = breaker.beforeCall("target-a", 1000L, 1);
        breaker.onFailure(probe, 3);

        assertThrows(AiCircuitBreaker.AiCircuitOpenException.class,
                () -> breaker.beforeCall("target-a", 1000L, 1));
    }

    @Test
    @DisplayName("目标变化重置状态且旧目标的迟到失败不能污染新目标")
    void targetChangeResetsAndIgnoresStaleFailure()
    {
        MutableClock clock = new MutableClock();
        AiCircuitBreaker breaker = new AiCircuitBreaker(clock);
        AiCircuitBreaker.Permit stale = breaker.beforeCall("target-a", 1000L, 1);
        breaker.onFailure(stale, 1);
        assertThrows(AiCircuitBreaker.AiCircuitOpenException.class,
                () -> breaker.beforeCall("target-a", 1000L, 1));

        AiCircuitBreaker.Permit current = breaker.beforeCall("target-b", 1000L, 1);
        breaker.onFailure(stale, 1);
        breaker.onSuccess(current);

        assertDoesNotThrow(() -> breaker.beforeCall("target-b", 1000L, 1));
    }

    private static final class MutableClock extends Clock
    {
        private Instant instant = Instant.parse("2026-01-01T00:00:00Z");

        @Override
        public ZoneId getZone()
        {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone)
        {
            return this;
        }

        @Override
        public Instant instant()
        {
            return instant;
        }

        private void advanceMillis(long millis)
        {
            instant = instant.plusMillis(millis);
        }
    }
}
