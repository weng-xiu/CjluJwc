package com.yu.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.sun.net.httpserver.HttpServer;
import com.yu.system.service.impl.SysConfigServiceImpl;

/**
 * 大模型 HTTP 网关测试：使用本地 OpenAI 兼容端点验证请求装配、熔断短路、目标切换与超时。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AiLlmClientImplTest
{
    @Mock
    private SysConfigServiceImpl configService;

    @InjectMocks
    private AiLlmClientImpl client;

    private final Map<String, String> config = new HashMap<>();

    private final AtomicInteger requests = new AtomicInteger();

    private volatile int responseStatus = 200;

    private volatile String responseBody = "{\"choices\":[{\"message\":{\"content\":\"答案\"}}]}";

    private volatile long responseDelayMillis;

    private HttpServer server;

    @BeforeEach
    void setUp() throws IOException
    {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.setExecutor(Executors.newCachedThreadPool());
        server.createContext("/v1/chat/completions", exchange ->
        {
            requests.incrementAndGet();
            try
            {
                if (responseDelayMillis > 0)
                {
                    Thread.sleep(responseDelayMillis);
                }
                byte[] body = responseBody.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(responseStatus, body.length);
                exchange.getResponseBody().write(body);
            }
            catch (InterruptedException e)
            {
                Thread.currentThread().interrupt();
            }
            catch (IOException e)
            {
                // 客户端超时后关闭连接属于预期场景。
            }
            finally
            {
                exchange.close();
            }
        });
        server.start();

        config.put("ai.llm.baseUrl", "http://127.0.0.1:" + server.getAddress().getPort() + "/v1");
        config.put("ai.llm.apiKey", "test-key");
        config.put("ai.llm.model", "test-model");
        config.put("ai.llm.timeoutSeconds", "1");
        config.put("ai.llm.breaker.failureThreshold", "2");
        config.put("ai.llm.breaker.openSeconds", "30");
        config.put("ai.llm.breaker.halfOpenMaxCalls", "1");
        when(configService.selectConfigByKey(anyString()))
                .thenAnswer(invocation -> config.get(invocation.getArgument(0)));
    }

    @AfterEach
    void tearDown()
    {
        if (server != null)
        {
            server.stop(0);
        }
    }

    @Test
    @DisplayName("成功响应返回trim后的回答内容")
    void complete_returnsContent() throws Exception
    {
        responseBody = "{\"choices\":[{\"message\":{\"content\":\"  答案  \"}}]}";

        assertEquals("答案", client.complete("系统提示", "用户问题"));
        assertEquals(1, requests.get());
    }

    @Test
    @DisplayName("连续失败达到阈值后熔断，后续调用不触达网络")
    void complete_opensCircuitAndSkipsNetwork()
    {
        responseStatus = 500;
        responseBody = "upstream unavailable";

        assertThrows(IllegalStateException.class, () -> client.complete("系统提示", "用户问题"));
        assertThrows(IllegalStateException.class, () -> client.complete("系统提示", "用户问题"));
        assertThrows(AiCircuitBreaker.AiCircuitOpenException.class,
                () -> client.complete("系统提示", "用户问题"));
        assertEquals(2, requests.get());
    }

    @Test
    @DisplayName("模型配置变化后使用新的熔断键，不被旧目标故障阻断")
    void complete_targetChangeResetsCircuit() throws Exception
    {
        responseStatus = 500;
        responseBody = "upstream unavailable";
        config.put("ai.llm.breaker.failureThreshold", "1");
        assertThrows(IllegalStateException.class, () -> client.complete("系统提示", "用户问题"));

        config.put("ai.llm.model", "recovered-model");
        responseStatus = 200;
        responseBody = "{\"choices\":[{\"message\":{\"content\":\"新模型答案\"}}]}";

        assertEquals("新模型答案", client.complete("系统提示", "用户问题"));
        assertEquals(2, requests.get());
    }

    @Test
    @DisplayName("服务端延迟超过独立请求超时后快速失败")
    void complete_timesOutIndependently()
    {
        responseDelayMillis = 1500L;

        assertThrows(HttpTimeoutException.class, () -> client.complete("系统提示", "用户问题"));
        assertEquals(1, requests.get());
    }
}
