package com.yu.system.notify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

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

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.yu.system.service.impl.SysConfigServiceImpl;

/**
 * F8 第三方消息推送测试：本地 HttpServer 验证企业微信/钉钉换 token、发送、失败回退与 token 缓存。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ThirdPartyNotifySenderImplTest
{
    @Mock
    private SysConfigServiceImpl configService;

    @InjectMocks
    private ThirdPartyNotifySenderImpl sender;

    private HttpServer server;

    private String baseUrl;

    private final AtomicInteger wecomTokenCalls = new AtomicInteger();

    private final AtomicInteger dingTokenCalls = new AtomicInteger();

    private final AtomicReference<String> wecomSendBody = new AtomicReference<>();

    private final AtomicReference<String> wecomSendQuery = new AtomicReference<>();

    private final AtomicReference<String> dingSendBody = new AtomicReference<>();

    private volatile int wecomSendErrcode = 0;

    private volatile int dingSendErrcode = 0;

    private volatile int wecomTokenStatus = 200;

    private volatile int dingTokenStatus = 200;

    private volatile String wecomTokenBody = "{\"errcode\":0,\"access_token\":\"wecom-tok\",\"expires_in\":7200}";

    private volatile String dingTokenBody = "{\"errcode\":0,\"access_token\":\"ding-tok\",\"expires_in\":7200}";

    @BeforeEach
    void setUp() throws IOException
    {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/cgi-bin/gettoken", exchange ->
        {
            wecomTokenCalls.incrementAndGet();
            respond(exchange, wecomTokenStatus, wecomTokenBody);
        });
        server.createContext("/cgi-bin/message/send", exchange ->
        {
            wecomSendQuery.set(exchange.getRequestURI().getQuery());
            wecomSendBody.set(readBody(exchange));
            if (wecomSendErrcode == 0)
            {
                respond(exchange, 200, "{\"errcode\":0,\"errmsg\":\"ok\"}");
            }
            else
            {
                respond(exchange, 200, "{\"errcode\":" + wecomSendErrcode + ",\"errmsg\":\"user not found\"}");
            }
        });
        server.createContext("/gettoken", exchange ->
        {
            dingTokenCalls.incrementAndGet();
            respond(exchange, dingTokenStatus, dingTokenBody);
        });
        server.createContext("/topapi/message/corpconversation/asyncsend_v2", exchange ->
        {
            dingSendBody.set(readBody(exchange));
            if (dingSendErrcode == 0)
            {
                respond(exchange, 200, "{\"errcode\":0,\"errmsg\":\"ok\"}");
            }
            else
            {
                respond(exchange, 200, "{\"errcode\":" + dingSendErrcode + ",\"errmsg\":\"invalid userid\"}");
            }
        });
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void tearDown()
    {
        server.stop(0);
    }

    private void respond(HttpExchange exchange, int status, String body) throws IOException
    {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private String readBody(HttpExchange exchange) throws IOException
    {
        return new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    private void config(Map<String, String> values)
    {
        when(configService.selectConfigByKey(anyString()))
                .thenAnswer(invocation -> values.get(invocation.getArgument(0, String.class)));
    }

    private Map<String, String> wecomConfig()
    {
        Map<String, String> map = new HashMap<>();
        map.put("sso.wecom.enabled", "true");
        map.put("sso.wecom.corpId", "corp-1");
        map.put("sso.wecom.secret", "sec-1");
        map.put("sso.wecom.agentId", "1000002");
        map.put("sso.wecom.apiBase", baseUrl);
        map.put("sso.dingtalk.enabled", "false");
        return map;
    }

    private Map<String, String> dingtalkConfig()
    {
        Map<String, String> map = new HashMap<>();
        map.put("sso.wecom.enabled", "false");
        map.put("sso.dingtalk.enabled", "true");
        map.put("sso.dingtalk.appKey", "app-key");
        map.put("sso.dingtalk.appSecret", "app-secret");
        map.put("sso.dingtalk.agentId", "2000001");
        map.put("sso.dingtalk.apiBase", baseUrl);
        return map;
    }

    @Test
    @DisplayName("企业微信：发送文本消息并缓存 access_token")
    void sendWecom_successAndTokenCached() throws Exception
    {
        config(wecomConfig());

        assertEquals("wecom", sender.send("zhangsan", "标题", "正文"));
        assertEquals("wecom", sender.send("zhangsan", "标题2", "正文2"));

        assertEquals(1, wecomTokenCalls.get(), "token 未过期时应复用缓存");
        assertTrue(wecomSendQuery.get().contains("access_token=wecom-tok"));
        String body = wecomSendBody.get();
        assertTrue(body.contains("\"touser\":\"zhangsan\""), body);
        assertTrue(body.contains("\"agentid\":1000002"), body);
        assertTrue(body.contains("标题2\\n正文2"), body);
    }

    @Test
    @DisplayName("钉钉：发送工作通知并透传 agent_id 与 userid_list")
    void sendDingtalk_success() throws Exception
    {
        config(dingtalkConfig());

        assertEquals("dingtalk", sender.send("lisi", "预警", "请及时处理"));

        assertEquals(1, dingTokenCalls.get());
        String body = dingSendBody.get();
        assertTrue(body.contains("\"agent_id\":2000001"), body);
        assertTrue(body.contains("\"userid_list\":\"lisi\""), body);
        assertTrue(body.contains("预警\\n请及时处理"), body);
    }

    @Test
    @DisplayName("双渠道开启：企业微信失败自动回退钉钉")
    void send_fallsBackToDingtalkWhenWecomFails() throws Exception
    {
        Map<String, String> map = wecomConfig();
        map.putAll(dingtalkConfig());
        map.put("sso.wecom.enabled", "true");
        map.put("sso.dingtalk.enabled", "true");
        config(map);
        wecomSendErrcode = 60011;

        assertEquals("dingtalk", sender.send("zhangsan", "标题", "正文"));
        assertEquals(1, wecomTokenCalls.get());
        assertEquals(1, dingTokenCalls.get());
    }

    @Test
    @DisplayName("未配置渠道或渠道返回错误时抛出明确异常")
    void send_rejectsWhenNoProviderOrProviderFails() throws Exception
    {
        Map<String, String> empty = new HashMap<>();
        empty.put("sso.wecom.enabled", "false");
        empty.put("sso.dingtalk.enabled", "false");
        config(empty);
        IllegalStateException none = assertThrows(IllegalStateException.class,
                () -> sender.send("zhangsan", "标题", "正文"));
        assertTrue(none.getMessage().contains("未配置可用的第三方消息渠道"));

        config(wecomConfig());
        wecomSendErrcode = 60011;
        IllegalStateException failed = assertThrows(IllegalStateException.class,
                () -> sender.send("zhangsan", "标题", "正文"));
        assertTrue(failed.getMessage().contains("企业微信消息发送失败"));
    }

    @Test
    @DisplayName("接收人账号为空时直接拒绝，不发起任何请求")
    void send_rejectsEmptyUser()
    {
        config(wecomConfig());

        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> sender.send("   ", "标题", "正文"));

        assertTrue(e.getMessage().contains("接收人账号为空"));
        assertEquals(0, wecomTokenCalls.get());
        assertEquals(0, dingTokenCalls.get());
    }

    @Test
    @DisplayName("仅钉钉渠道且发送返回错误码时抛出钉钉异常")
    void sendDingtalk_errcodeFails()
    {
        config(dingtalkConfig());
        dingSendErrcode = 81013;

        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> sender.send("lisi", "预警", "正文"));

        assertTrue(e.getMessage().contains("钉钉消息发送失败"));
        assertTrue(e.getMessage().contains("81013"));
    }

    @Test
    @DisplayName("换 token 响应缺少 access_token 时提示各渠道获取失败")
    void send_failsWhenTokenMissing()
    {
        config(wecomConfig());
        wecomTokenBody = "{\"errcode\":40013,\"errmsg\":\"invalid corpid\"}";
        IllegalStateException wecom = assertThrows(IllegalStateException.class,
                () -> sender.send("zhangsan", "标题", "正文"));
        assertTrue(wecom.getMessage().contains("企业微信 access_token 获取失败"));
        assertTrue(wecom.getMessage().contains("invalid corpid"));

        config(dingtalkConfig());
        dingTokenBody = "{\"errcode\":40089,\"errmsg\":\"invalid appkey\"}";
        IllegalStateException ding = assertThrows(IllegalStateException.class,
                () -> sender.send("lisi", "标题", "正文"));
        assertTrue(ding.getMessage().contains("钉钉 access_token 获取失败"));
    }

    @Test
    @DisplayName("接口返回非 2xx 状态码时抛出带状态码的异常")
    void send_rejectsNonSuccessStatus()
    {
        config(wecomConfig());
        wecomTokenStatus = 502;
        wecomTokenBody = "bad gateway";

        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> sender.send("zhangsan", "标题", "正文"));

        assertTrue(e.getMessage().contains("状态码 502"));
    }

    @Test
    @DisplayName("响应体为 JSON null 时提示响应为空")
    void send_rejectsNullJsonBody()
    {
        config(wecomConfig());
        wecomTokenBody = "null";

        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> sender.send("zhangsan", "标题", "正文"));

        assertTrue(e.getMessage().contains("企业微信 access_token响应为空"));
    }

    @Test
    @DisplayName("响应体非法 JSON 时包装为解析失败")
    void send_wrapsMalformedJsonBody()
    {
        config(wecomConfig());
        wecomTokenBody = "oops{{";

        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> sender.send("zhangsan", "标题", "正文"));

        assertTrue(e.getMessage().contains("企业微信 access_token响应解析失败"));
    }

    @Test
    @DisplayName("agentId 非数字时提示配置非法")
    void send_rejectsNonNumericAgentId()
    {
        Map<String, String> map = wecomConfig();
        map.put("sso.wecom.agentId", "abc");
        config(map);

        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> sender.send("zhangsan", "标题", "正文"));

        assertTrue(e.getMessage().contains("必须为数字"));
    }

    @Test
    @DisplayName("钉钉 access_token 有效期内复用缓存")
    void sendDingtalk_reusesCachedToken() throws Exception
    {
        config(dingtalkConfig());

        assertEquals("dingtalk", sender.send("lisi", "标题", "正文"));
        assertEquals("dingtalk", sender.send("lisi", "标题2", "正文2"));

        assertEquals(1, dingTokenCalls.get(), "token 未过期时应复用缓存");
    }
}
