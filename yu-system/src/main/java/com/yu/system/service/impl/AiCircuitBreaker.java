package com.yu.system.service.impl;

import java.time.Clock;
import java.util.Objects;

/**
 * 轻量线程安全熔断器：关闭 → 打开 → 半开探测 → 关闭/重新打开。
 * 目标地址或模型变化时自动重置，避免旧目标的故障状态误伤新配置。
 */
final class AiCircuitBreaker
{
    private enum State
    {
        CLOSED,
        OPEN,
        HALF_OPEN
    }

    private final Clock clock;

    private String key = "";

    private State state = State.CLOSED;

    private int consecutiveFailures;

    private long openedAtMillis;

    private int halfOpenCalls;

    private long generation;

    AiCircuitBreaker()
    {
        this(Clock.systemUTC());
    }

    AiCircuitBreaker(Clock clock)
    {
        this.clock = clock;
    }

    Permit beforeCall(String key, long openMillis, int maxHalfOpenCalls)
    {
        synchronized (this)
        {
            long now = clock.millis();
            if (!Objects.equals(this.key, key))
            {
                reset(key);
            }
            if (state == State.OPEN)
            {
                if (now - openedAtMillis >= Math.max(1L, openMillis))
                {
                    state = State.HALF_OPEN;
                    halfOpenCalls = 0;
                    generation++;
                }
                else
                {
                    throw new AiCircuitOpenException("大模型熔断器已打开，请稍后重试");
                }
            }
            if (state == State.HALF_OPEN)
            {
                if (halfOpenCalls >= Math.max(1, maxHalfOpenCalls))
                {
                    throw new AiCircuitOpenException("大模型熔断器正在半开探测，请稍后重试");
                }
                halfOpenCalls++;
            }
            return new Permit(key, generation);
        }
    }

    void onSuccess(Permit permit)
    {
        synchronized (this)
        {
            if (!matches(permit))
            {
                return;
            }
            consecutiveFailures = 0;
            halfOpenCalls = 0;
            if (state == State.HALF_OPEN)
            {
                state = State.CLOSED;
                generation++;
            }
        }
    }

    void onFailure(Permit permit, int failureThreshold)
    {
        synchronized (this)
        {
            if (!matches(permit))
            {
                return;
            }
            if (state == State.HALF_OPEN)
            {
                open();
                return;
            }
            if (state == State.CLOSED)
            {
                consecutiveFailures++;
                if (consecutiveFailures >= Math.max(1, failureThreshold))
                {
                    open();
                }
            }
        }
    }

    private boolean matches(Permit permit)
    {
        return permit != null && Objects.equals(key, permit.key()) && generation == permit.generation();
    }

    private void reset(String newKey)
    {
        key = newKey;
        state = State.CLOSED;
        consecutiveFailures = 0;
        openedAtMillis = 0L;
        halfOpenCalls = 0;
        generation++;
    }

    private void open()
    {
        state = State.OPEN;
        openedAtMillis = clock.millis();
        halfOpenCalls = 0;
        generation++;
    }

    record Permit(String key, long generation)
    {
    }

    static final class AiCircuitOpenException extends IllegalStateException
    {
        private static final long serialVersionUID = 1L;

        AiCircuitOpenException(String message)
        {
            super(message);
        }
    }
}
