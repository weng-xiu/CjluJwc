package com.yu.common.utils.http;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.sun.net.httpserver.HttpServer;

/**
 * HttpUtils 的本地回环契约测试。
 *
 * <p>只绑定随机回环端口，不访问外网；GET/POST 的查询串、请求体、内容类型与响应读取
 * 均经过真实 JDK HTTP 实现。异常路径用于确认工具类“返回空串而不抛出”的既有契约。</p>
 */
class HttpUtilsTest
{
    private HttpServer server;
    private String baseUrl;
    private final AtomicReference<String> getQuery = new AtomicReference<>();
    private final AtomicReference<String> getAccept = new AtomicReference<>();
    private final AtomicReference<String> postBody = new AtomicReference<>();
    private final AtomicReference<String> postContentType = new AtomicReference<>();

    @BeforeEach
    void startServer() throws IOException
    {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
        server.createContext("/get", exchange -> {
            getQuery.set(exchange.getRequestURI().getRawQuery());
            getAccept.set(exchange.getRequestHeaders().getFirst("accept"));
            respond(exchange, 200, "get-ok");
        });
        server.createContext("/post", exchange -> {
            postBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            postContentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            respond(exchange, 200, "post-ok");
        });
        server.createContext("/error", exchange -> respond(exchange, 500, "server-error"));
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void stopServer()
    {
        if (server != null)
        {
            server.stop(0);
        }
    }

    @Test
    @DisplayName("GET：空参数不拼问号，非空参数原样附加并读取响应")
    void sendGet_buildsQueryAndReadsResponse()
    {
        assertEquals("get-ok", HttpUtils.sendGet(baseUrl + "/get"));
        assertEquals(null, getQuery.get());
        assertEquals("*/*", getAccept.get());

        assertEquals("get-ok", HttpUtils.sendGet(baseUrl + "/get", "name=zhangsan", StandardCharsets.UTF_8.name()));
        assertEquals("name=zhangsan", getQuery.get());
    }

    @Test
    @DisplayName("GET：HTTP 错误响应按既有契约返回空串")
    void sendGet_httpErrorReturnsEmpty()
    {
        assertEquals("", HttpUtils.sendGet(baseUrl + "/error"));
    }

    @Test
    @DisplayName("GET：非法 URL 被捕获并返回空串")
    void sendGet_invalidUrlReturnsEmpty()
    {
        assertEquals("", HttpUtils.sendGet("not-a-url"));
    }

    @Test
    @DisplayName("POST：真实发送请求体并保留调用方内容类型")
    void sendPost_writesBodyAndHonorsContentType()
    {
        String body = "{\"name\":\"zhangsan\"}";
        assertEquals("post-ok", HttpUtils.sendPost(baseUrl + "/post", body, MediaType.APPLICATION_JSON_VALUE));
        assertEquals(body, postBody.get());
        assertEquals(MediaType.APPLICATION_JSON_VALUE, postContentType.get());
    }

    @Test
    @DisplayName("POST：连接拒绝被捕获并返回空串")
    void sendPost_connectionFailureReturnsEmpty() throws IOException
    {
        int port;
        try (ServerSocket socket = new ServerSocket(0))
        {
            port = socket.getLocalPort();
        }
        assertEquals("", HttpUtils.sendPost("http://127.0.0.1:" + port + "/post", "name=zhangsan"));
    }

    @Test
    @DisplayName("SSL POST：非 HTTPS 地址的类型转换异常返回空串")
    void sendSSLPost_nonHttpsUrlReturnsEmpty()
    {
        assertEquals("", HttpUtils.sendSSLPost(baseUrl + "/post", "name=zhangsan"));
    }

    private static void respond(com.sun.net.httpserver.HttpExchange exchange, int status, String body) throws IOException
    {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream output = exchange.getResponseBody())
        {
            output.write(bytes);
        }
    }

    @Test
    @DisplayName("异常分支：本地无监听端口触发 ConnectException 返回空串")
    void connectFailureReturnsEmpty()
    {
        assertEquals("", HttpUtils.sendGet("http://127.0.0.1:1/closed", "a=1", StandardCharsets.UTF_8.name()));
        assertEquals("", HttpUtils.sendPost("http://127.0.0.1:1/closed", "a=1"));
        assertEquals("", HttpUtils.sendSSLPost("https://127.0.0.1:1/closed", "a=1"));
    }

    @Test
    @DisplayName("异常分支：非法 URL 触发 IOException 返回空串")
    void malformedUrlReturnsEmpty()
    {
        assertEquals("", HttpUtils.sendGet("http ://bad", "", StandardCharsets.UTF_8.name()));
        assertEquals("", HttpUtils.sendSSLPost("https ://bad", "a=1"));
    }
}
