package com.yu.web.sso;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.redis.RedisCache;
import com.yu.common.exception.ServiceException;
import com.yu.framework.web.service.SysLoginService;
import com.yu.system.facade.SystemConfigFacade;
import com.yu.system.facade.SystemUserFacade;

/**
 * F8 第三方免登服务测试：渠道开关、授权地址与 state、企业微信/钉钉身份映射、失败分支。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SsoLoginServiceTest
{
    @Mock
    private SystemConfigFacade configService;

    @Mock
    private SystemUserFacade userService;

    @Mock
    private SysLoginService loginService;

    @Mock
    private RedisCache redisCache;

    @Mock
    private SsoHttpClient httpClient;

    @InjectMocks
    private SsoLoginService service;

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
        map.put("sso.wecom.agentId", "1000002");
        map.put("sso.wecom.secret", "sec-1");
        map.put("sso.wecom.redirectUri", "https://portal.example.com/sso/callback");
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
        map.put("sso.dingtalk.redirectUri", "https://portal.example.com/sso/callback");
        return map;
    }

    private SysUser user(Long id, String userName)
    {
        SysUser user = new SysUser();
        user.setUserId(id);
        user.setUserName(userName);
        return user;
    }

    @Test
    @DisplayName("渠道列表仅返回已开启且配置齐全的渠道")
    void enabledProviders_filtersByConfig()
    {
        config(wecomConfig());
        List<Map<String, String>> providers = service.enabledProviders();
        assertEquals(1, providers.size());
        assertEquals("wecom", providers.get(0).get("code"));

        config(dingtalkConfig());
        providers = service.enabledProviders();
        assertEquals(1, providers.size());
        assertEquals("dingtalk", providers.get(0).get("code"));
    }

    @Test
    @DisplayName("授权地址：企业微信/钉钉 URL 正确且写入一次性 state")
    void buildAuthorizeUrl_generatesStateAndUrl()
    {
        config(wecomConfig());
        String wecomUrl = service.buildAuthorizeUrl("wecom");
        assertTrue(wecomUrl.startsWith("https://open.weixin.qq.com/connect/oauth2/authorize?"));
        assertTrue(wecomUrl.contains("appid=corp-1"));
        assertTrue(wecomUrl.contains("state="));
        assertTrue(wecomUrl.contains("redirect_uri=https%3A%2F%2Fportal.example.com%2Fsso%2Fcallback"));

        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
        verify(redisCache).setCacheObject(keyCaptor.capture(), eq("wecom"), eq(5), eq(TimeUnit.MINUTES));
        assertTrue(keyCaptor.getValue().startsWith("sso:state:"));

        config(dingtalkConfig());
        String dingtalkUrl = service.buildAuthorizeUrl("dingtalk");
        assertTrue(dingtalkUrl.startsWith("https://login.dingtalk.com/oauth2/auth?"));
        assertTrue(dingtalkUrl.contains("client_id=app-key"));
        assertTrue(dingtalkUrl.contains("prompt=consent"));
    }

    @Test
    @DisplayName("授权地址：未启用或未知渠道被拒绝")
    void buildAuthorizeUrl_rejectsDisabledOrUnknown()
    {
        config(wecomConfig());
        assertThrows(ServiceException.class, () -> service.buildAuthorizeUrl("dingtalk"));
        assertThrows(ServiceException.class, () -> service.buildAuthorizeUrl("github"));
    }

    @Test
    @DisplayName("企业微信：userid 命中本地用户名直接免登")
    void login_wecom_resolvesByUserName()
    {
        config(wecomConfig());
        when(redisCache.getCacheObject("sso:state:st1")).thenReturn("wecom");
        when(httpClient.get(contains("cgi-bin/gettoken"))).thenReturn("{\"access_token\":\"tok\"}");
        when(httpClient.get(contains("auth/getuserinfo"))).thenReturn("{\"userid\":\"zhangsan\"}");
        when(userService.selectUserByUserName("zhangsan")).thenReturn(user(7L, "zhangsan"));
        when(loginService.loginBySso("zhangsan", "wecom")).thenReturn("jwt-wecom");

        assertEquals("jwt-wecom", service.login("code-1", "st1"));
        verify(redisCache).deleteObject("sso:state:st1");
    }

    @Test
    @DisplayName("企业微信：userid 未命中时按手机号回退映射")
    void login_wecom_fallsBackToMobile()
    {
        config(wecomConfig());
        when(redisCache.getCacheObject("sso:state:st2")).thenReturn("wecom");
        when(httpClient.get(contains("cgi-bin/gettoken"))).thenReturn("{\"access_token\":\"tok\"}");
        when(httpClient.get(contains("auth/getuserinfo"))).thenReturn("{\"userid\":\"ghost\"}");
        when(userService.selectUserByUserName("ghost")).thenReturn(null);
        when(httpClient.get(contains("cgi-bin/user/get"))).thenReturn("{\"mobile\":\"13800138000\"}");
        when(userService.selectUserByPhonenumber("13800138000")).thenReturn(user(9L, "lisi"));
        when(loginService.loginBySso("lisi", "wecom")).thenReturn("jwt-lisi");

        assertEquals("jwt-lisi", service.login("code-2", "st2"));
    }

    @Test
    @DisplayName("钉钉：unionId 命中本地用户名直接免登")
    void login_dingtalk_resolvesByUnionId()
    {
        config(dingtalkConfig());
        when(redisCache.getCacheObject("sso:state:st3")).thenReturn("dingtalk");
        when(httpClient.postJson(contains("oauth2/userAccessToken"), anyString(), any()))
                .thenReturn("{\"accessToken\":\"dt-token\"}");
        when(httpClient.get(contains("contact/users/me"), any()))
                .thenReturn("{\"unionId\":\"u-1\",\"mobile\":\"13800138000\"}");
        when(userService.selectUserByUserName("u-1")).thenReturn(user(11L, "u-1"));
        when(loginService.loginBySso("u-1", "dingtalk")).thenReturn("jwt-dt");

        assertEquals("jwt-dt", service.login("code-3", "st3"));
    }

    @Test
    @DisplayName("钉钉：unionId 未命中时按手机号回退映射")
    void login_dingtalk_fallsBackToMobile()
    {
        config(dingtalkConfig());
        when(redisCache.getCacheObject("sso:state:st4")).thenReturn("dingtalk");
        when(httpClient.postJson(contains("oauth2/userAccessToken"), anyString(), any()))
                .thenReturn("{\"accessToken\":\"dt-token\"}");
        when(httpClient.get(contains("contact/users/me"), any()))
                .thenReturn("{\"unionId\":\"u-ghost\",\"mobile\":\"13900139000\"}");
        when(userService.selectUserByUserName("u-ghost")).thenReturn(null);
        when(userService.selectUserByPhonenumber("13900139000")).thenReturn(user(12L, "wangwu"));
        when(loginService.loginBySso("wangwu", "dingtalk")).thenReturn("jwt-wangwu");

        assertEquals("jwt-wangwu", service.login("code-4", "st4"));
    }

    @Test
    @DisplayName("回调：参数缺失、state 失效或渠道异常均拒绝")
    void login_rejectsInvalidCallback()
    {
        assertThrows(ServiceException.class, () -> service.login("", "st"));
        assertThrows(ServiceException.class, () -> service.login("code", ""));

        when(redisCache.getCacheObject("sso:state:expired")).thenReturn(null);
        ServiceException expired = assertThrows(ServiceException.class, () -> service.login("code", "expired"));
        assertTrue(expired.getMessage().contains("已失效"));

        when(redisCache.getCacheObject("sso:state:bad")).thenReturn("github");
        ServiceException badProvider = assertThrows(ServiceException.class, () -> service.login("code", "bad"));
        assertTrue(badProvider.getMessage().contains("渠道无效"));
    }

    @Test
    @DisplayName("第三方身份无法映射本地账号时给出明确提示")
    void login_rejectsUnmappedIdentity()
    {
        config(wecomConfig());
        when(redisCache.getCacheObject("sso:state:st5")).thenReturn("wecom");
        when(httpClient.get(contains("cgi-bin/gettoken"))).thenReturn("{\"access_token\":\"tok\"}");
        when(httpClient.get(contains("auth/getuserinfo"))).thenReturn("{\"userid\":\"nobody\"}");
        when(userService.selectUserByUserName("nobody")).thenReturn(null);
        when(httpClient.get(contains("cgi-bin/user/get"))).thenReturn("{\"mobile\":\"\"}");

        ServiceException error = assertThrows(ServiceException.class, () -> service.login("code-5", "st5"));
        assertTrue(error.getMessage().contains("未找到与企业微信身份绑定"));
    }

    @Test
    @DisplayName("第三方响应缺少关键字段时拒绝，非法 JSON 给出解析错误")
    void login_rejectsMalformedResponses()
    {
        config(wecomConfig());
        when(redisCache.getCacheObject("sso:state:st6")).thenReturn("wecom");
        when(httpClient.get(contains("cgi-bin/gettoken"))).thenReturn("{\"errcode\":40001}");
        ServiceException noToken = assertThrows(ServiceException.class, () -> service.login("code", "st6"));
        assertTrue(noToken.getMessage().contains("access_token"));

        when(httpClient.get(contains("cgi-bin/gettoken"))).thenReturn("not-json");
        ServiceException badJson = assertThrows(ServiceException.class, () -> service.login("code", "st6"));
        assertTrue(badJson.getMessage().contains("解析失败"));
    }
}
