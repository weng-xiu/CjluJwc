package com.yu.common.filter;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * XSS 过滤器测试（V8.21 覆盖率爬坡 · yu-common）：锁定排除清单解析、GET/DELETE 放行、
 * 路径匹配排除与 POST 请求包装。Servlet 对象全部 Mock，不启容器。
 */
class XssFilterTest
{
    @Test
    @DisplayName("初始化按逗号拆分排除路径，空参数保持空清单")
    void initParsesExcludes() throws Exception
    {
        FilterConfig config = mock(FilterConfig.class);
        when(config.getInitParameter("excludes")).thenReturn("/a/*,/b");
        XssFilter filter = new XssFilter();
        filter.init(config);
        assertTrue(filter.excludes.contains("/a/*"));
        assertTrue(filter.excludes.contains("/b"));

        FilterConfig emptyConfig = mock(FilterConfig.class);
        when(emptyConfig.getInitParameter("excludes")).thenReturn("");
        XssFilter emptyFilter = new XssFilter();
        emptyFilter.init(emptyConfig);
        assertTrue(emptyFilter.excludes.isEmpty());
    }

    @Test
    @DisplayName("GET、DELETE 与未取到方法的请求直接放行不包装")
    void getAndDeleteRequestsPassThrough() throws Exception
    {
        for (String method : new String[] { "GET", "DELETE", null })
        {
            FilterChain chain = mock(FilterChain.class);
            HttpServletRequest request = mock(HttpServletRequest.class);
            HttpServletResponse response = mock(HttpServletResponse.class);
            when(request.getMethod()).thenReturn(method);
            new XssFilter().doFilter(request, response, chain);
            verify(chain).doFilter(request, response);
        }
    }

    @Test
    @DisplayName("命中排除路径的 POST 请求直接放行")
    void excludedPathPassesThrough() throws Exception
    {
        FilterConfig config = mock(FilterConfig.class);
        when(config.getInitParameter("excludes")).thenReturn("/a/*");
        XssFilter filter = new XssFilter();
        filter.init(config);

        FilterChain chain = mock(FilterChain.class);
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(request.getMethod()).thenReturn("POST");
        when(request.getServletPath()).thenReturn("/a/b");

        filter.doFilter(request, response, chain);
        verify(chain).doFilter(request, response);
    }

    @Test
    @DisplayName("未排除的 POST 请求以 XSS 包装请求继续执行过滤链")
    void postRequestIsWrapped() throws Exception
    {
        FilterChain chain = mock(FilterChain.class);
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(request.getMethod()).thenReturn("POST");
        when(request.getServletPath()).thenReturn("/system/user");

        new XssFilter().doFilter(request, response, chain);

        ArgumentCaptor<ServletRequest> captor = ArgumentCaptor.forClass(ServletRequest.class);
        verify(chain).doFilter(captor.capture(), eq(response));
        assertInstanceOf(XssHttpServletRequestWrapper.class, captor.getValue());
        verify(chain, never()).doFilter(request, response);
    }
}
