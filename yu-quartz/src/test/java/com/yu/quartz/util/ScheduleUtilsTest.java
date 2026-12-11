package com.yu.quartz.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.quartz.CronScheduleBuilder;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.TriggerKey;

import com.yu.common.constant.ScheduleConstants;
import com.yu.common.exception.job.TaskException;
import com.yu.common.utils.spring.SpringUtils;
import com.yu.quartz.domain.SysJob;
import com.yu.quartz.task.RyTask;

/**
 * 定时任务调度工具测试（G5 覆盖率爬坡 · V6.39 · yu-quartz）。
 *
 * <p>锁定：① JobKey/TriggerKey 统一以 TASK_CLASS_NAME+任务ID 命名；② 四种误触发策略各走各的 builder 分支、
 * 非法策略抛 TaskException；③ 白名单校验含包名走前缀、不含包名按 Bean 包名判定；④ 创建任务时先删后建、
 * 过期任务不调度、暂停状态创建后立即暂停。</p>
 *
 * @author G5
 */
class ScheduleUtilsTest
{
    private MockedStatic<SpringUtils> springUtils;

    private Scheduler scheduler;

    @BeforeEach
    void setUp()
    {
        springUtils = mockStatic(SpringUtils.class);
        scheduler = mock(Scheduler.class);
    }

    @AfterEach
    void tearDown()
    {
        springUtils.close();
    }

    @Test
    @DisplayName("JobKey/TriggerKey 以任务ID命名")
    void buildsKeys()
    {
        TriggerKey triggerKey = ScheduleUtils.getTriggerKey(9L, "SYSTEM");
        JobKey jobKey = ScheduleUtils.getJobKey(9L, "SYSTEM");

        assertEquals(ScheduleConstants.TASK_CLASS_NAME + 9L, triggerKey.getName());
        assertEquals("SYSTEM", triggerKey.getGroup());
        assertEquals(ScheduleConstants.TASK_CLASS_NAME + 9L, jobKey.getName());
        assertEquals("SYSTEM", jobKey.getGroup());
    }

    @Test
    @DisplayName("四种误触发策略均返回 builder，非法策略抛配置异常")
    void handlesMisfirePolicies() throws Exception
    {
        for (String policy : new String[] { ScheduleConstants.MISFIRE_DEFAULT, ScheduleConstants.MISFIRE_IGNORE_MISFIRES,
                ScheduleConstants.MISFIRE_FIRE_AND_PROCEED, ScheduleConstants.MISFIRE_DO_NOTHING })
        {
            SysJob job = job("0", policy);
            CronScheduleBuilder builder = ScheduleUtils.handleCronScheduleMisfirePolicy(job,
                    CronScheduleBuilder.cronSchedule("0 0/5 * * * ?"));
            assertNotNull(builder);
        }

        SysJob bad = job("0", "9");
        TaskException exception = assertThrows(TaskException.class, () -> ScheduleUtils.handleCronScheduleMisfirePolicy(
                bad, CronScheduleBuilder.cronSchedule("0 0/5 * * * ?")));
        assertTrue(exception.getMessage().contains("cannot be used"));
    }

    @Test
    @DisplayName("白名单：含包名按 com.yu.quartz.task 前缀判定")
    void whiteListByPackageName()
    {
        assertTrue(ScheduleUtils.whiteList("com.yu.quartz.task.RyTask.run()"));
        assertFalse(ScheduleUtils.whiteList("com.yu.foo.Task.run()"));
    }

    @Test
    @DisplayName("白名单：不含包名时按 Bean 所在包判定")
    void whiteListByBeanPackage()
    {
        springUtils.when(() -> SpringUtils.getBean("ryTask")).thenReturn(new RyTask());

        assertTrue(ScheduleUtils.whiteList("ryTask.run"));
    }

    @Test
    @DisplayName("存在同名任务先删除，暂停状态创建后立即暂停")
    void createsAndPausesJob() throws Exception
    {
        when(scheduler.checkExists(any(JobKey.class))).thenReturn(true);
        SysJob job = job("1", ScheduleConstants.MISFIRE_DEFAULT);
        job.setJobId(9L);
        job.setJobGroup("SYSTEM");
        job.setCronExpression("0 0/5 * * * ?");

        ScheduleUtils.createScheduleJob(scheduler, job);

        verify(scheduler).deleteJob(any(JobKey.class));
        verify(scheduler).scheduleJob(any(), any());
        verify(scheduler).pauseJob(any(JobKey.class));
    }

    @Test
    @DisplayName("cron 已过期时不调度")
    void skipsExpiredCron() throws Exception
    {
        when(scheduler.checkExists(any(JobKey.class))).thenReturn(false);
        SysJob job = job("0", ScheduleConstants.MISFIRE_DEFAULT);
        job.setCronExpression("0 0 0 1 1 ? 2000");

        ScheduleUtils.createScheduleJob(scheduler, job);

        verify(scheduler, never()).scheduleJob(any(), any());
        verify(scheduler, never()).pauseJob(any(JobKey.class));
    }

    private SysJob job(String status, String misfirePolicy)
    {
        SysJob job = new SysJob();
        job.setStatus(status);
        job.setMisfirePolicy(misfirePolicy);
        job.setConcurrent("0");
        return job;
    }
}
