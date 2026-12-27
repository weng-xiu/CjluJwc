package com.yu.web.sso;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

/**
 * F8 第三方免登 HTTP 客户端测试：基于本地 HttpServer 验证 GET/POST、请求头与非 2xx 判定。
 */
class SsoHttpClientTest
{
    private HttpServer server;

    private String baseUrl;

    private final AtomicReference<String> lastHeader = new AtomicReference<>();

    private final AtomicReference<String> lastBody = new AtomicReference<>();

    @BeforeEach
    void setUp() throws IOException
    {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/ok", exchange ->
        {
            lastHeader.set(exchange.getRequestHeaders().getFirst("X-Test"));
            lastBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] body = "{\"ok\":true}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.createContext("/fail", exchange ->
        {
            exchange.sendResponseHeaders(500, -1);
            exchange.close();
        });
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void tearDown()
    {
        server.stop(0);
    }

    @Test
    @DisplayName("GET 成功返回响应体，非 2xx 抛异常")
    void getHandlesSuccessAndFailure()
    {
        SsoHttpClient client = new SsoHttpClient();

        assertEquals("{\"ok\":true}", client.get(baseUrl + "/ok"));
        IllegalStateException error = assertThrows(IllegalStateException.class, () -> client.get(baseUrl + "/fail"));
        assertTrue(error.getMessage().contains("500"));
    }

    @Test
    @DisplayName("带请求头 GET 与 JSON POST 均透传请求头与请求体")
    void getWithHeadersAndPostJson()
    {
        SsoHttpClient client = new SsoHttpClient();

        client.get(baseUrl + "/ok", Map.of("X-Test", "get-header"));
        assertEquals("get-header", lastHeader.get());

        client.postJson(baseUrl + "/ok", "{\"code\":\"c1\"}", Map.of("X-Test", "post-header"));
        assertEquals("post-header", lastHeader.get());
        assertEquals("{\"code\":\"c1\"}", lastBody.get());
    }

    @Test
    @DisplayName("非法地址包装为可读异常")
    void invalidUrlIsWrapped()
    {
        SsoHttpClient client = new SsoHttpClient();
        IllegalStateException error = assertThrows(IllegalStateException.class, () -> client.get("://bad-url"));
        assertTrue(error.getMessage().contains("第三方免登请求失败"));
    }
}
