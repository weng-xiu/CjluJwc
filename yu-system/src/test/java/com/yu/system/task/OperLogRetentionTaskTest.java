package com.yu.system.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Date;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.system.service.impl.SysOperLogServiceImpl;

/** 操作日志保留清理任务的批次、边界与异常语义。 */
@ExtendWith(MockitoExtension.class)
class OperLogRetentionTaskTest
{
    private static final Date NOW = new Date(1795900800000L);
    private static final long DAY_MILLIS = 86400000L;

    @Mock
    private SysOperLogServiceImpl operLogService;

    @InjectMocks
    private OperLogRetentionTask task;

    @BeforeEach
    void setUp()
    {
        ReflectionTestUtils.setField(task, "retentionDays", 180);
        ReflectionTestUtils.setField(task, "batchSize", 2);
    }

    @Test
    @DisplayName("按同一保留期边界连续清理，尾批不足 batchSize 时停止")
    void cleanup_batchesUntilTail()
    {
        when(operLogService.deleteExpired(any(Date.class), eq(2))).thenReturn(2, 1);

        task.cleanup(NOW);

        ArgumentCaptor<Date> cutoff = ArgumentCaptor.forClass(Date.class);
        verify(operLogService, times(2)).deleteExpired(cutoff.capture(), eq(2));
        Date expected = new Date(NOW.getTime() - 180 * DAY_MILLIS);
        assertEquals(expected, cutoff.getAllValues().get(0));
        assertEquals(expected, cutoff.getAllValues().get(1));
    }

    @Test
    @DisplayName("非正保留期按 1 天，批量上限收敛到 1000")
    void cleanup_clampsUnsafeConfiguration()
    {
        ReflectionTestUtils.setField(task, "retentionDays", 0);
        ReflectionTestUtils.setField(task, "batchSize", 9999);
        when(operLogService.deleteExpired(any(Date.class), eq(1000))).thenReturn(0);

        task.cleanup(NOW);

        ArgumentCaptor<Date> cutoff = ArgumentCaptor.forClass(Date.class);
        verify(operLogService).deleteExpired(cutoff.capture(), eq(1000));
        assertEquals(new Date(NOW.getTime() - DAY_MILLIS), cutoff.getValue());
    }

    @Test
    @DisplayName("历史积压时单轮最多执行 10 批")
    void cleanup_capsBatchRounds()
    {
        when(operLogService.deleteExpired(any(Date.class), eq(2))).thenReturn(2);

        task.cleanup(NOW);

        verify(operLogService, times(10)).deleteExpired(any(Date.class), eq(2));
    }

    @Test
    @DisplayName("删除异常向上抛出，交给 Quartz 记录失败")
    void cleanup_propagatesFailure()
    {
        IllegalStateException failure = new IllegalStateException("db unavailable");
        when(operLogService.deleteExpired(any(Date.class), eq(2))).thenThrow(failure);

        assertSameFailure(failure, () -> task.cleanup(NOW));
    }

    private void assertSameFailure(Exception expected, Runnable action)
    {
        Exception actual = assertThrows(Exception.class, action::run);
        assertEquals(expected, actual);
    }
}
