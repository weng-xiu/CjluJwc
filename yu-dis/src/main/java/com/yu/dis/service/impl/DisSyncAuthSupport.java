package com.yu.dis.service.impl;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.yu.dis.domain.DisExternalSystem;

/**
 * 同步外部系统鉴权头注入（A-9：从 {@link DisSyncTaskServiceImpl} 拆出）。
 *
 * <p>支持 TOKEN / BASIC / OAUTH2（client_credentials，令牌按系统缓存至过期前 30s）。</p>
 *
 * @author yu
 */
final class DisSyncAuthSupport
{
    private static final Logger log = LoggerFactory.getLogger(DisSyncAuthSupport.class);

    /** OAuth2 令牌缓存：systemId -> (accessToken, 过期时间戳ms)，提前 30s 视为过期 */
    private static final Map<Long, OAuth2Token> OAUTH2_TOKEN_CACHE = new ConcurrentHashMap<>();

    private DisSyncAuthSupport()
    {
    }

    /** OAuth2 令牌缓存条目 */
    private static final class OAuth2Token
    {
        private final String accessToken;
        private final long expireAt;

        private OAuth2Token(String accessToken, long expireAt)
        {
            this.accessToken = accessToken;
            this.expireAt = expireAt;
        }
    }

    /** 依据外部系统认证配置注入鉴权头（TOKEN/BASIC/OAUTH2） */
    static void applyAuthHeaders(HttpRequest.Builder builder, DisExternalSystem system, int timeoutSeconds)
            throws Exception
    {
        if (system == null || system.getAuthType() == null || "NONE".equalsIgnoreCase(system.getAuthType()))
        {
            return;
        }
        JSONObject cfg = null;
        try
        {
            if (system.getAuthConfig() != null && !system.getAuthConfig().trim().isEmpty())
            {
                cfg = JSON.parseObject(system.getAuthConfig());
            }
        }
        catch (Exception ignore)
        {
            // Q-1：authConfig 写坏不会阻塞调用，但会让认证头缺失 → 对端 401，
            // 真正原因得从这里才看得出来
            log.warn("同步系统 authConfig 非合法 JSON，按无配置处理 systemId={}：{}", system.getSystemId(),
                    ignore.getMessage());
        }
        String type = system.getAuthType().toUpperCase();
        if ("TOKEN".equals(type))
        {
            String headerName = cfg != null && cfg.getString("headerName") != null ? cfg.getString("headerName")
                    : "Authorization";
            String prefix = cfg != null && cfg.getString("tokenPrefix") != null ? cfg.getString("tokenPrefix") : "";
            String token = cfg != null ? cfg.getString("token") : null;
            if (token != null)
            {
                builder.header(headerName, (prefix.isEmpty() ? "" : prefix + " ") + token);
            }
        }
        else if ("BASIC".equals(type) && cfg != null)
        {
            String user = cfg.getString("username");
            String pass = cfg.getString("password");
            if (user != null)
            {
                String raw = user + ":" + (pass == null ? "" : pass);
                builder.header("Authorization",
                        "Basic " + Base64.getEncoder().encodeToString(raw.getBytes(StandardCharsets.UTF_8)));
            }
        }
        else if ("OAUTH2".equals(type))
        {
            // D3：client_credentials 模式令牌交换，令牌按系统缓存至过期前 30s
            if (cfg == null || cfg.getString("tokenUrl") == null || cfg.getString("clientId") == null)
            {
                throw new Exception("OAUTH2 认证配置不完整：authConfig 需包含 tokenUrl/clientId/clientSecret");
            }
            String token = fetchOAuth2Token(system.getSystemId(), cfg, timeoutSeconds);
            String headerName = cfg.getString("headerName") != null ? cfg.getString("headerName") : "Authorization";
            String prefix = cfg.getString("tokenPrefix") != null ? cfg.getString("tokenPrefix") : "Bearer";
            builder.header(headerName, (prefix.isEmpty() ? "" : prefix + " ") + token);
        }
    }

    /**
     * 获取 OAuth2 访问令牌（D3）：缓存命中直接返回；否则以 client_credentials 向 tokenUrl
     * POST 换取令牌，并按 expires_in 缓存（提前 30s 过期）。失败抛异常由调用方重试。
     */
    private static String fetchOAuth2Token(Long systemId, JSONObject cfg, int timeoutSeconds) throws Exception
    {
        OAuth2Token cached = OAUTH2_TOKEN_CACHE.get(systemId);
        if (cached != null && cached.expireAt > System.currentTimeMillis())
        {
            return cached.accessToken;
        }
        StringBuilder form = new StringBuilder("grant_type=client_credentials")
                .append("&client_id=").append(URLEncoder.encode(cfg.getString("clientId"), StandardCharsets.UTF_8))
                .append("&client_secret=").append(URLEncoder.encode(
                        cfg.getString("clientSecret") == null ? "" : cfg.getString("clientSecret"),
                        StandardCharsets.UTF_8));
        if (cfg.getString("scope") != null && !cfg.getString("scope").isEmpty())
        {
            form.append("&scope=").append(URLEncoder.encode(cfg.getString("scope"), StandardCharsets.UTF_8));
        }
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(timeoutSeconds)).build();
        HttpRequest tokenRequest = HttpRequest.newBuilder()
                .uri(URI.create(cfg.getString("tokenUrl")))
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form.toString()))
                .build();
        HttpResponse<String> tokenResponse = client.send(tokenRequest, HttpResponse.BodyHandlers.ofString());
        if (tokenResponse.statusCode() < 200 || tokenResponse.statusCode() >= 300)
        {
            throw new Exception("OAuth2 令牌获取失败，状态码：" + tokenResponse.statusCode());
        }
        JSONObject tokenJson = JSON.parseObject(tokenResponse.body());
        String accessToken = tokenJson != null ? tokenJson.getString("access_token") : null;
        if (accessToken == null || accessToken.isEmpty())
        {
            throw new Exception("OAuth2 令牌响应缺少 access_token");
        }
        long expiresIn = tokenJson.getLongValue("expires_in");
        if (expiresIn <= 30)
        {
            expiresIn = 3600;
        }
        OAUTH2_TOKEN_CACHE.put(systemId,
                new OAuth2Token(accessToken, System.currentTimeMillis() + (expiresIn - 30) * 1000L));
        log.info("OAuth2 令牌获取成功（系统ID={}），有效期{}秒", systemId, expiresIn);
        return accessToken;
    }
}
