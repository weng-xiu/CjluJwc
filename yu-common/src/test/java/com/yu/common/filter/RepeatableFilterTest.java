package com.yu.common.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;

/**
 * 可重复读请求体过滤器测试：非 HTTP/非 JSON 原样放行，JSON 包装后可重复读取。
 */
class RepeatableFilterTest
{
    private static ServletInputStream stream(byte[] bytes)
    {
        java.io.ByteArrayInputStream bis = new java.io.ByteArrayInputStream(bytes);
        return new ServletInputStream()
        {
            @Override
            public int read()
            {
                return bis.read();
            }

            @Override
            public boolean isFinished()
            {
                return bis.available() == 0;
            }

            @Override
            public boolean isReady()
            {
                return true;
            }

            @Override
            public void setReadListener(ReadListener readListener)
            {
            }
        };
    }

    @Test
    @DisplayName("doFilter：非 HTTP 请求与非 JSON 请求原样透传")
    void passesThroughNonJsonRequests() throws Exception
    {
        RepeatableFilter filter = new RepeatableFilter();
        ServletRequest plainReq = mock(ServletRequest.class);
        ServletResponse plainResp = mock(ServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        filter.doFilter(plainReq, plainResp, chain);
        verify(chain).doFilter(plainReq, plainResp);

        HttpServletRequest formReq = mock(HttpServletRequest.class);
        when(formReq.getContentType()).thenReturn(MediaType.APPLICATION_FORM_URLENCODED_VALUE);
        FilterChain chain2 = mock(FilterChain.class);
        filter.doFilter(formReq, plainResp, chain2);
        verify(chain2).doFilter(formReq, plainResp);
    }

    @Test
    @DisplayName("doFilter：JSON 请求包装为可重复读流，支持 Reader 与 InputStream 读取")
    void wrapsJsonRequestWithRepeatableBody() throws Exception
    {
        RepeatableFilter filter = new RepeatableFilter();
        byte[] body = "{\"name\":\"zhangsan\"}".getBytes(StandardCharsets.UTF_8);
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        when(req.getContentType()).thenReturn("application/json;charset=UTF-8");
        when(req.getInputStream()).thenReturn(stream(body));
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(req, resp, chain);

        ArgumentCaptor<ServletRequest> captor = ArgumentCaptor.forClass(ServletRequest.class);
        verify(chain).doFilter(captor.capture(), eq(resp));
        RepeatedlyRequestWrapper wrapper = assertInstanceOf(RepeatedlyRequestWrapper.class, captor.getValue());

        try (BufferedReader reader = wrapper.getReader())
        {
            assertEquals("{\"name\":\"zhangsan\"}", reader.readLine());
        }
        ServletInputStream first = wrapper.getInputStream();
        assertEquals(body.length, first.available());
        first.setReadListener(null);
        StringBuilder sb = new StringBuilder();
        int ch;
        while ((ch = first.read()) != -1)
        {
            sb.append((char) ch);
        }
        assertEquals("{\"name\":\"zhangsan\"}", sb.toString());

        ServletInputStream second = wrapper.getInputStream();
        assertEquals('{', second.read(), "请求体应可重复读取");
        org.junit.jupiter.api.Assertions.assertFalse(second.isFinished());
        org.junit.jupiter.api.Assertions.assertFalse(second.isReady());
    }

    @Test
    @DisplayName("init/destroy：空实现可安全调用")
    void lifecycleHooksAreSafe() throws Exception
    {
        RepeatableFilter filter = new RepeatableFilter();
        filter.init(null);
        filter.destroy();
        assertSame(filter, filter);
    }
}
