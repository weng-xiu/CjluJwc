package com.yu.quartz.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.system.domain.SysNotice;
import com.yu.system.service.impl.SysConfigServiceImpl;
import com.yu.system.service.impl.SysNoticeServiceImpl;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.search.Search;

/**
 * 指标告警服务补充测试（G5 覆盖率爬坡 · V6.39 · yu-quartz）。
 *
 * <p>补齐关注度最高的两条运行态告警：① 堆水位在「未设上限」「未达阈值」「达阈值」三态的判定，
 * 以及告警公告标题截断与发送异常兜底；② HTTP 5xx 错误率在「样本不足」「错误率达标」「未达标」的判定；
 * ③ 超卖计数回绕（进程重启累计变小）时以当前累计值作为增量基线；④ 阈值参数非法时回落默认值。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MetricsAlertServiceExtraTest
{
    private static final double MB = 1024.0 * 1024.0;

    @Mock
    private MeterRegistry meterRegistry;

    @Mock
    private SysConfigServiceImpl configService;

    @Mock
    private SysNoticeServiceImpl noticeService;

    @InjectMocks
    private MetricsAlertService service;

    private Search heapUsed;

    private Search heapMax;

    private Search httpSearch;

    private Search oversellSearch;

    private Search lotterySearch;

    @BeforeEach
    void setUp()
    {
        heapUsed = mock(Search.class);
        heapMax = mock(Search.class);
        httpSearch = mock(Search.class);
        oversellSearch = mock(Search.class);
        lotterySearch = mock(Search.class);
        when(meterRegistry.find("jvm.memory.used")).thenReturn(heapUsed);
        when(meterRegistry.find("jvm.memory.max")).thenReturn(heapMax);
        when(meterRegistry.find("http.server.requests")).thenReturn(httpSearch);
        when(meterRegistry.find("yu.selection.oversell")).thenReturn(oversellSearch);
        when(meterRegistry.find("yu.biz.duration")).thenReturn(lotterySearch);
        when(heapUsed.tag("area", "heap")).thenReturn(heapUsed);
        when(heapMax.tag("area", "heap")).thenReturn(heapMax);
        when(lotterySearch.tag("event", "lottery")).thenReturn(lotterySearch);
        when(heapUsed.gauges()).thenReturn(Collections.emptyList());
        when(heapMax.gauges()).thenReturn(Collections.emptyList());
        when(httpSearch.timers()).thenReturn(Collections.emptyList());
        when(lotterySearch.timers()).thenReturn(Collections.emptyList());
        when(oversellSearch.counters()).thenReturn(Collections.emptyList());
        // 阈值全部回落默认值
        when(configService.selectConfigByKey(anyString())).thenReturn(null);
    }

    @Test
    @DisplayName("堆使用率达阈值：写一条告警公告")
    void alertsWhenHeapHigh()
    {
        Gauge used = gauge(900 * MB);
        Gauge max = gauge(1000 * MB);
        when(heapUsed.gauges()).thenReturn(Collections.singletonList(used));
        when(heapMax.gauges()).thenReturn(Collections.singletonList(max));

        assertEquals(1, service.checkAndAlert());

        ArgumentCaptor<SysNotice> captor = ArgumentCaptor.forClass(SysNotice.class);
        verify(noticeService).insertNotice(captor.capture());
        SysNotice notice = captor.getValue();
        assertEquals("1", notice.getNoticeType());
        assertEquals("monitor", notice.getCreateBy());
        assertTrue(notice.getNoticeTitle().startsWith("[告警] JVM堆内存使用率"));
        assertTrue(notice.getNoticeContent().contains("资源水位告警"));
    }

    @Test
    @DisplayName("堆未设上限或使用率未达阈值：不告警")
    void skipsHeapWhenUnboundedOrLow()
    {
        // max=0 表示未固定 -Xmx
        Gauge usedLow = gauge(100);
        when(heapUsed.gauges()).thenReturn(Collections.singletonList(usedLow));
        when(heapMax.gauges()).thenReturn(Collections.emptyList());
        assertEquals(0, service.checkAndAlert());

        // 使用率 50% 未达 85%
        Gauge used = gauge(500);
        Gauge max = gauge(1000);
        when(heapUsed.gauges()).thenReturn(Collections.singletonList(used));
        when(heapMax.gauges()).thenReturn(Collections.singletonList(max));
        assertEquals(0, service.checkAndAlert());
        verify(noticeService, never()).insertNotice(any());
    }

    @Test
    @DisplayName("HTTP 5xx 错误率达阈值：告警一条")
    void alertsWhenErrorRateHigh()
    {
        Timer success = timer(90L, "SUCCESS");
        Timer error = timer(10L, "SERVER_ERROR");
        when(httpSearch.timers()).thenReturn(Arrays.asList(success, error));

        assertEquals(1, service.checkAndAlert());

        ArgumentCaptor<SysNotice> captor = ArgumentCaptor.forClass(SysNotice.class);
        verify(noticeService).insertNotice(captor.capture());
        assertTrue(captor.getValue().getNoticeContent().contains("接口错误率告警"));
    }

    @Test
    @DisplayName("样本不足或错误率未达标：不告警")
    void skipsHttpWhenSampleOrRateLow()
    {
        Timer fewSuccess = timer(9L, "SUCCESS");
        Timer fewError = timer(1L, "SERVER_ERROR");
        when(httpSearch.timers()).thenReturn(Arrays.asList(fewSuccess, fewError));
        assertEquals(0, service.checkAndAlert());

        Timer manySuccess = timer(99L, "SUCCESS");
        Timer oneError = timer(1L, "SERVER_ERROR");
        when(httpSearch.timers()).thenReturn(Arrays.asList(manySuccess, oneError));
        assertEquals(0, service.checkAndAlert());
    }

    @Test
    @DisplayName("超卖计数回绕时以当前累计值为增量基线")
    void handlesOversellCounterWrap()
    {
        Counter counter = mock(Counter.class);
        when(counter.count()).thenReturn(30.0);
        when(oversellSearch.counters()).thenReturn(Collections.singletonList(counter));
        // 模拟进程重启前累计 100
        ReflectionTestUtils.setField(service, "lastOversellTotal", 100L);

        assertEquals(1, service.checkAndAlert());
    }

    @Test
    @DisplayName("阈值参数非法时回落默认值，不阻断检查")
    void fallsBackWhenConfigInvalid()
    {
        when(configService.selectConfigByKey(anyString())).thenReturn("not-a-number");
        Gauge used = gauge(900);
        Gauge max = gauge(1000);
        when(heapUsed.gauges()).thenReturn(Collections.singletonList(used));
        when(heapMax.gauges()).thenReturn(Collections.singletonList(max));

        assertEquals(1, service.checkAndAlert());
    }

    @Test
    @DisplayName("告警标题超过 50 字截断，发送异常被吞掉")
    void truncatesTitleAndSwallowsSendFailure()
    {
        doThrow(new IllegalStateException("db down")).when(noticeService).insertNotice(any());
        String longTitle = "x".repeat(80);

        ReflectionTestUtils.invokeMethod(service, "sendAlert", longTitle, "<p>content</p>");

        ArgumentCaptor<SysNotice> captor = ArgumentCaptor.forClass(SysNotice.class);
        verify(noticeService).insertNotice(captor.capture());
        assertEquals(50, captor.getValue().getNoticeTitle().length());
    }

    private Gauge gauge(double value)
    {
        Gauge gauge = mock(Gauge.class);
        when(gauge.value()).thenReturn(value);
        return gauge;
    }

    private Timer timer(long count, String outcome)
    {
        Meter.Id id = mock(Meter.Id.class);
        when(id.getTag("outcome")).thenReturn(outcome);
        Timer timer = mock(Timer.class);
        when(timer.count()).thenReturn(count);
        when(timer.getId()).thenReturn(id);
        return timer;
    }
}
