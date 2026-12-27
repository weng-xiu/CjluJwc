package com.yu.system.notify;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.yu.common.utils.text.StringUtils;
import com.yu.system.service.impl.SysConfigServiceImpl;

/**
 * 第三方消息推送实现（F8）：企业微信应用消息 / 钉钉工作通知。
 *
 * <p>配置复用 {@code sso.wecom.*} 与 {@code sso.dingtalk.*}（V20261227.2/3），
 * 任一渠道开关开启且凭据齐全才发送；两渠道同时开启时优先企业微信，失败自动回退钉钉。
 * access_token 在进程内缓存并按 {@code expires_in} 提前 5 分钟过期，避免每条消息都换 token。</p>
 */
@Component
public class ThirdPartyNotifySenderImpl implements ThirdPartyNotifySender
{
    private static final Logger log = LoggerFactory.getLogger(ThirdPartyNotifySenderImpl.class);

    private static final String WECOM = "wecom";
    private static final String DINGTALK = "dingtalk";
    private static final String DEFAULT_WECOM_BASE = "https://qyapi.weixin.qq.com";
    private static final String DEFAULT_DINGTALK_BASE = "https://oapi.dingtalk.com";
    private static final long TOKEN_EXPIRE_BUFFER_MILLIS = 300_000L;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    @Autowired
    private SysConfigServiceImpl configService;

    private volatile String wecomToken;
    private volatile long wecomTokenExpiresAt;
    private volatile String dingtalkToken;
    private volatile long dingtalkTokenExpiresAt;

    @Override
    public String send(String userName, String title, String content) throws Exception
    {
        if (StringUtils.isEmpty(userName))
        {
            throw new IllegalStateException("第三方消息接收人账号为空");
        }
        boolean wecomEnabled = isProviderEnabled(WECOM);
        boolean dingtalkEnabled = isProviderEnabled(DINGTALK);
        if (!wecomEnabled && !dingtalkEnabled)
        {
            throw new IllegalStateException("未配置可用的第三方消息渠道");
        }
        Exception lastError = null;
        if (wecomEnabled)
        {
            try
            {
                sendWecom(userName, title, content);
                return WECOM;
            }
            catch (Exception e)
            {
                log.warn("企业微信消息推送失败，尝试其他渠道：{}", e.getMessage());
                lastError = e;
            }
        }
        if (dingtalkEnabled)
        {
            try
            {
                sendDingtalk(userName, title, content);
                return DINGTALK;
            }
            catch (Exception e)
            {
                log.warn("钉钉消息推送失败：{}", e.getMessage());
                lastError = e;
            }
        }
        throw lastError != null ? lastError : new IllegalStateException("第三方消息发送失败");
    }

    private void sendWecom(String userName, String title, String content) throws Exception
    {
        String base = configOrDefault("sso.wecom.apiBase", DEFAULT_WECOM_BASE);
        String token = getWecomToken(base);
        JSONObject text = new JSONObject();
        text.put("content", messageText(title, content));
        JSONObject body = new JSONObject();
        body.put("touser", userName);
        body.put("msgtype", "text");
        body.put("agentid", parseAgentId(config("sso.wecom.agentId"), "企业微信 agentId"));
        body.put("text", text);
        String response = postJson(base + "/cgi-bin/message/send?access_token=" + encode(token), JSON.toJSONString(body));
        JSONObject json = parseJson(response, "企业微信消息发送");
        int errcode = json.getIntValue("errcode", -1);
        if (errcode != 0)
        {
            throw new IllegalStateException("企业微信消息发送失败：" + errcode + " " + json.getString("errmsg"));
        }
    }

    private void sendDingtalk(String userName, String title, String content) throws Exception
    {
        String base = configOrDefault("sso.dingtalk.apiBase", DEFAULT_DINGTALK_BASE);
        String token = getDingtalkToken(base);
        JSONObject text = new JSONObject();
        text.put("content", messageText(title, content));
        JSONObject msg = new JSONObject();
        msg.put("msgtype", "text");
        msg.put("text", text);
        JSONObject body = new JSONObject();
        body.put("agent_id", parseAgentId(config("sso.dingtalk.agentId"), "钉钉 agentId"));
        body.put("userid_list", userName);
        body.put("msg", msg);
        String response = postJson(base + "/topapi/message/corpconversation/asyncsend_v2?access_token=" + encode(token),
                JSON.toJSONString(body));
        JSONObject json = parseJson(response, "钉钉消息发送");
        int errcode = json.getIntValue("errcode", -1);
        if (errcode != 0)
        {
            throw new IllegalStateException("钉钉消息发送失败：" + errcode + " " + json.getString("errmsg"));
        }
    }

