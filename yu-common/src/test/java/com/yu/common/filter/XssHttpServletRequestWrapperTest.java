package com.yu.common.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

/**
 * XSS 请求包装器单元测试：参数清洗、JSON 请求判定与请求体流过滤。
 */
class XssHttpServletRequestWrapperTest
{
    private static ServletInputStream stream(byte[] bytes)
    {
        ByteArrayInputStream delegate = new ByteArrayInputStream(bytes);
        return new ServletInputStream()
        {
            @Override
            public int read()
            {
                return delegate.read();
            }

            @Override
            public boolean isFinished()
            {
                return delegate.available() == 0;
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
    @DisplayName("getParameterValues：逐项清洗 XSS 并 trim")
    void cleansParameterValues()
    {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getParameterValues("name")).thenReturn(new String[] { "<script>alert(1)</script> ", "  bob  " });

        XssHttpServletRequestWrapper wrapper = new XssHttpServletRequestWrapper(request);
        String[] values = wrapper.getParameterValues("name");

        assertEquals(2, values.length);
        assertFalse(values[0].contains("<script>"));
        assertEquals("bob", values[1]);
    }

    @Test
    @DisplayName("getParameterValues：参数不存在时返回 null")
    void nullParameterValues()
    {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getParameterValues("missing")).thenReturn(null);

        assertNull(new XssHttpServletRequestWrapper(request).getParameterValues("missing"));
    }

    @Test
    @DisplayName("isJsonRequest：按 Content-Type 前缀判断（忽略大小写）")
    void detectsJsonRequest()
    {
        HttpServletRequest json = mock(HttpServletRequest.class);
        when(json.getHeader(HttpHeaders.CONTENT_TYPE)).thenReturn("Application/json;charset=UTF-8");
        assertTrue(new XssHttpServletRequestWrapper(json).isJsonRequest());

        HttpServletRequest plain = mock(HttpServletRequest.class);
        when(plain.getHeader(HttpHeaders.CONTENT_TYPE)).thenReturn(MediaType.TEXT_PLAIN_VALUE);
        assertFalse(new XssHttpServletRequestWrapper(plain).isJsonRequest());

        HttpServletRequest none = mock(HttpServletRequest.class);
        when(none.getHeader(HttpHeaders.CONTENT_TYPE)).thenReturn(null);
        assertFalse(new XssHttpServletRequestWrapper(none).isJsonRequest());
    }

    @Test
    @DisplayName("getInputStream：非 JSON 或空体直接返回原输入流")
    void nonJsonOrEmptyBodyReturnsOriginalStream() throws IOException
    {
        ServletInputStream original = stream("plain".getBytes(StandardCharsets.UTF_8));
        HttpServletRequest plain = mock(HttpServletRequest.class);
        when(plain.getHeader(HttpHeaders.CONTENT_TYPE)).thenReturn("text/plain");
        when(plain.getInputStream()).thenReturn(original);
        assertSame(original, new XssHttpServletRequestWrapper(plain).getInputStream());

        ServletInputStream empty = stream(new byte[0]);
        HttpServletRequest jsonEmpty = mock(HttpServletRequest.class);
        when(jsonEmpty.getHeader(HttpHeaders.CONTENT_TYPE)).thenReturn(MediaType.APPLICATION_JSON_VALUE);
        when(jsonEmpty.getInputStream()).thenReturn(empty);
        assertSame(empty, new XssHttpServletRequestWrapper(jsonEmpty).getInputStream());
    }

    @Test
    @DisplayName("getInputStream：JSON 体清洗后以新流返回，支持读取与状态查询")
    void cleansJsonBodyStream() throws IOException
    {
        String body = "{\"name\":\"<script>x</script>ok\"}";
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader(HttpHeaders.CONTENT_TYPE)).thenReturn(MediaType.APPLICATION_JSON_VALUE);
        when(request.getInputStream()).thenReturn(stream(body.getBytes(StandardCharsets.UTF_8)));

        ServletInputStream cleaned = new XssHttpServletRequestWrapper(request).getInputStream();

        assertTrue(cleaned.isReady());
        int available = cleaned.available();
        assertTrue(available > 0);
        cleaned.setReadListener(null);
        StringBuilder sb = new StringBuilder();
        int ch;
        while ((ch = cleaned.read()) != -1)
        {
            sb.append((char) ch);
        }
        assertFalse(sb.toString().contains("<script>"));
        assertTrue(sb.toString().contains("ok"));
        assertTrue(cleaned.isFinished());
    }
}
