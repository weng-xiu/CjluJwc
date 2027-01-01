package com.yu.dis.quality;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.dis.domain.DisSyncTask;
import com.yu.dis.service.impl.DisSyncTaskServiceImpl;

/**
 * N2 质量看板：同步任务成功率/失败源聚合的单元验证。
 *
 * @author N2
 */
@ExtendWith(MockitoExtension.class)
class DisQualityServiceTest
{
    @Mock
    private DisSyncTaskServiceImpl disSyncTaskService;

    @InjectMocks
    private DisQualityService service;

    private DisSyncTask task(long id, String name, int exec, int fail)
    {
        DisSyncTask t = new DisSyncTask();
        t.setTaskId(id);
        t.setTaskName(name);
        t.setExecuteCount(exec);
        t.setFailCount(fail);
        return t;
    }

    @Test
    @DisplayName("汇总成功率与最高失败源")
    void aggregatesSuccessRateAndWorst()
    {
        List<DisSyncTask> tasks = List.of(
                task(1L, "学籍同步", 100, 5),   // 5% fail
                task(2L, "成绩同步", 100, 30)); // 30% fail -> worst

        DisQualityVo vo = service.compute(tasks, 1_700_000_000_000L);

        assertEquals(2, vo.getTaskCount());
        assertEquals(200, vo.getTotalExecute());
        assertEquals(35, vo.getTotalFail());
        assertEquals(82.5, vo.getSuccessRate(), 0.001);
        assertEquals("成绩同步", vo.getWorstTaskName());
        assertEquals(30.0, vo.getWorstFailRate(), 0.001);
    }

    @Test
    @DisplayName("空任务列表安全返回")
    void emptySafe()
    {
        DisQualityVo vo = service.compute(List.of(), 1_700_000_000_000L);
        assertEquals(0, vo.getTaskCount());
        assertEquals(0, vo.getTotalExecute());
    }

    @Test
    @DisplayName("执行数为零不误判成功率")
    void zeroExecute()
    {
        DisQualityVo vo = service.compute(List.of(task(9L, "空跑", 0, 0)), 0L);
        assertEquals(100.0, vo.getSuccessRate(), 0.001);
        assertEquals(0.0, vo.getTasks().get(0).getFailRate(), 0.001);
    }

    @Test
    @DisplayName("dashboard：从同步任务服务取列表并计算；空任务/空计数安全")
    void dashboardAndNullCounts()
    {
        when(disSyncTaskService.selectDisSyncTaskList(any())).thenReturn(null);
        DisQualityVo empty = service.dashboard();
        assertNotNull(empty.getGeneratedAt());
        assertEquals(0, empty.getTaskCount());

        when(disSyncTaskService.selectDisSyncTaskList(any()))
                .thenReturn(Arrays.asList(task(1L, "无计数", 0, 0), new DisSyncTask()));
        DisQualityVo vo = service.dashboard();
        assertEquals(2, vo.getTaskCount());
        assertEquals(0.0, vo.getTasks().get(0).getFailRate(), 0.001);
    }

    @Test
    @DisplayName("compute：空列表返回默认、失败率下降时保留最高失败源")
    void computeBranches()
    {
        assertNull(service.compute(null, 1L).getWorstTaskName());

        List<DisSyncTask> decreasing = List.of(
                task(1L, "高失败", 100, 40),
                task(2L, "低失败", 100, 5));
        DisQualityVo vo = service.compute(decreasing, 1L);
        assertEquals("高失败", vo.getWorstTaskName());
        assertEquals(40.0, vo.getWorstFailRate(), 0.001);
    }
}
