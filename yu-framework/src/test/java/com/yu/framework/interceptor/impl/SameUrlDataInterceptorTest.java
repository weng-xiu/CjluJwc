package com.yu.framework.interceptor.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.BufferedReader;
import java.io.StringReader;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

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
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.common.annotation.RepeatSubmit;
import com.yu.common.constant.CacheConstants;
import com.yu.common.core.redis.RedisCache;
import com.yu.common.filter.RepeatedlyRequestWrapper;

/**
 * 同 URL 重复提交拦截测试（G5 覆盖率爬坡 · V6.38 · yu-framework）。
 *
 * <p>重复提交会造成重复选课、重复缴费等真实副作用，锁定：① 同 URL 无缓存 → 放行并写入「参数 + 时间」快照（interval 毫秒 TTL）；
 * ② 同 URL 同参数且在间隔内 → 判重复；③ 参数不同或已超间隔 → 放行并刷新快照；
 * ④ 有请求体时以 body 为准，无请求体时退回参数表 JSON；⑤ 令牌头参与缓存键，缺失时仅用 URL。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SameUrlDataInterceptorTest
{
    private static final String URL = "/tpm/enroll/enroll";

    private static final String HEADER = "Authorization";

    private static final String TOKEN = "token-abc";

    private static final int INTERVAL = 10000;

    @Mock
    private RedisCache redisCache;

    @InjectMocks
    private SameUrlDataInterceptor interceptor;

    private RepeatSubmit annotation;

    @BeforeEach
    void setUp()
    {
        ReflectionTestUtils.setField(interceptor, "header", HEADER);
        annotation = mock(RepeatSubmit.class);
        when(annotation.interval()).thenReturn(INTERVAL);
    }

    @Test
    @DisplayName("首次提交放行并按 interval 毫秒写入快照")
    void firstSubmitPassesAndCaches()
    {
        MockHttpServletRequest request = request();
        when(redisCache.getCacheObject(any())).thenReturn(null);

        assertFalse(interceptor.isRepeatSubmit(request, annotation));

        ArgumentCaptor<Object> value = ArgumentCaptor.forClass(Object.class);
        verify(redisCache).setCacheObject(eq(CacheConstants.REPEAT_SUBMIT_KEY + URL + TOKEN),
                value.capture(), eq(INTERVAL), eq(TimeUnit.MILLISECONDS));
        Map<?, ?> cached = (Map<?, ?>) value.getValue();
        assertTrue(cached.containsKey(URL));
        Map<?, ?> data = (Map<?, ?>) cached.get(URL);
        assertEquals(interceptor.REPEAT_PARAMS, data.keySet().stream().filter("repeatParams"::equals).findFirst().orElse(null));
        assertEquals(paramsOf(request), data.get(interceptor.REPEAT_PARAMS));
    }

    @Test
    @DisplayName("同参数且在间隔内判为重复提交")
    void sameParamsWithinIntervalIsRepeat()
    {
        MockHttpServletRequest request = request();
        when(redisCache.getCacheObject(any())).thenReturn(cacheOf(paramsOf(request), System.currentTimeMillis() - 100));

        assertTrue(interceptor.isRepeatSubmit(request, annotation));
        verify(redisCache, never()).setCacheObject(any(), any(), any(Integer.class), any());
    }

    @Test
    @DisplayName("参数不同不判重复，并刷新快照")
    void differentParamsPasses()
    {
        MockHttpServletRequest request = request();
        when(redisCache.getCacheObject(any())).thenReturn(cacheOf("{\"other\":[1]}", System.currentTimeMillis() - 100));

        assertFalse(interceptor.isRepeatSubmit(request, annotation));
        verify(redisCache).setCacheObject(any(), any(), eq(INTERVAL), eq(TimeUnit.MILLISECONDS));
    }

    @Test
    @DisplayName("同参数但超出间隔不判重复")
    void expiredIntervalPasses()
    {
        MockHttpServletRequest request = request();
        when(redisCache.getCacheObject(any()))
                .thenReturn(cacheOf(paramsOf(request), System.currentTimeMillis() - INTERVAL - 1000));

        assertFalse(interceptor.isRepeatSubmit(request, annotation));
    }

    @Test
    @DisplayName("有请求体时以 body 为准判重")
    void usesBodyWhenWrapperPresent() throws Exception
    {
        MockHttpServletRequest original = new MockHttpServletRequest("POST", URL);
        original.setRequestURI(URL);
        original.addHeader(HEADER, TOKEN);
        original.setContent("{\"studentId\":500}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        RepeatedlyRequestWrapper wrapper = new RepeatedlyRequestWrapper(original,
                new org.springframework.mock.web.MockHttpServletResponse());
        when(redisCache.getCacheObject(any()))
                .thenReturn(cacheOf("{\"studentId\":500}", System.currentTimeMillis() - 100));

        assertTrue(interceptor.isRepeatSubmit(wrapper, annotation));
    }

    @Test
    @DisplayName("令牌头缺失时缓存键只含 URL")
    void fallsBackToUrlWithoutHeader()
    {
        MockHttpServletRequest request = request();
        request.removeHeader(HEADER);
        when(redisCache.getCacheObject(any())).thenReturn(null);

        assertFalse(interceptor.isRepeatSubmit(request, annotation));

        verify(redisCache).setCacheObject(eq(CacheConstants.REPEAT_SUBMIT_KEY + URL), any(), eq(INTERVAL),
                eq(TimeUnit.MILLISECONDS));
    }

    private MockHttpServletRequest request()
    {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", URL);
        request.setRequestURI(URL);
        request.addHeader(HEADER, TOKEN);
        request.setParameter("offeringId", "1001");
        return request;
    }

    private String paramsOf(MockHttpServletRequest request)
    {
        return com.alibaba.fastjson2.JSON.toJSONString(request.getParameterMap());
    }

    private Map<String, Object> cacheOf(String params, long time)
    {
        Map<String, Object> data = new HashMap<>();
        data.put("repeatParams", params);
        data.put("repeatTime", time);
        Map<String, Object> cache = new HashMap<>();
        cache.put(URL, data);
        return cache;
    }
}
