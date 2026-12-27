package com.yu.framework.aspectj;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicReference;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.yu.common.annotation.DataSource;
import com.yu.common.enums.DataSourceType;
import com.yu.framework.datasource.DynamicDataSourceContextHolder;

/**
 * 多数据源切换切面测试（G5 覆盖率爬坡 · V8.14 · yu-framework）。
 *
 * <p>数据源切换错误会把后台批处理打到业务主库，造成连接池争抢。锁定：① 方法级注解优先切换；
 * ② 方法未覆盖时取类级注解；③ 无注解沿用默认；④ 业务异常时仍清理线程变量并上抛。</p>
 *
 * @author G5
 */
class DataSourceAspectTest
{
    private final DataSourceAspect aspect = new DataSourceAspect();

    @AfterEach
    void clearThreadLocal()
    {
        DynamicDataSourceContextHolder.clearDataSourceType();
    }

    @Test
    @DisplayName("方法级注解优先切换数据源，执行后清理线程变量")
    void methodLevelAnnotationSwitches() throws Throwable
    {
        AtomicReference<String> duringProceed = new AtomicReference<>();
        ProceedingJoinPoint point = pointOf(MethodLevelService.class, "slave", duringProceed);

        Object result = aspect.around(point);

        assertEquals("result", result);
        assertEquals("SLAVE", duringProceed.get(), "执行期间应处于方法指定的数据源");
        assertNull(DynamicDataSourceContextHolder.getDataSourceType(), "执行后必须清理线程变量");
    }

    @Test
    @DisplayName("类级注解在方法未覆盖时生效")
    void classLevelAnnotationSwitches() throws Throwable
    {
        AtomicReference<String> duringProceed = new AtomicReference<>();
        ProceedingJoinPoint point = pointOf(BatchService.class, "run", duringProceed);

        aspect.around(point);

        assertEquals("BATCH", duringProceed.get());
        assertNull(DynamicDataSourceContextHolder.getDataSourceType());
    }

    @Test
    @DisplayName("无注解时沿用默认数据源，不写入线程变量但仍清理")
    void noAnnotationKeepsDefault() throws Throwable
    {
        AtomicReference<String> duringProceed = new AtomicReference<>();
        ProceedingJoinPoint point = pointOf(PlainService.class, "plain", duringProceed);

        Object result = aspect.around(point);

        assertEquals("result", result);
        assertNull(duringProceed.get(), "无注解不应切换数据源");
        assertNull(DynamicDataSourceContextHolder.getDataSourceType());
    }

    @Test
    @DisplayName("业务方法抛异常时仍清理线程变量并上抛")
    void exceptionStillClears() throws Throwable
    {
        ProceedingJoinPoint point = pointOf(MethodLevelService.class, "slave", new AtomicReference<>());
        RuntimeException boom = new RuntimeException("boom");
        when(point.proceed()).thenThrow(boom);

        RuntimeException actual = assertThrows(RuntimeException.class, () -> aspect.around(point));

        assertSame(boom, actual);
        assertNull(DynamicDataSourceContextHolder.getDataSourceType());
    }

    private ProceedingJoinPoint pointOf(Class<?> type, String methodName, AtomicReference<String> duringProceed)
            throws Throwable
    {
        Method method = type.getMethod(methodName);
        MethodSignature signature = mock(MethodSignature.class);
        when(signature.getMethod()).thenReturn(method);
        when(signature.getDeclaringType()).thenReturn(type);
        ProceedingJoinPoint point = mock(ProceedingJoinPoint.class);
        when(point.getSignature()).thenReturn(signature);
        when(point.proceed()).thenAnswer(invocation -> {
            duringProceed.set(DynamicDataSourceContextHolder.getDataSourceType());
            return "result";
        });
        return point;
    }

    static class PlainService
    {
        public void plain()
        {
        }
    }

    @DataSource(DataSourceType.BATCH)
    static class BatchService
    {
        public void run()
        {
        }
    }

    static class MethodLevelService
    {
        @DataSource(DataSourceType.SLAVE)
        public void slave()
        {
        }
    }
}