    private String getWecomToken(String base) throws Exception
    {
        long now = System.currentTimeMillis();
        if (StringUtils.isNotEmpty(wecomToken) && now < wecomTokenExpiresAt)
        {
            return wecomToken;
        }
        synchronized (this)
        {
            now = System.currentTimeMillis();
            if (StringUtils.isNotEmpty(wecomToken) && now < wecomTokenExpiresAt)
            {
                return wecomToken;
            }
            String url = base + "/cgi-bin/gettoken?corpid=" + encode(config("sso.wecom.corpId"))
                    + "&corpsecret=" + encode(config("sso.wecom.secret"));
            JSONObject json = parseJson(get(url), "企业微信 access_token");
            String token = json.getString("access_token");
            if (StringUtils.isEmpty(token))
            {
                throw new IllegalStateException("企业微信 access_token 获取失败：" + json.getString("errmsg"));
            }
            wecomToken = token;
            wecomTokenExpiresAt = now + expireMillis(json.getLongValue("expires_in", 7200L));
            return token;
        }
    }

    private String getDingtalkToken(String base) throws Exception
    {
        long now = System.currentTimeMillis();
        if (StringUtils.isNotEmpty(dingtalkToken) && now < dingtalkTokenExpiresAt)
        {
            return dingtalkToken;
        }
        synchronized (this)
        {
            now = System.currentTimeMillis();
            if (StringUtils.isNotEmpty(dingtalkToken) && now < dingtalkTokenExpiresAt)
            {
                return dingtalkToken;
            }
            String url = base + "/gettoken?appkey=" + encode(config("sso.dingtalk.appKey"))
                    + "&appsecret=" + encode(config("sso.dingtalk.appSecret"));
            JSONObject json = parseJson(get(url), "钉钉 access_token");
            String token = json.getString("access_token");
            if (StringUtils.isEmpty(token))
            {
                throw new IllegalStateException("钉钉 access_token 获取失败：" + json.getString("errmsg"));
            }
            dingtalkToken = token;
            dingtalkTokenExpiresAt = now + expireMillis(json.getLongValue("expires_in", 7200L));
            return token;
        }
    }

    private boolean isProviderEnabled(String provider)
    {
        if (!"true".equalsIgnoreCase(config("sso." + provider + ".enabled")))
        {
            return false;
        }
        if (WECOM.equals(provider))
        {
            return StringUtils.isNotEmpty(config("sso.wecom.corpId"))
                    && StringUtils.isNotEmpty(config("sso.wecom.secret"))
                    && StringUtils.isNotEmpty(config("sso.wecom.agentId"));
        }
        return StringUtils.isNotEmpty(config("sso.dingtalk.appKey"))
                && StringUtils.isNotEmpty(config("sso.dingtalk.appSecret"))
                && StringUtils.isNotEmpty(config("sso.dingtalk.agentId"));
    }

    private String get(String url) throws Exception
    {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();
        return send(request);
    }

    private String postJson(String url, String body) throws Exception
    {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return send(request);
    }

    private String send(HttpRequest request) throws Exception
    {
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300)
        {
            throw new IllegalStateException("第三方消息接口返回状态码 " + response.statusCode());
        }
        return response.body();
    }

    private JSONObject parseJson(String body, String scene) throws Exception
    {
        try
        {
            JSONObject json = JSON.parseObject(body);
            if (json == null)
            {
                throw new IllegalStateException(scene + "响应为空");
            }
            return json;
        }
        catch (IllegalStateException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            throw new IllegalStateException(scene + "响应解析失败：" + e.getMessage());
        }
    }

    private long parseAgentId(String value, String label)
    {
        try
        {
            return Long.parseLong(value.trim());
        }
        catch (Exception e)
        {
            throw new IllegalStateException(label + " 必须为数字：" + value);
        }
    }

    private static long expireMillis(long expiresInSeconds)
    {
        long millis = Math.max(60L, expiresInSeconds) * 1000L;
        return Math.max(60_000L, millis - TOKEN_EXPIRE_BUFFER_MILLIS);
    }

    private static String messageText(String title, String content)
    {
        return (title == null ? "" : title) + "\n" + (content == null ? "" : content);
    }

    private String config(String key)
    {
        String value = configService.selectConfigByKey(key);
        return value == null ? "" : value.trim();
    }

    private String configOrDefault(String key, String defaultValue)
    {
        String value = config(key);
        return StringUtils.isEmpty(value) ? defaultValue : value;
    }

    private static String encode(String value)
    {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }
}
