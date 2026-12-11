package com.yu.framework.aspectj;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.yu.common.annotation.RateLimiter;
import com.yu.common.enums.LimitType;
import com.yu.common.exception.ServiceException;

/**
 * 限流切面测试（G5 覆盖率爬坡 · V6.38 · yu-framework）。
 *
 * <p>限流阈值直接决定压测时可用的保护语义，锁定：① 缓存计数超过阈值必须拒绝且文案固定；
 * ② 计数为 null（脚本异常）同样拒绝；③ Redis 抛非业务异常转「服务器限流异常」；④ 业务异常原样上抛；
 * ⑤ 组合键 = 注解 key +（IP 类型时追加来源 IP）+ 全限定类名 + 方法名。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RateLimiterAspectTest
{
    private static final int TIME = 10;

    private static final int COUNT = 5;

    @Mock
    private RedisTemplate<Object, Object> redisTemplate;

    @Mock
    private RedisScript<Long> limitScript;

    private RateLimiterAspect aspect;

    private JoinPoint joinPoint;

    private RateLimiter annotation;

    @BeforeEach
    void setUp()
    {
        aspect = new RateLimiterAspect();
        aspect.setRedisTemplate1(redisTemplate);
        aspect.setLimitScript(limitScript);

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/tpm/enroll/enroll");
        request.setRemoteAddr("10.1.2.3");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        MethodSignature signature = mock(MethodSignature.class);
        try
        {
            Method method = Target.class.getDeclaredMethod("submit");
            when(signature.getMethod()).thenReturn(method);
        }
        catch (NoSuchMethodException e)
        {
            throw new IllegalStateException(e);
        }
        joinPoint = mock(JoinPoint.class);
        when(joinPoint.getSignature()).thenReturn(signature);

        annotation = mock(RateLimiter.class);
        when(annotation.key()).thenReturn("rate:");
        when(annotation.time()).thenReturn(TIME);
        when(annotation.count()).thenReturn(COUNT);
        when(annotation.limitType()).thenReturn(LimitType.IP);
    }

    @AfterEach
    void tearDown()
    {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    @DisplayName("计数未超阈值时放行")
    void passesWhenUnderLimit() throws Throwable
    {
        when(redisTemplate.execute(any(RedisScript.class), anyList(), any(), any())).thenReturn(1L);

        aspect.doBefore(joinPoint, annotation);

        verify(redisTemplate).execute(eq(limitScript), eq(Arrays.asList("rate:10.1.2.3-com.yu.framework.aspectj.RateLimiterAspectTest$Target-submit")),
                eq(COUNT), eq(TIME));
    }

    @Test
    @DisplayName("计数超过阈值抛限流异常")
    void rejectsWhenOverLimit()
    {
        when(redisTemplate.execute(any(RedisScript.class), anyList(), any(), any())).thenReturn(6L);

        ServiceException exception = assertThrows(ServiceException.class, () -> aspect.doBefore(joinPoint, annotation));
        assertEquals("访问过于频繁，请稍候再试", exception.getMessage());
    }

    @Test
    @DisplayName("计数为 null 时同样拒绝")
    void rejectsWhenCounterMissing()
    {
        when(redisTemplate.execute(any(RedisScript.class), anyList(), any(), any())).thenReturn(null);

        assertThrows(ServiceException.class, () -> aspect.doBefore(joinPoint, annotation));
    }

    @Test
    @DisplayName("Redis 非业务异常转服务器限流异常")
    void wrapsInfrastructureFailure()
    {
        when(redisTemplate.execute(any(RedisScript.class), anyList(), any(), any()))
                .thenThrow(new IllegalStateException("redis down"));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> aspect.doBefore(joinPoint, annotation));
        assertEquals("服务器限流异常，请稍候再试", exception.getMessage());
    }

    @Test
    @DisplayName("业务异常原样上抛")
    void keepsServiceException()
    {
        when(redisTemplate.execute(any(RedisScript.class), anyList(), any(), any()))
                .thenThrow(new ServiceException("额度已用尽"));

        ServiceException exception = assertThrows(ServiceException.class, () -> aspect.doBefore(joinPoint, annotation));
        assertEquals("额度已用尽", exception.getMessage());
    }

    @Test
    @DisplayName("默认类型不追加 IP，组合键为 key+类名+方法名")
    void buildsKeyWithoutIpForDefaultType()
    {
        when(annotation.limitType()).thenReturn(LimitType.DEFAULT);

        String key = aspect.getCombineKey(annotation, joinPoint);

        assertEquals("rate:com.yu.framework.aspectj.RateLimiterAspectTest$Target-submit", key);
    }

    @Test
    @DisplayName("IP 类型组合键包含来源 IP")
    void buildsKeyWithIp()
    {
        String key = aspect.getCombineKey(annotation, joinPoint);

        assertTrue(key.contains("10.1.2.3"));
        assertTrue(key.startsWith("rate:"));
        assertTrue(key.endsWith("Target-submit"));
    }

    /** 用于取方法名的目标类 */
    static class Target
    {
        public void submit()
        {
            // 仅作为切点方法签名载体
        }
    }
}
