package com.yu.common.utils.file;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mockStatic;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedStatic;

import com.sun.net.httpserver.HttpServer;
import com.yu.common.config.RuoYiConfig;

/**
 * 图片工具测试（V8.21 覆盖率爬坡 · yu-common）：锁定本地 profile 文件读取、HTTP 地址读取与
 * 异常时返回 null 的容错行为。本地读写用临时目录，HTTP 用本机回环桩服务。
 */
class ImageUtilsTest
{
    @TempDir
    Path tempDir;

    @Test
    @DisplayName("读取本地资源：按 profile 拼接路径并返回字节")
    void readLocalImageUnderProfile() throws Exception
    {
        Path uploadDir = Files.createDirectories(tempDir.resolve("upload"));
        byte[] content = new byte[] { 1, 2, 3, 4, 5 };
        Files.write(uploadDir.resolve("a.png"), content);

        try (MockedStatic<RuoYiConfig> config = mockStatic(RuoYiConfig.class))
        {
            config.when(RuoYiConfig::getProfile).thenReturn(tempDir.toString());
            assertArrayEquals(content, ImageUtils.getImage("/profile/upload/a.png"));
            try (InputStream in = ImageUtils.getFile("/profile/upload/a.png"))
            {
                assertArrayEquals(content, in.readAllBytes());
            }
        }
    }

    @Test
    @DisplayName("本地文件不存在时容错返回 null")
    void missingLocalImageReturnsNull()
    {
        try (MockedStatic<RuoYiConfig> config = mockStatic(RuoYiConfig.class))
        {
            config.when(RuoYiConfig::getProfile).thenReturn(tempDir.toString());
            assertNull(ImageUtils.getImage("/profile/upload/missing.png"));
            assertNull(ImageUtils.getFile("/profile/upload/missing.png"));
        }
    }

    @Test
    @DisplayName("HTTP 地址通过回环桩服务读取图片字节")
    void readHttpImage() throws Exception
    {
        byte[] content = new byte[] { 9, 8, 7, 6 };
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/img", exchange -> {
            exchange.sendResponseHeaders(200, content.length);
            try (OutputStream os = exchange.getResponseBody())
            {
                os.write(content);
            }
        });
        server.start();
        try
        {
            String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/img";
            assertArrayEquals(content, ImageUtils.getImage(url));
        }
        finally
        {
            server.stop(0);
        }
    }

    @Test
    @DisplayName("非法 HTTP 地址容错返回 null")
    void malformedHttpUrlReturnsNull()
    {
        assertNull(ImageUtils.getImage("http://"));
    }
}
