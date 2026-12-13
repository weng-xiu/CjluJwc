package com.yu.quartz.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.quartz.JobDataMap;
import org.quartz.JobExecutionContext;

import com.yu.common.constant.Constants;
import com.yu.common.constant.ScheduleConstants;
import com.yu.common.utils.spring.SpringUtils;
import com.yu.quartz.domain.SysJob;
import com.yu.quartz.domain.SysJobLog;
import com.yu.quartz.service.impl.SysJobLogServiceImpl;

/**
 * 抽象 Quartz 任务执行测试（G5 覆盖率爬坡 · V6.39 · yu-quartz）。
 *
 * <p>所有定时任务的统一外壳，锁定：① 从 JobDataMap 还原 SysJob 后先 before 再 doExecute 再 after；
 * ② 成功写「总共耗时」日志并置成功；③ 异常置失败、异常信息截断 2000 字、触发失败告警并落日志；
 * ④ 告警本身抛错不得阻断日志落库。SpringUtils 与日志/告警服务全部 Mock。</p>
 *
 * @author G5
 */
class AbstractQuartzJobTest
{
    private MockedStatic<SpringUtils> springUtils;

    private SysJobLogServiceImpl jobLogService;

    private JobFailureAlertService alertService;

    private JobExecutionContext context;

    private SysJob sysJob;

    private ProbeJob probe;

    @BeforeEach
    void setUp()
    {
        springUtils = mockStatic(SpringUtils.class);
        jobLogService = mock(SysJobLogServiceImpl.class);
        alertService = mock(JobFailureAlertService.class);
        springUtils.when(() -> SpringUtils.getBean(SysJobLogServiceImpl.class)).thenReturn(jobLogService);
        springUtils.when(() -> SpringUtils.getBean(JobFailureAlertService.class)).thenReturn(alertService);

        sysJob = new SysJob();
        sysJob.setJobName("学业预警扫描");
        sysJob.setJobGroup("SYSTEM");
        sysJob.setInvokeTarget("academicWarningTask.scan");

        JobDataMap dataMap = new JobDataMap();
        dataMap.put(ScheduleConstants.TASK_PROPERTIES, sysJob);
        context = mock(JobExecutionContext.class);
        when(context.getMergedJobDataMap()).thenReturn(dataMap);
        probe = new ProbeJob();
    }

    @AfterEach
    void tearDown()
    {
        springUtils.close();
    }

    @Test
    @DisplayName("执行成功：落一条成功日志，含名称与耗时")
    void logsSuccess()
    {
        probe.execute(context);

        ArgumentCaptor<SysJobLog> captor = ArgumentCaptor.forClass(SysJobLog.class);
        verify(jobLogService).addJobLog(captor.capture());
        SysJobLog log = captor.getValue();
        assertEquals("学业预警扫描", log.getJobName());
        assertEquals("SYSTEM", log.getJobGroup());
        assertEquals("academicWarningTask.scan", log.getInvokeTarget());
        assertEquals(Constants.SUCCESS, log.getStatus());
        assertTrue(log.getJobMessage().contains("总共耗时"));
        verify(alertService, never()).sendJobFailureAlert(any(), anyString());
    }

    @Test
    @DisplayName("执行异常：置失败、写异常信息并触发告警")
    void logsFailureAndAlerts()
    {
        probe.failure = new IllegalStateException("boom");

        probe.execute(context);

        ArgumentCaptor<SysJobLog> captor = ArgumentCaptor.forClass(SysJobLog.class);
        verify(jobLogService).addJobLog(captor.capture());
        SysJobLog log = captor.getValue();
        assertEquals(Constants.FAIL, log.getStatus());
        assertTrue(log.getExceptionInfo().contains("boom"));
        verify(alertService).sendJobFailureAlert(any(SysJob.class), anyString());
    }

    @Test
    @DisplayName("异常信息超过 2000 字时截断")
    void truncatesLongException()
    {
        probe.failure = new IllegalStateException("x".repeat(2500));

        probe.execute(context);

        ArgumentCaptor<SysJobLog> captor = ArgumentCaptor.forClass(SysJobLog.class);
        verify(jobLogService).addJobLog(captor.capture());
        assertEquals(2000, captor.getValue().getExceptionInfo().length());
    }

    @Test
    @DisplayName("告警抛错不阻断日志落库")
    void alertFailureDoesNotBlockLog()
    {
        probe.failure = new IllegalStateException("boom");
        org.mockito.Mockito.doThrow(new IllegalStateException("alert down"))
                .when(alertService).sendJobFailureAlert(any(), anyString());

        probe.execute(context);

        verify(jobLogService).addJobLog(any(SysJobLog.class));
    }

    /** 可控失败的可测试任务 */
    static class ProbeJob extends AbstractQuartzJob
    {
        private Exception failure;

        @Override
        protected void doExecute(JobExecutionContext context, SysJob sysJob) throws Exception
        {
            if (failure != null)
            {
                throw failure;
            }
        }
    }
}
