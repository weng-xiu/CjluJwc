package com.yu.web.sso;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.redis.RedisCache;
import com.yu.common.exception.ServiceException;
import com.yu.common.utils.text.StringUtils;
import com.yu.framework.web.service.SysLoginService;
import com.yu.system.facade.SystemConfigFacade;
import com.yu.system.facade.SystemUserFacade;

/**
 * 第三方免登服务（F8：企业微信 / 钉钉 OAuth 免登）。
 *
 * <p>流程：登录页获取已启用渠道 → 后端生成带 state 的授权地址并写 Redis（5 分钟）→
 * 第三方回调携带 code/state → 后端校验 state、换取第三方身份、映射本地账号 → 签发令牌。
 * 映射规则：优先按第三方 userid/unionId 匹配 {@code sys_user.user_name}，其次按手机号匹配。</p>
 *
 * <p>所有配置来自 {@code sys_config} 的 {@code sso.*} 键，默认关闭，未配置齐全时不启用。</p>
 */
@Service
public class SsoLoginService
{
    private static final String STATE_KEY_PREFIX = "sso:state:";
    private static final int STATE_TTL_MINUTES = 5;

    public static final String WECOM = "wecom";
    public static final String DINGTALK = "dingtalk";

    private static final String WECOM_AUTHORIZE = "https://open.weixin.qq.com/connect/oauth2/authorize";
    private static final String WECOM_TOKEN_API = "https://qyapi.weixin.qq.com/cgi-bin/gettoken";
    private static final String WECOM_USERINFO_API = "https://qyapi.weixin.qq.com/cgi-bin/auth/getuserinfo";
    private static final String WECOM_USER_API = "https://qyapi.weixin.qq.com/cgi-bin/user/get";

    private static final String DINGTALK_AUTHORIZE = "https://login.dingtalk.com/oauth2/auth";
    private static final String DINGTALK_TOKEN_API = "https://api.dingtalk.com/v1.0/oauth2/userAccessToken";
    private static final String DINGTALK_USER_API = "https://api.dingtalk.com/v1.0/contact/users/me";

    @Autowired
    private SystemConfigFacade configService;

    @Autowired
    private SystemUserFacade userService;

    @Autowired
    private SysLoginService loginService;

    @Autowired
    private RedisCache redisCache;

    @Autowired
    private SsoHttpClient httpClient;

    /** 已启用的第三方免登渠道（供登录页展示按钮） */
    public List<Map<String, String>> enabledProviders()
    {
        List<Map<String, String>> list = new ArrayList<>();
        if (isEnabled(WECOM))
        {
            list.add(provider(WECOM, "企业微信"));
        }
        if (isEnabled(DINGTALK))
        {
            list.add(provider(DINGTALK, "钉钉"));
        }
        return list;
    }

    /** 生成授权地址并写入一次性 state（Redis 5 分钟有效） */
    public String buildAuthorizeUrl(String provider)
    {
        String code = normalizeProvider(provider);
        if (!isEnabled(code))
        {
            throw new ServiceException("该第三方登录渠道未启用");
        }
        String redirectUri = config("sso." + code + ".redirectUri");
        if (StringUtils.isEmpty(redirectUri))
        {
            throw new ServiceException("第三方登录回调地址未配置");
        }
        String state = UUID.randomUUID().toString().replace("-", "");
        redisCache.setCacheObject(STATE_KEY_PREFIX + state, code, STATE_TTL_MINUTES, TimeUnit.MINUTES);
        String encoded = encode(redirectUri);
        if (WECOM.equals(code))
        {
            return WECOM_AUTHORIZE + "?appid=" + encode(config("sso.wecom.corpId"))
                    + "&redirect_uri=" + encoded + "&response_type=code&scope=snsapi_base&state=" + state
                    + "#wechat_redirect";
        }
        return DINGTALK_AUTHORIZE + "?redirect_uri=" + encoded + "&response_type=code&client_id="
                + encode(config("sso.dingtalk.appKey")) + "&scope=openid&state=" + state + "&prompt=consent";
    }

    /** 校验 state、换取第三方身份、映射本地账号并签发令牌 */
    public String login(String code, String state)
    {
        if (StringUtils.isEmpty(code) || StringUtils.isEmpty(state))
        {
            throw new ServiceException("第三方登录回调参数缺失");
        }
        String provider = redisCache.getCacheObject(STATE_KEY_PREFIX + state);
        redisCache.deleteObject(STATE_KEY_PREFIX + state);
        if (StringUtils.isEmpty(provider))
        {
            throw new ServiceException("第三方登录状态已失效，请重新发起登录");
        }
        if (!WECOM.equals(provider) && !DINGTALK.equals(provider))
        {
            throw new ServiceException("第三方登录渠道无效");
        }
        String username = WECOM.equals(provider) ? resolveWecomUser(code) : resolveDingtalkUser(code);
        return loginService.loginBySso(username, provider);
    }

