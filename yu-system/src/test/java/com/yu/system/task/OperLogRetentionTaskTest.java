package com.yu.system.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;
import java.util.Map;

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

    @Test
    @DisplayName("S-9 分区表：补建当月分区、DROP 过期分区，跳过未过期与 p_max")
    void cleanup_partitionedTable_dropsExpiredAndEnsuresCurrentMonth()
    {
        Date cutoff = new Date(NOW.getTime() - 180 * DAY_MILLIS);
        LocalDate cutoffDate = Instant.ofEpochMilli(cutoff.getTime()).atZone(ZoneId.systemDefault()).toLocalDate();
        String oldUpper = cutoffDate.minusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE);
        String freshUpper = cutoffDate.plusDays(10).format(DateTimeFormatter.ISO_LOCAL_DATE);
        YearMonth currentMonth = YearMonth.from(NOW.toInstant().atZone(ZoneId.systemDefault()).toLocalDate());
        String currentPartition = "p" + currentMonth.format(DateTimeFormatter.ofPattern("yyyyMM"));
        String nextMonthUpper = currentMonth.plusMonths(1).atDay(1).format(DateTimeFormatter.ISO_LOCAL_DATE);
        List<Map<String, Object>> partitions = List.of(
                Map.of("partitionName", "p_old", "partitionDescription", "'" + oldUpper + "'"),
                Map.of("partitionName", "p_fresh", "partitionDescription", "'" + freshUpper + "'"),
                Map.of("partitionName", "p_max", "partitionDescription", "MAXVALUE"));
        when(operLogService.selectPartitions()).thenReturn(partitions);
        when(operLogService.deleteExpired(any(Date.class), eq(2))).thenReturn(0);

        task.cleanup(NOW);

        verify(operLogService).reorganizeMaxPartition(eq(currentPartition), eq(nextMonthUpper), anyList());
        verify(operLogService).dropPartition(eq("p_old"), anyList());
        verify(operLogService, never()).dropPartition(eq("p_fresh"), anyList());
        verify(operLogService, never()).dropPartition(eq("p_max"), anyList());
        verify(operLogService).deleteExpired(cutoff, 2);
    }

    @Test
    @DisplayName("S-9 未分区表或分区查询失败：保持原分批 DELETE 行为")
    void cleanup_unpartitionedOrQueryFailure_fallsBackToDelete()
    {
        when(operLogService.selectPartitions()).thenReturn(List.of());
        when(operLogService.deleteExpired(any(Date.class), eq(2))).thenReturn(1);
        task.cleanup(NOW);
        verify(operLogService, never()).dropPartition(any(), anyList());
        verify(operLogService, never()).reorganizeMaxPartition(any(), any(), anyList());

        when(operLogService.selectPartitions()).thenThrow(new IllegalStateException("no information_schema"));
        task.cleanup(NOW);
        verify(operLogService, times(2)).deleteExpired(any(Date.class), eq(2));
    }

    @Test
    @DisplayName("S-9 当月分区已存在不重复补建，DROP 失败不阻断后续删除兜底")
    void cleanup_skipsExistingMonthAndSwallowsDropFailure()
    {
        YearMonth currentMonth = YearMonth.from(NOW.toInstant().atZone(ZoneId.systemDefault()).toLocalDate());
        String currentPartition = "p" + currentMonth.format(DateTimeFormatter.ofPattern("yyyyMM"));
        Date cutoff = new Date(NOW.getTime() - 180 * DAY_MILLIS);
        LocalDate cutoffDate = Instant.ofEpochMilli(cutoff.getTime()).atZone(ZoneId.systemDefault()).toLocalDate();
        String oldUpper = cutoffDate.minusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE);
        List<Map<String, Object>> partitions = List.of(
                Map.of("partitionName", currentPartition, "partitionDescription", "'" + currentMonth.plusMonths(1).atDay(1) + "'"),
                Map.of("partitionName", "p_old", "partitionDescription", "'" + oldUpper + "'"),
                Map.of("partitionName", "p_max", "partitionDescription", "MAXVALUE"));
        when(operLogService.selectPartitions()).thenReturn(partitions);
        doThrow(new IllegalStateException("lock wait timeout")).when(operLogService).dropPartition(eq("p_old"), anyList());
        when(operLogService.deleteExpired(any(Date.class), eq(2))).thenReturn(1);

        task.cleanup(NOW);

        verify(operLogService, never()).reorganizeMaxPartition(any(), any(), anyList());
        verify(operLogService).deleteExpired(cutoff, 2);
    }

    private void assertSameFailure(Exception expected, Runnable action)
    {
        Exception actual = assertThrows(Exception.class, action::run);
        assertEquals(expected, actual);
    }
}
