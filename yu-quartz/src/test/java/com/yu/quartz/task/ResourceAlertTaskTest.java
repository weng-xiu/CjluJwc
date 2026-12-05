package com.yu.quartz.task;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.quartz.util.MetricsAlertService;

/**
 * 运行态指标告警定时任务测试（G5 覆盖率爬坡 · V6.29 · yu-quartz）。
 *
 * <p>薄封装任务 Bean：{@code check()} 仅委托 {@link MetricsAlertService#checkAndAlert()}，
 * 本测试锁定「触发一轮检查」的委托契约。纯 Mockito，不启容器。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ResourceAlertTaskTest
{
    @Mock
    private MetricsAlertService metricsAlertService;

    @InjectMocks
    private ResourceAlertTask resourceAlertTask;

    @Test
    @DisplayName("check：委托 MetricsAlertService 执行一轮告警检查")
    void check_delegatesToMetricsAlertService()
    {
        when(metricsAlertService.checkAndAlert()).thenReturn(2);

        resourceAlertTask.check();

        verify(metricsAlertService).checkAndAlert();
    }

    @Test
    @DisplayName("check：本轮无告警（返回 0）也正常完成、不外抛")
    void check_zeroAlerts_completes()
    {
        when(metricsAlertService.checkAndAlert()).thenReturn(0);

        resourceAlertTask.check();

        verify(metricsAlertService).checkAndAlert();
    }
}
