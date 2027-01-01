package com.yu.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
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

    @Test
    @DisplayName("启用判定要求开关与四项参数齐备，任一缺失即视为未启用")
    void isEnabled_requiresSwitchAndAllParams()
    {
        config.clear();
        assertFalse(client.isEnabled(), "未配置任何参数不应启用");

        config.put("ai.llm.enabled", "true");
        assertFalse(client.isEnabled(), "缺少 baseUrl 不应启用");

        config.put("ai.llm.baseUrl", "http://127.0.0.1/v1");
        assertFalse(client.isEnabled(), "缺少 model 不应启用");

        config.put("ai.llm.model", "test-model");
        assertFalse(client.isEnabled(), "缺少 apiKey 不应启用");

        config.put("ai.llm.apiKey", "test-key");
        assertTrue(client.isEnabled());

        config.put("ai.llm.enabled", " TRUE ");
        assertTrue(client.isEnabled(), "开关应忽略大小写与首尾空白");

        config.put("ai.llm.enabled", "false");
        assertFalse(client.isEnabled());
    }

    @Test
    @DisplayName("未启用时引擎描述与模型名降级为本地检索口径")
    void describeEngineAndModelName_degradeWhenDisabled()
    {
        config.clear();

        assertEquals("本地知识库检索（未接入大模型，回答由命中条目原文抽取生成）", client.describeEngine());
        assertEquals("", client.getModelName());

        config.put("ai.llm.enabled", "true");
        config.put("ai.llm.baseUrl", "http://127.0.0.1/v1");
        config.put("ai.llm.model", " qwen-plus ");
        config.put("ai.llm.apiKey", "test-key");

        assertEquals("大模型：qwen-plus", client.describeEngine());
        assertEquals("qwen-plus", client.getModelName());
    }

    @Test
    @DisplayName("响应体为 JSON null 时不当作合法回答")
    void complete_rejectsNullBody()
    {
        responseBody = "null";

        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> client.complete("系统提示", "用户问题"));
        assertTrue(e.getMessage().contains("不是合法 JSON"));
    }

    @Test
    @DisplayName("缺少 choices、choices 为空或回答内容为空都抛出明确异常")
    void complete_rejectsMissingChoicesOrBlankContent()
    {
        config.put("ai.llm.breaker.failureThreshold", "20");

        responseBody = "{\"usage\":{\"total_tokens\":1}}";
        IllegalStateException missing = assertThrows(IllegalStateException.class,
                () -> client.complete("系统提示", "用户问题"));
        assertTrue(missing.getMessage().contains("缺少 choices"));

        responseBody = "{\"choices\":[]}";
        IllegalStateException empty = assertThrows(IllegalStateException.class,
                () -> client.complete("系统提示", "用户问题"));
        assertTrue(empty.getMessage().contains("缺少 choices"));

        responseBody = "{\"choices\":[{\"finish_reason\":\"stop\"}]}";
        IllegalStateException noMessage = assertThrows(IllegalStateException.class,
                () -> client.complete("系统提示", "用户问题"));
        assertTrue(noMessage.getMessage().contains("返回空回答"));

        responseBody = "{\"choices\":[{\"message\":{\"content\":\"   \"}}]}";
        IllegalStateException blank = assertThrows(IllegalStateException.class,
                () -> client.complete("系统提示", "用户问题"));
        assertTrue(blank.getMessage().contains("返回空回答"));
    }

    @Test
    @DisplayName("数值配置非法时回落到默认值继续调用")
    void complete_toleratesInvalidNumericConfig() throws Exception
    {
        config.put("ai.llm.temperature", "hot");
        config.put("ai.llm.maxTokens", "many");
        config.put("ai.llm.timeoutSeconds", "abc");
        config.put("ai.llm.breaker.failureThreshold", "abc");
        config.put("ai.llm.breaker.openSeconds", "abc");
        config.put("ai.llm.breaker.halfOpenMaxCalls", "abc");

        assertEquals("答案", client.complete("系统提示", "用户问题"));
        assertEquals(1, requests.get());
    }

    @Test
    @DisplayName("baseUrl 带尾斜杠或已含 /chat/completions 时都能拼出正确端点")
    void complete_normalizesBaseUrl() throws Exception
    {
        String base = config.get("ai.llm.baseUrl");

        config.put("ai.llm.baseUrl", base + "/");
        assertEquals("答案", client.complete("系统提示", "用户问题"));

        config.put("ai.llm.baseUrl", base + "/chat/completions");
        assertEquals("答案", client.complete("系统提示", "用户问题"));
        assertEquals(2, requests.get());
    }

    @Test
    @DisplayName("上游错误响应体过长时截断，避免异常信息膨胀")
    void complete_truncatesLongErrorBody()
    {
        responseStatus = 500;
        responseBody = "x".repeat(300);

        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> client.complete("系统提示", "用户问题"));
        assertTrue(e.getMessage().contains("状态码 500"));
        assertTrue(e.getMessage().contains("……"));
    }
}
