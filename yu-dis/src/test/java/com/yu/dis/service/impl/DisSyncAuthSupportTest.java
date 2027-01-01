package com.yu.dis.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.yu.dis.domain.DisExternalSystem;

/**
 * {@link DisSyncAuthSupport} 鉴权头注入单测（V8.33 覆盖率增强）：用本地 HttpServer 走真实 OAuth2 令牌交换。
 */
class DisSyncAuthSupportTest {

    private HttpServer server;

    private String baseUrl;

    private final AtomicInteger tokenCalls = new AtomicInteger();

    private final List<String> tokenBodies = new CopyOnWriteArrayList<>();

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", this::handle);
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
        tokenCalls.set(0);
        tokenBodies.clear();
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private void handle(HttpExchange exchange) throws IOException {
        tokenCalls.incrementAndGet();
        try (InputStream in = exchange.getRequestBody()) {
            tokenBodies.add(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        String path = exchange.getRequestURI().getPath();
        int status = 200;
        String body;
        if (path.equals("/500")) {
            status = 500;
            body = "err";
        } else if (path.equals("/empty")) {
            body = "{}";
        } else if (path.equals("/null")) {
            body = "null";
        } else if (path.equals("/okshort")) {
            body = "{\"access_token\":\"tk-short\",\"expires_in\":10}";
        } else {
            body = "{\"access_token\":\"tk-ok\",\"expires_in\":3600}";
        }
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private DisExternalSystem system(Long id, String authType, String authConfig) {
        DisExternalSystem system = new DisExternalSystem();
        system.setSystemId(id);
        system.setAuthType(authType);
        system.setAuthConfig(authConfig);
        return system;
    }

    private HttpRequest.Builder builder() {
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1/test")).GET();
    }

    @Test
    @DisplayName("无系统 / 未配置认证类型 / NONE 时不注入鉴权头")
    void skipsNoAuth() throws Exception {
        HttpRequest.Builder b1 = builder();
        DisSyncAuthSupport.applyAuthHeaders(b1, null, 5);
        assertTrue(b1.build().headers().map().isEmpty());

        HttpRequest.Builder b2 = builder();
        DisSyncAuthSupport.applyAuthHeaders(b2, system(1L, null, null), 5);
        assertTrue(b2.build().headers().map().isEmpty());

        HttpRequest.Builder b3 = builder();
        DisSyncAuthSupport.applyAuthHeaders(b3, system(2L, "none", null), 5);
        assertTrue(b3.build().headers().map().isEmpty());
    }

    @Test
    @DisplayName("TOKEN：配置缺失/空白不注入；默认头名/空前缀与自定义头名/前缀")
    void tokenVariants() throws Exception {
        HttpRequest.Builder noCfg = builder();
        DisSyncAuthSupport.applyAuthHeaders(noCfg, system(10L, "TOKEN", null), 5);
        assertFalse(noCfg.build().headers().firstValue("authorization").isPresent());

        HttpRequest.Builder blankCfg = builder();
        DisSyncAuthSupport.applyAuthHeaders(blankCfg, system(11L, "TOKEN", "   "), 5);
        assertFalse(blankCfg.build().headers().firstValue("authorization").isPresent());

        HttpRequest.Builder defaults = builder();
        DisSyncAuthSupport.applyAuthHeaders(defaults, system(12L, "token", "{\"token\":\"abc\"}"), 5);
        assertEquals("abc", defaults.build().headers().firstValue("authorization").orElse(""));

        HttpRequest.Builder custom = builder();
        DisSyncAuthSupport.applyAuthHeaders(custom,
                system(13L, "TOKEN", "{\"headerName\":\"X-Tok\",\"tokenPrefix\":\"Bearer\",\"token\":\"abc\"}"), 5);
        assertEquals("Bearer abc", custom.build().headers().firstValue("x-tok").orElse(""));
    }

    @Test
    @DisplayName("BASIC：缺失配置或用户名为空跳过，密码为空按空串拼接")
    void basicVariants() throws Exception {
        HttpRequest.Builder noCfg = builder();
        DisSyncAuthSupport.applyAuthHeaders(noCfg, system(20L, "BASIC", null), 5);
        assertFalse(noCfg.build().headers().firstValue("authorization").isPresent());

        HttpRequest.Builder noUser = builder();
        DisSyncAuthSupport.applyAuthHeaders(noUser, system(21L, "BASIC", "{\"password\":\"p\"}"), 5);
        assertFalse(noUser.build().headers().firstValue("authorization").isPresent());

        HttpRequest.Builder noPass = builder();
        DisSyncAuthSupport.applyAuthHeaders(noPass, system(22L, "basic", "{\"username\":\"u\"}"), 5);
        String expected = "Basic " + java.util.Base64.getEncoder()
                .encodeToString("u:".getBytes(StandardCharsets.UTF_8));
        assertEquals(expected, noPass.build().headers().firstValue("authorization").orElse(""));
    }

    @Test
    @DisplayName("OAUTH2：配置缺失直接抛出明确异常")
    void oauth2MissingConfig() {
        Exception nullCfg = assertThrows(Exception.class,
                () -> DisSyncAuthSupport.applyAuthHeaders(builder(), system(30L, "OAUTH2", null), 5));
        assertTrue(nullCfg.getMessage().contains("配置不完整"));

        Exception noClient = assertThrows(Exception.class,
                () -> DisSyncAuthSupport.applyAuthHeaders(builder(),
                        system(31L, "OAUTH2", "{\"tokenUrl\":\"" + baseUrl + "/ok\"}"), 5));
        assertTrue(noClient.getMessage().contains("配置不完整"));
    }

    @Test
    @DisplayName("OAUTH2：令牌换取的默认值与自定义头/前缀，缓存命中不重复请求")
    void oauth2TokenFlowAndCache() throws Exception {
        String cfgShort = "{\"tokenUrl\":\"" + baseUrl + "/okshort\",\"clientId\":\"cid\",\"headerName\":\"X-Auth\",\"tokenPrefix\":\"\"}";
        HttpRequest.Builder first = builder();
        DisSyncAuthSupport.applyAuthHeaders(first, system(40L, "OAUTH2", cfgShort), 5);
        assertEquals("tk-short", first.build().headers().firstValue("x-auth").orElse(""));
        assertEquals(1, tokenCalls.get());
        assertTrue(tokenBodies.get(0).contains("client_secret="));
        assertTrue(tokenBodies.get(0).contains("client_id=cid"));

        HttpRequest.Builder cached = builder();
        DisSyncAuthSupport.applyAuthHeaders(cached, system(40L, "OAUTH2", cfgShort), 5);
        assertEquals("tk-short", cached.build().headers().firstValue("x-auth").orElse(""));
        assertEquals(1, tokenCalls.get(), "缓存命中不应重复换令牌");

        String cfgFull = "{\"tokenUrl\":\"" + baseUrl + "/ok\",\"clientId\":\"cid\",\"clientSecret\":\"sec\","
                + "\"scope\":\"read\",\"headerName\":\"X-Auth2\",\"tokenPrefix\":\"Token\"}";
        HttpRequest.Builder second = builder();
        DisSyncAuthSupport.applyAuthHeaders(second, system(41L, "OAUTH2", cfgFull), 5);
        assertEquals("Token tk-ok", second.build().headers().firstValue("x-auth2").orElse(""));
        assertEquals(2, tokenCalls.get());
        assertTrue(tokenBodies.get(1).contains("client_secret=sec"));
        assertTrue(tokenBodies.get(1).contains("scope=read"));
    }

    @Test
    @DisplayName("OAUTH2：令牌接口非 2xx / 缺 access_token / 响应为 null 均抛异常")
    void oauth2Failures() {
        Exception status = assertThrows(Exception.class,
                () -> DisSyncAuthSupport.applyAuthHeaders(builder(),
                        system(50L, "OAUTH2", "{\"tokenUrl\":\"" + baseUrl + "/500\",\"clientId\":\"cid\"}"), 5));
        assertTrue(status.getMessage().contains("状态码：500"));

        Exception empty = assertThrows(Exception.class,
                () -> DisSyncAuthSupport.applyAuthHeaders(builder(),
                        system(51L, "OAUTH2", "{\"tokenUrl\":\"" + baseUrl + "/empty\",\"clientId\":\"cid\"}"), 5));
        assertTrue(empty.getMessage().contains("缺少 access_token"));

        Exception nullBody = assertThrows(Exception.class,
                () -> DisSyncAuthSupport.applyAuthHeaders(builder(),
                        system(52L, "OAUTH2", "{\"tokenUrl\":\"" + baseUrl + "/null\",\"clientId\":\"cid\"}"), 5));
        assertTrue(nullBody.getMessage().contains("缺少 access_token"));
    }
}
