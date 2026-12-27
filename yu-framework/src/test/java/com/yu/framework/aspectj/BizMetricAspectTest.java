package com.yu.framework.aspectj;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;

import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.common.annotation.BizMetric;
import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.monitor.BizMetrics;

/**
 * 业务埋点切面测试（G5 覆盖率爬坡 · V8.14 · yu-framework）。
 *
 * <p>埋点决定选课/审核等核心动作的 P95/P99 与成功率观测。锁定：① 非 AjaxResult 返回值按成功；
 * ② AjaxResult 依据 code==200 判成败；③ code 缺失或非数字判失败；④ 业务异常计失败并原样上抛；
 * ⑤ 指标写入自身异常被吞掉，绝不影响业务返回。</p>
 *
 * @author G5
 */
class BizMetricAspectTest
{
    private static final String EVENT = "selection";

    private BizMetrics bizMetrics;

    private BizMetricAspect aspect;

    private ProceedingJoinPoint joinPoint;

    private BizMetric bizMetric;

    @BeforeEach
    void setUp()
    {
        bizMetrics = mock(BizMetrics.class);
        aspect = new BizMetricAspect();
        ReflectionTestUtils.setField(aspect, "bizMetrics", bizMetrics);
        joinPoint = mock(ProceedingJoinPoint.class);
        bizMetric = mock(BizMetric.class);
        when(bizMetric.value()).thenReturn(EVENT);
    }

    @Test
    @DisplayName("非 AjaxResult 返回值按成功计入指标，并原样返回")
    void nonAjaxResultTreatedAsSuccess() throws Throwable
    {
        when(joinPoint.proceed()).thenReturn("result");

        Object result = aspect.around(joinPoint, bizMetric);

        assertEquals("result", result);
        verify(bizMetrics).record(eq(EVENT), eq(true), any(Duration.class));
    }

    @Test
    @DisplayName("AjaxResult code=200 计为成功，其余 code 计为失败")
    void ajaxResultSuccessByCode() throws Throwable
    {
        AjaxResult ok = AjaxResult.success();
        AjaxResult fail = AjaxResult.error("业务失败");
        when(joinPoint.proceed()).thenReturn(ok, fail);

        assertSame(ok, aspect.around(joinPoint, bizMetric));
        assertSame(fail, aspect.around(joinPoint, bizMetric));

        verify(bizMetrics).record(eq(EVENT), eq(true), any(Duration.class));
        verify(bizMetrics).record(eq(EVENT), eq(false), any(Duration.class));
    }

    @Test
    @DisplayName("AjaxResult 缺 code 或 code 非数字时计为失败")
    void ajaxResultWithoutParsableCodeTreatedAsFailure() throws Throwable
    {
        AjaxResult missingCode = new AjaxResult();
        AjaxResult stringCode = new AjaxResult();
        stringCode.put(AjaxResult.CODE_TAG, "unknown");
        when(joinPoint.proceed()).thenReturn(missingCode, stringCode);

        assertSame(missingCode, aspect.around(joinPoint, bizMetric));
        assertSame(stringCode, aspect.around(joinPoint, bizMetric));

        verify(bizMetrics, times(2)).record(eq(EVENT), eq(false), any(Duration.class));
    }

    @Test
    @DisplayName("业务方法抛异常时计为失败并继续上抛原异常")
    void exceptionRecordsFailureAndRethrows() throws Throwable
    {
        IllegalStateException boom = new IllegalStateException("boom");
        when(joinPoint.proceed()).thenThrow(boom);

        IllegalStateException actual = assertThrows(IllegalStateException.class,
                () -> aspect.around(joinPoint, bizMetric));

        assertSame(boom, actual);
        verify(bizMetrics).record(eq(EVENT), eq(false), any(Duration.class));
    }

    @Test
    @DisplayName("指标写入自身异常被吞掉，不影响业务返回")
    void metricFailureIsSwallowed() throws Throwable
    {
        when(joinPoint.proceed()).thenReturn("result");
        doThrow(new RuntimeException("metrics down"))
                .when(bizMetrics).record(anyString(), anyBoolean(), any());

        Object result = aspect.around(joinPoint, bizMetric);

        assertEquals("result", result);
    }
}
