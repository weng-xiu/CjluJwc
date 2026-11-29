package com.yu.dis.service.impl;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 数据同步任务重试等待的中断契约测试。
 */
class DisSyncTaskServiceImplTest
{
    @Test
    @DisplayName("重试等待被中断：终止等待并恢复线程中断标志")
    void waitBeforeRetry_interrupted_restoresFlag()
    {
        Thread.currentThread().interrupt();
        try
        {
            assertFalse(DisSyncTaskServiceImpl.waitBeforeRetry(1000L));
            assertTrue(Thread.currentThread().isInterrupted());
        }
        finally
        {
            Thread.interrupted();
        }
    }

    @Test
    @DisplayName("重试等待未中断：正常返回可继续重试")
    void waitBeforeRetry_notInterrupted_returnsTrue()
    {
        assertTrue(DisSyncTaskServiceImpl.waitBeforeRetry(1L));
    }
}
