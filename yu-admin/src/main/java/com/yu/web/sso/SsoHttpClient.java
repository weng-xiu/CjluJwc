package com.yu.web.sso;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * 第三方免登 HTTP 客户端（F8）。
 *
 * <p>统一设置连接/读取超时与 2xx 判定，便于在单测中 mock 或在本地 HttpServer 上验证。</p>
 */
@Component
public class SsoHttpClient
{
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    /** 发起 GET 请求，返回响应体；非 2xx 或网络异常抛出 IllegalStateException */
    public String get(String url)
    {
        return get(url, null);
    }

    /** 发起带请求头的 GET 请求，返回响应体 */
    public String get(String url, Map<String, String> headers)
    {
        try
        {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .GET();
            if (headers != null)
            {
                headers.forEach(builder::header);
            }
            return send(builder.build());
        }
        catch (Exception e)
        {
            throw new IllegalStateException("第三方免登请求失败：" + e.getMessage(), e);
        }
    }

    /** 发起 JSON POST 请求，返回响应体；非 2xx 或网络异常抛出 IllegalStateException */
    public String postJson(String url, String body, Map<String, String> headers)
    {
        try
        {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body == null ? "" : body));
            if (headers != null)
            {
                headers.forEach(builder::header);
            }
            return send(builder.build());
        }
        catch (Exception e)
        {
            throw new IllegalStateException("第三方免登请求失败：" + e.getMessage(), e);
        }
    }

    private String send(HttpRequest request) throws Exception
    {
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300)
        {
            throw new IllegalStateException("第三方免登接口返回状态码 " + response.statusCode());
        }
        return response.body();
    }
}
