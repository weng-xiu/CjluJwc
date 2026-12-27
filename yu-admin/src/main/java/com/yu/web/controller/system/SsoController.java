package com.yu.web.controller.system;

import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.yu.common.annotation.Anonymous;
import com.yu.common.constant.Constants;
import com.yu.common.core.controller.BaseController;
import com.yu.common.core.domain.response.AjaxResult;
import com.yu.web.sso.SsoLoginService;

/**
 * 第三方免登接口（F8：企业微信 / 钉钉 OAuth 免登）。
 *
 * <p>三个端点均为登录前公开接口：渠道列表、生成授权地址、回调换取令牌。
 * state 由后端生成并写入 Redis，一次性校验，防止回调伪造。</p>
 */
@RestController
@RequestMapping("/sso")
public class SsoController extends BaseController
{
    @Autowired
    private SsoLoginService ssoLoginService;

    /** 已启用的免登渠道列表（登录页据此展示按钮） */
    @Anonymous
    @GetMapping("/providers")
    public AjaxResult providers()
    {
        return success(ssoLoginService.enabledProviders());
    }

    /** 生成指定渠道的授权地址（内含一次性 state） */
    @Anonymous
    @GetMapping("/authorize/{provider}")
    public AjaxResult authorize(@PathVariable("provider") String provider)
    {
        return success(Map.of("authorizeUrl", ssoLoginService.buildAuthorizeUrl(provider)));
    }

    /** 第三方回调换取令牌（与 /login 返回同构，令牌键为 token） */
    @Anonymous
    @PostMapping("/login")
    public AjaxResult login(@RequestParam("code") String code, @RequestParam("state") String state)
    {
        String token = ssoLoginService.login(code, state);
        AjaxResult ajax = AjaxResult.success();
        ajax.put(Constants.TOKEN, token);
        return ajax;
    }
}
