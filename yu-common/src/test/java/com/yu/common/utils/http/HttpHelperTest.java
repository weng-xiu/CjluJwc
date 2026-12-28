package com.yu.common.utils.http;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.ServletRequest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * HttpHelper 请求体读取测试：正常拼接行、读取/关闭异常降级为空串。
 */
class HttpHelperTest
{
    @Test
    @DisplayName("getBodyString：逐行读取并拼接为不换行文本")
    void readsBodyLines() throws IOException
    {
        byte[] bytes = "line1\nline2".getBytes(StandardCharsets.UTF_8);
        ByteArrayInputStream bis = new ByteArrayInputStream(bytes);
        ServletInputStream stream = new ServletInputStream()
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
        ServletRequest request = mock(ServletRequest.class);
        when(request.getInputStream()).thenReturn(stream);

        assertEquals("line1line2", HttpHelper.getBodyString(request));
    }

    @Test
    @DisplayName("getBodyString：读取或关闭抛 IOException 时返回已读取内容（此处为空串）")
    void returnsEmptyOnIoFailure() throws IOException
    {
        ServletRequest request = mock(ServletRequest.class);
        when(request.getInputStream()).thenReturn(new ServletInputStream()
        {
            @Override
            public int read() throws IOException
            {
                throw new IOException("read failed");
            }

            @Override
            public boolean isFinished()
            {
                return false;
            }

            @Override
            public boolean isReady()
            {
                return false;
            }

            @Override
            public void setReadListener(ReadListener readListener)
            {
            }

            @Override
            public void close() throws IOException
            {
                throw new IOException("close failed");
            }
        });

        assertEquals("", HttpHelper.getBodyString(request));
    }
}
