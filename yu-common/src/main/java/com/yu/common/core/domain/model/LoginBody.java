package com.yu.common.core.domain.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 用户登录对象
 * 
 * @author ruoyi
 */
public class LoginBody
{
    /**
     * 用户名
     */
    @NotBlank(message = "用户名不能为空")
    @Size(max = 30, message = "用户名长度不能超过30个字符")
    private String username;

    /**
     * 用户密码
     */
    @NotBlank(message = "用户密码不能为空")
    @Size(max = 100, message = "用户密码长度不能超过100个字符")
    private String password;

    /**
     * 验证码
     */
    @Size(max = 10, message = "验证码长度不能超过10个字符")
    private String code;

    /**
     * 唯一标识
     */
    @Size(max = 64, message = "验证码标识长度不能超过64个字符")
    private String uuid;

    /**
     * MFA 一次性口令（TOTP，仅已启用多因子的用户登录时必填）
     */
    @Size(max = 16, message = "一次性口令长度不能超过16个字符")
    private String totpCode;

    public String getUsername()
    {
        return username;
    }

    public void setUsername(String username)
    {
        this.username = username;
    }

    public String getPassword()
    {
        return password;
    }

    public void setPassword(String password)
    {
        this.password = password;
    }

    public String getCode()
    {
        return code;
    }

    public void setCode(String code)
    {
        this.code = code;
    }

    public String getUuid()
    {
        return uuid;
    }

    public void setUuid(String uuid)
    {
        this.uuid = uuid;
    }

    public String getTotpCode()
    {
        return totpCode;
    }

    public void setTotpCode(String totpCode)
    {
        this.totpCode = totpCode;
    }
}