    /** 企业微信：gettoken → getuserinfo 取 userid，必要时 user/get 取 mobile */
    private String resolveWecomUser(String code)
    {
        String tokenBody = httpClient.get(WECOM_TOKEN_API + "?corpid=" + encode(config("sso.wecom.corpId"))
                + "&corpsecret=" + encode(config("sso.wecom.secret")));
        String accessToken = parseString(tokenBody, "access_token");
        if (StringUtils.isEmpty(accessToken))
        {
            throw new ServiceException("企业微信 access_token 获取失败");
        }
        String infoBody = httpClient.get(WECOM_USERINFO_API + "?access_token=" + encode(accessToken)
                + "&code=" + encode(code));
        String userid = firstNonEmpty(parseString(infoBody, "userid"), parseString(infoBody, "UserId"));
        if (StringUtils.isEmpty(userid))
        {
            throw new ServiceException("企业微信未返回用户身份");
        }
        String username = findByUserName(userid);
        if (username != null)
        {
            return username;
        }
        String detailBody = httpClient.get(WECOM_USER_API + "?access_token=" + encode(accessToken)
                + "&userid=" + encode(userid));
        username = findByPhone(parseString(detailBody, "mobile"));
        if (username == null)
        {
            throw new ServiceException("未找到与企业微信身份绑定的系统账号，请联系管理员");
        }
        return username;
    }

    /** 钉钉：userAccessToken → contact/users/me 取 unionId/mobile */
    private String resolveDingtalkUser(String code)
    {
        JSONObject body = new JSONObject();
        body.put("clientId", config("sso.dingtalk.appKey"));
        body.put("clientSecret", config("sso.dingtalk.appSecret"));
        body.put("code", code);
        body.put("grantType", "authorization_code");
        String tokenBody = httpClient.postJson(DINGTALK_TOKEN_API, JSON.toJSONString(body), null);
        String accessToken = parseString(tokenBody, "accessToken");
        if (StringUtils.isEmpty(accessToken))
        {
            throw new ServiceException("钉钉用户令牌获取失败");
        }
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("x-acs-dingtalk-access-token", accessToken);
        String userBody = httpClient.get(DINGTALK_USER_API, headers);
        String unionId = parseString(userBody, "unionId");
        String username = findByUserName(unionId);
        if (username != null)
        {
            return username;
        }
        username = findByPhone(parseString(userBody, "mobile"));
        if (username == null)
        {
            throw new ServiceException("未找到与钉钉身份绑定的系统账号，请联系管理员");
        }
        return username;
    }

    private String parseString(String json, String key)
    {
        if (StringUtils.isEmpty(json))
        {
            return null;
        }
        try
        {
            JSONObject obj = JSON.parseObject(json);
            return obj == null ? null : obj.getString(key);
        }
        catch (Exception e)
        {
            throw new ServiceException("第三方免登响应解析失败：" + e.getMessage());
        }
    }

    private String findByUserName(String userName)
    {
        if (StringUtils.isEmpty(userName))
        {
            return null;
        }
        SysUser user = userService.selectUserByUserName(userName);
        return user == null ? null : user.getUserName();
    }

    private String findByPhone(String phone)
    {
        if (StringUtils.isEmpty(phone))
        {
            return null;
        }
        SysUser user = userService.selectUserByPhonenumber(phone);
        return user == null ? null : user.getUserName();
    }

    private boolean isEnabled(String provider)
    {
        if (!"true".equalsIgnoreCase(config("sso." + provider + ".enabled")))
        {
            return false;
        }
        if (WECOM.equals(provider))
        {
            return StringUtils.isNotEmpty(config("sso.wecom.corpId"))
                    && StringUtils.isNotEmpty(config("sso.wecom.secret"))
                    && StringUtils.isNotEmpty(config("sso.wecom.redirectUri"));
        }
        return StringUtils.isNotEmpty(config("sso.dingtalk.appKey"))
                && StringUtils.isNotEmpty(config("sso.dingtalk.appSecret"))
                && StringUtils.isNotEmpty(config("sso.dingtalk.redirectUri"));
    }

    private String normalizeProvider(String provider)
    {
        String code = provider == null ? "" : provider.trim().toLowerCase();
        if (!WECOM.equals(code) && !DINGTALK.equals(code))
        {
            throw new ServiceException("不支持的第三方登录渠道");
        }
        return code;
    }

    private Map<String, String> provider(String code, String name)
    {
        Map<String, String> item = new LinkedHashMap<>();
        item.put("code", code);
        item.put("name", name);
        return item;
    }

    private String config(String key)
    {
        String value = configService.selectConfigByKey(key);
        return value == null ? "" : value.trim();
    }

    private static String firstNonEmpty(String first, String second)
    {
        return StringUtils.isNotEmpty(first) ? first : second;
    }

    private static String encode(String value)
    {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }
}
