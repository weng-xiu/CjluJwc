package com.yu.common.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.concurrent.atomic.AtomicReference;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import com.yu.common.utils.log.MdcUtils;

/**
 * 链路追踪过滤器单元测试：上游透传清洗、超长截断、非法字符回退生成、已存在上下文跳过与结束清理。
 */
class TraceIdFilterTest
{
    @AfterEach
    void cleanupMdc()
    {
        MDC.clear();
    }

    @Test
    @DisplayName("无上游 traceId 时生成 16 位并回写响应头，结束后清理 MDC")
    void generatesTraceIdAndClearsAfterChain() throws Exception
    {
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        AtomicReference<String> inChain = new AtomicReference<>();
        when(req.getHeader(MdcUtils.TRACE_ID_HEADER)).thenReturn(null);
        org.mockito.Mockito.doAnswer(inv -> {
            inChain.set(MDC.get(MdcUtils.TRACE_ID));
            return null;
        }).when(chain).doFilter(req, resp);

        new TraceIdFilter().doFilter(req, resp, chain);

        String traceId = inChain.get();
        assertNotNull(traceId);
        assertEquals(16, traceId.length());
        verify(resp).setHeader(MdcUtils.TRACE_ID_HEADER, traceId);
        assertNull(MDC.get(MdcUtils.TRACE_ID), "请求结束必须清理 traceId 防止线程复用串号");
    }

    @Test
    @DisplayName("上游 traceId 清洗非法字符并按 32 位截断")
    void sanitizesAndTruncatesIncomingTraceId() throws Exception
    {
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        when(req.getHeader(MdcUtils.TRACE_ID_HEADER)).thenReturn("abc-123_XYZ");
        new TraceIdFilter().doFilter(req, resp, chain);
        verify(resp).setHeader(MdcUtils.TRACE_ID_HEADER, "abc-123XYZ");

        String longId = "a".repeat(40) + "!@#";
        HttpServletRequest req2 = mock(HttpServletRequest.class);
        HttpServletResponse resp2 = mock(HttpServletResponse.class);
        FilterChain chain2 = mock(FilterChain.class);
        when(req2.getHeader(MdcUtils.TRACE_ID_HEADER)).thenReturn(longId);
        new TraceIdFilter().doFilter(req2, resp2, chain2);
        verify(resp2).setHeader(MdcUtils.TRACE_ID_HEADER, "a".repeat(32));
    }

    @Test
    @DisplayName("上游 traceId 清洗后为空时回退生成新值")
    void blankAfterSanitizeFallsBackToGenerate() throws Exception
    {
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        when(req.getHeader(MdcUtils.TRACE_ID_HEADER)).thenReturn("///!!!");
        new TraceIdFilter().doFilter(req, resp, chain);
        verify(resp).setHeader(org.mockito.ArgumentMatchers.eq(MdcUtils.TRACE_ID_HEADER),
                org.mockito.ArgumentMatchers.argThat(v -> v != null && v.length() == 16));
    }

    @Test
    @DisplayName("已存在 traceId 时直接放行且不覆盖、不清理")
    void existingTraceIdSkipsFilter() throws Exception
    {
        MDC.put(MdcUtils.TRACE_ID, "pre-existing");
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);

        new TraceIdFilter().doFilter(req, resp, chain);

        verify(chain).doFilter(req, resp);
        verify(resp, never()).setHeader(anyString(), anyString());
        assertEquals("pre-existing", MDC.get(MdcUtils.TRACE_ID));
    }

    @Test
    @DisplayName("非 HTTP 请求响应也可执行，并在结束时恢复父 MDC 其他键")
    void nonHttpRequestAndRestoresParentContext() throws Exception
    {
        MDC.put("bizKey", "keep-me");
        ServletRequest req = mock(ServletRequest.class);
        ServletResponse resp = mock(ServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        AtomicReference<String> inChain = new AtomicReference<>();
        org.mockito.Mockito.doAnswer(inv -> {
            inChain.set(MDC.get(MdcUtils.TRACE_ID));
            assertEquals("keep-me", MDC.get("bizKey"));
            return null;
        }).when(chain).doFilter(req, resp);

        new TraceIdFilter().doFilter(req, resp, chain);

        assertNotNull(inChain.get());
        assertNull(MDC.get(MdcUtils.TRACE_ID));
        assertEquals("keep-me", MDC.get("bizKey"), "父上下文内容应在请求结束后恢复");
    }
}
