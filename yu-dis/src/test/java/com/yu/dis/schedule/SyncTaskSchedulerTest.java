package com.yu.dis.schedule;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.dis.domain.DisSyncTask;
import com.yu.dis.mapper.DisSyncTaskMapper;
import com.yu.dis.service.impl.DisSyncTaskServiceImpl;

/**
 * 同步任务到期调度器测试（G5 覆盖率爬坡 · V6.40 · yu-dis）。
 *
 * <p>调度器是链路唯一入口，锁定：① 扫描异常只记日志不抛出；② 无到期任务不触发执行；
 * ③ 逐个触发到期任务，单个任务失败不阻断后续任务（避免一个坏配置饿死整轮调度）。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SyncTaskSchedulerTest
{
    @Mock
    private DisSyncTaskMapper disSyncTaskMapper;

    @Mock
    private DisSyncTaskServiceImpl disSyncTaskService;

    @InjectMocks
    private SyncTaskScheduler scheduler;

    @Test
    @DisplayName("扫描异常时只记日志，不触发任何任务")
    void swallowsScanFailure()
    {
        when(disSyncTaskMapper.selectDueSyncTasks(any())).thenThrow(new IllegalStateException("db down"));

        scheduler.scanAndExecute();

        verify(disSyncTaskService, never()).executeSyncTask(any());
    }

    @Test
    @DisplayName("无到期任务时直接返回")
    void skipsWhenNoDueTask()
    {
        when(disSyncTaskMapper.selectDueSyncTasks(any())).thenReturn(null);
        scheduler.scanAndExecute();

        when(disSyncTaskMapper.selectDueSyncTasks(any())).thenReturn(Collections.emptyList());
        scheduler.scanAndExecute();

        verify(disSyncTaskService, never()).executeSyncTask(any());
    }

    @Test
    @DisplayName("逐个触发到期任务，单个失败不阻断后续")
    void continuesWhenOneTaskFails()
    {
        when(disSyncTaskMapper.selectDueSyncTasks(any()))
                .thenReturn(Arrays.asList(task(1L, "任务A"), task(2L, "任务B")));
        when(disSyncTaskService.executeSyncTask(1L)).thenThrow(new IllegalStateException("sync failed"));

        scheduler.scanAndExecute();

        verify(disSyncTaskService).executeSyncTask(1L);
        verify(disSyncTaskService).executeSyncTask(2L);
    }

    private DisSyncTask task(Long taskId, String taskName)
    {
        DisSyncTask task = new DisSyncTask();
        task.setTaskId(taskId);
        task.setTaskName(taskName);
        task.setCronExpression("0 0/5 * * * ?");
        return task;
    }
}
