package com.yu.common.filter;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 防盗链过滤器单元测试：初始化白名单、缺失/非法/合法 Referer 分支。
 */
class RefererFilterTest
{
    private RefererFilter initFilter(String domains) throws Exception
    {
        FilterConfig config = mock(FilterConfig.class);
        when(config.getInitParameter("allowedDomains")).thenReturn(domains);
        RefererFilter filter = new RefererFilter();
        filter.init(config);
        return filter;
    }

    @Test
    @DisplayName("init：按逗号拆分允许域名")
    void initSplitsAllowedDomains() throws Exception
    {
        RefererFilter filter = initFilter("a.example.com,b.example.com");
        assertTrue(filter.allowedDomains.contains("a.example.com"));
        assertTrue(filter.allowedDomains.contains("b.example.com"));
    }

    @Test
    @DisplayName("doFilter：缺失或空 Referer 返回 403 且不放行")
    void missingOrEmptyRefererForbidden() throws Exception
    {
        RefererFilter filter = initFilter("a.example.com");

        HttpServletRequest req1 = mock(HttpServletRequest.class);
        HttpServletResponse resp1 = mock(HttpServletResponse.class);
        FilterChain chain1 = mock(FilterChain.class);
        when(req1.getHeader("Referer")).thenReturn(null);
        filter.doFilter(req1, resp1, chain1);
        verify(resp1).sendError(eq(HttpServletResponse.SC_FORBIDDEN),
                eq("Access denied: Referer header is required"));
        verify(chain1, never()).doFilter(req1, resp1);

        HttpServletRequest req2 = mock(HttpServletRequest.class);
        HttpServletResponse resp2 = mock(HttpServletResponse.class);
        FilterChain chain2 = mock(FilterChain.class);
        when(req2.getHeader("Referer")).thenReturn("");
        filter.doFilter(req2, resp2, chain2);
        verify(resp2).sendError(eq(HttpServletResponse.SC_FORBIDDEN),
                eq("Access denied: Referer header is required"));
        verify(chain2, never()).doFilter(req2, resp2);
    }

    @Test
    @DisplayName("doFilter：Referer 命中白名单时放行")
    void allowedRefererPassesThrough() throws Exception
    {
        RefererFilter filter = initFilter("a.example.com,b.example.com");
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        when(req.getHeader("Referer")).thenReturn("https://b.example.com/page");

        filter.doFilter(req, resp, chain);

        verify(chain).doFilter(req, resp);
        verify(resp, never()).sendError(org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    @DisplayName("doFilter：白名单外 Referer 返回 403 并回显来源")
    void disallowedRefererForbidden() throws Exception
    {
        RefererFilter filter = initFilter("a.example.com");
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        when(req.getHeader("Referer")).thenReturn("https://evil.test/x");

        filter.doFilter(req, resp, chain);

        verify(resp).sendError(HttpServletResponse.SC_FORBIDDEN,
                "Access denied: Referer 'https://evil.test/x' is not allowed");
        verify(chain, never()).doFilter(req, resp);
    }

    @Test
    @DisplayName("destroy：空实现可安全调用")
    void destroyIsSafe()
    {
        new RefererFilter().destroy();
    }
}
