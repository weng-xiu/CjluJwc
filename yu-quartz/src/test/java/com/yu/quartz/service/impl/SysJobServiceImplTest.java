package com.yu.quartz.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.quartz.JobDataMap;
import org.quartz.JobKey;
import org.quartz.Scheduler;

import com.yu.common.constant.ScheduleConstants;
import com.yu.quartz.domain.SysJob;
import com.yu.quartz.mapper.SysJobMapper;
import com.yu.quartz.util.ScheduleUtils;

/**
 * 定时任务调度服务测试（G5 覆盖率爬坡 · V6.27 · yu-quartz）。
 *
 * <p>锁定真实状态机规则：启动初始化先清场再全量重建；暂停/恢复/删除均「先写库 rows>0 才动调度器」；
 * changeStatus 按状态分流到 resume/pause，未识别状态返回 0；run 仅在 JobKey 存在时触发并回传任务属性；
 * insert 强制置为暂停态且写库成功才建调度；update 写库成功才按「旧组名」重建；cron 校验委托 CronUtils。
 * 调度器与 Mapper 全部 Mock，{@link ScheduleUtils#createScheduleJob} 走真实 Quartz 构建（不触容器查找）。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SysJobServiceImplTest
{
    @Mock
    private Scheduler scheduler;

    @Mock
    private SysJobMapper jobMapper;

    @InjectMocks
    private SysJobServiceImpl jobService;

    private static final String GROUP = "DEFAULT";

    private SysJob job(Long id, String group, String cron)
    {
        SysJob j = new SysJob();
        j.setJobId(id);
        j.setJobGroup(group);
        j.setJobName("测试任务" + id);
        j.setInvokeTarget("ryTask.ryParams('ry')");
        j.setCronExpression(cron);
        j.setMisfirePolicy(ScheduleConstants.MISFIRE_DEFAULT);
        j.setConcurrent("1");
        // 真实入库任务必带状态（createScheduleJob 末尾会对 status 拆箱判暂停），默认正常态
        j.setStatus(ScheduleConstants.Status.NORMAL.getValue());
        return j;
    }

    private JobKey keyOf(Long id, String group)
    {
        return ScheduleUtils.getJobKey(id, group);
    }

    @Test
    @DisplayName("init：先 clear 清场，再按 selectJobAll 全量重建调度任务")
    void init_clearsAndRecreatesAllJobs() throws Exception
    {
        SysJob a = job(1L, GROUP, "0/10 * * * * ?");
        SysJob b = job(2L, GROUP, "0 0/2 * * * ?");
        when(jobMapper.selectJobAll()).thenReturn(Arrays.asList(a, b));
        when(scheduler.checkExists(any(JobKey.class))).thenReturn(false);

        jobService.init();

        verify(scheduler).clear();
        verify(jobMapper).selectJobAll();
        // 两个任务各重建一次调度
        verify(scheduler, org.mockito.Mockito.times(2)).scheduleJob(any(), any());
    }

    @Test
    @DisplayName("selectJobList/selectJobById：只读方法原样透传 Mapper")
    void readMethods_delegate()
    {
        SysJob one = job(7L, GROUP, "0 * * * * ?");
        when(jobMapper.selectJobList(any())).thenReturn(Collections.singletonList(one));
        when(jobMapper.selectJobById(7L)).thenReturn(one);

        assertEquals(1, jobService.selectJobList(new SysJob()).size());
        assertSame(one, jobService.selectJobById(7L));
    }

    @Test
    @DisplayName("pauseJob：置暂停态、写库成功（rows>0）才暂停调度器")
    void pauseJob_rowsPositive_pausesScheduler() throws Exception
    {
        SysJob j = job(1L, GROUP, "0/5 * * * * ?");
        when(jobMapper.updateJob(j)).thenReturn(1);

        int rows = jobService.pauseJob(j);

        assertEquals(1, rows);
        assertEquals(ScheduleConstants.Status.PAUSE.getValue(), j.getStatus());
        verify(scheduler).pauseJob(keyOf(1L, GROUP));
    }

    @Test
    @DisplayName("pauseJob：写库返回 0 时不动调度器")
    void pauseJob_zeroRows_skipsScheduler() throws Exception
    {
        SysJob j = job(1L, GROUP, "0/5 * * * * ?");
        when(jobMapper.updateJob(j)).thenReturn(0);

        assertEquals(0, jobService.pauseJob(j));
        verify(scheduler, never()).pauseJob(any(JobKey.class));
    }

    @Test
    @DisplayName("resumeJob：置正常态、写库成功才恢复调度器")
    void resumeJob_rowsPositive_resumesScheduler() throws Exception
    {
        SysJob j = job(2L, GROUP, "0/5 * * * * ?");
        when(jobMapper.updateJob(j)).thenReturn(1);

        int rows = jobService.resumeJob(j);

        assertEquals(1, rows);
        assertEquals(ScheduleConstants.Status.NORMAL.getValue(), j.getStatus());
        verify(scheduler).resumeJob(keyOf(2L, GROUP));
    }

    @Test
    @DisplayName("resumeJob：写库返回 0 时不动调度器")
    void resumeJob_zeroRows_skipsScheduler() throws Exception
    {
        SysJob j = job(2L, GROUP, "0/5 * * * * ?");
        when(jobMapper.updateJob(j)).thenReturn(0);

        assertEquals(0, jobService.resumeJob(j));
        verify(scheduler, never()).resumeJob(any(JobKey.class));
    }

    @Test
    @DisplayName("deleteJob：删库成功才删除调度器上的 JobKey")
    void deleteJob_rowsPositive_deletesSchedulerJob() throws Exception
    {
        SysJob j = job(3L, GROUP, "0/5 * * * * ?");
        when(jobMapper.deleteJobById(3L)).thenReturn(1);

        assertEquals(1, jobService.deleteJob(j));
        verify(scheduler).deleteJob(keyOf(3L, GROUP));
    }

    @Test
    @DisplayName("deleteJob：删库返回 0 时不动调度器")
    void deleteJob_zeroRows_skipsScheduler() throws Exception
    {
        SysJob j = job(3L, GROUP, "0/5 * * * * ?");
        when(jobMapper.deleteJobById(3L)).thenReturn(0);

        assertEquals(0, jobService.deleteJob(j));
        verify(scheduler, never()).deleteJob(any(JobKey.class));
    }

    @Test
    @DisplayName("deleteJobByIds：逐个按 id 查回任务并委托 deleteJob")
    void deleteJobByIds_iteratesAndDelegates() throws Exception
    {
        SysJob a = job(1L, GROUP, "0/5 * * * * ?");
        SysJob b = job(2L, "OTHER", "0/5 * * * * ?");
        when(jobMapper.selectJobById(1L)).thenReturn(a);
        when(jobMapper.selectJobById(2L)).thenReturn(b);
        when(jobMapper.deleteJobById(org.mockito.ArgumentMatchers.anyLong())).thenReturn(1);

        jobService.deleteJobByIds(new Long[] { 1L, 2L });

        verify(jobMapper).selectJobById(1L);
        verify(jobMapper).selectJobById(2L);
        verify(scheduler).deleteJob(keyOf(1L, GROUP));
        verify(scheduler).deleteJob(keyOf(2L, "OTHER"));
    }

    @Test
    @DisplayName("changeStatus：NORMAL 状态分流到 resumeJob")
    void changeStatus_normal_routesToResume() throws Exception
    {
        SysJob j = job(4L, GROUP, "0/5 * * * * ?");
        j.setStatus(ScheduleConstants.Status.NORMAL.getValue());
        when(jobMapper.updateJob(j)).thenReturn(1);

        assertEquals(1, jobService.changeStatus(j));
        verify(scheduler).resumeJob(keyOf(4L, GROUP));
        verify(scheduler, never()).pauseJob(any(JobKey.class));
    }

    @Test
    @DisplayName("changeStatus：PAUSE 状态分流到 pauseJob")
    void changeStatus_pause_routesToPause() throws Exception
    {
        SysJob j = job(5L, GROUP, "0/5 * * * * ?");
        j.setStatus(ScheduleConstants.Status.PAUSE.getValue());
        when(jobMapper.updateJob(j)).thenReturn(1);

        assertEquals(1, jobService.changeStatus(j));
        verify(scheduler).pauseJob(keyOf(5L, GROUP));
    }

    @Test
    @DisplayName("changeStatus：未识别状态返回 0 且不触碰调度器")
    void changeStatus_unknown_returnsZero() throws Exception
    {
        SysJob j = job(6L, GROUP, "0/5 * * * * ?");
        j.setStatus("9");

        assertEquals(0, jobService.changeStatus(j));
        verify(scheduler, never()).resumeJob(any(JobKey.class));
        verify(scheduler, never()).pauseJob(any(JobKey.class));
    }

    @Test
    @DisplayName("run：JobKey 存在时触发并回传任务属性，返回 true")
    void run_jobExists_triggersWithProperties() throws Exception
    {
        SysJob param = job(8L, GROUP, "0/5 * * * * ?");
        SysJob stored = job(8L, GROUP, "0/5 * * * * ?");
        when(jobMapper.selectJobById(8L)).thenReturn(stored);
        when(scheduler.checkExists(keyOf(8L, GROUP))).thenReturn(true);

        boolean result = jobService.run(param);

        assertTrue(result);
        verify(scheduler).triggerJob(eq(keyOf(8L, GROUP)), any(JobDataMap.class));
    }

    @Test
    @DisplayName("run：JobKey 不存在时不触发，返回 false")
    void run_jobMissing_returnsFalse() throws Exception
    {
        SysJob param = job(9L, GROUP, "0/5 * * * * ?");
        when(jobMapper.selectJobById(9L)).thenReturn(job(9L, GROUP, "0/5 * * * * ?"));
        when(scheduler.checkExists(keyOf(9L, GROUP))).thenReturn(false);

        assertFalse(jobService.run(param));
        verify(scheduler, never()).triggerJob(any(JobKey.class), any(JobDataMap.class));
    }

    @Test
    @DisplayName("insertJob：强制置暂停态、写库成功才创建调度任务")
    void insertJob_rowsPositive_createsSchedule() throws Exception
    {
        SysJob j = job(10L, GROUP, "0/5 * * * * ?");
        when(jobMapper.insertJob(j)).thenReturn(1);
        when(scheduler.checkExists(any(JobKey.class))).thenReturn(false);

        int rows = jobService.insertJob(j);

        assertEquals(1, rows);
        assertEquals(ScheduleConstants.Status.PAUSE.getValue(), j.getStatus());
        verify(scheduler).scheduleJob(any(), any());
    }

    @Test
    @DisplayName("insertJob：写库返回 0 时不创建调度任务")
    void insertJob_zeroRows_skipsSchedule() throws Exception
    {
        SysJob j = job(11L, GROUP, "0/5 * * * * ?");
        when(jobMapper.insertJob(j)).thenReturn(0);

        assertEquals(0, jobService.insertJob(j));
        verify(scheduler, never()).scheduleJob(any(), any());
    }

    @Test
    @DisplayName("updateJob：写库成功后按库中旧组名重建调度（先删旧 Key 再建新调度）")
    void updateJob_rowsPositive_rebuildsWithOldGroup() throws Exception
    {
        SysJob incoming = job(12L, "NEW_GROUP", "0/3 * * * * ?");
        SysJob stored = job(12L, "OLD_GROUP", "0/5 * * * * ?");
        when(jobMapper.selectJobById(12L)).thenReturn(stored);
        when(jobMapper.updateJob(incoming)).thenReturn(1);
        when(scheduler.checkExists(keyOf(12L, "OLD_GROUP"))).thenReturn(true);

        int rows = jobService.updateJob(incoming);

        assertEquals(1, rows);
        // 先按旧组名删除，再创建新调度
        verify(scheduler).deleteJob(keyOf(12L, "OLD_GROUP"));
        verify(scheduler).scheduleJob(any(), any());
    }

    @Test
    @DisplayName("updateJob：写库返回 0 时不重建调度")
    void updateJob_zeroRows_skipsRebuild() throws Exception
    {
        SysJob incoming = job(13L, GROUP, "0/3 * * * * ?");
        when(jobMapper.selectJobById(13L)).thenReturn(job(13L, GROUP, "0/5 * * * * ?"));
        when(jobMapper.updateJob(incoming)).thenReturn(0);

        assertEquals(0, jobService.updateJob(incoming));
        verify(scheduler, never()).scheduleJob(any(), any());
    }

    @Test
    @DisplayName("checkCronExpressionIsValid：委托 CronUtils 判定合法表达式")
    void checkCron_delegatesToCronUtils()
    {
        assertTrue(jobService.checkCronExpressionIsValid("0/5 * * * * ?"));
        assertFalse(jobService.checkCronExpressionIsValid("bad-cron"));
    }
}
