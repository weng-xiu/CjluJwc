package com.yu.web.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 锁屏解锁请求。
 */
public class UnlockScreenRequest
{
    @NotBlank(message = "密码不能为空")
    @Size(max = 100, message = "密码长度不合法")
    private String password;

    public String getPassword()
    {
        return password;
    }

    public void setPassword(String password)
    {
        this.password = password;
    }
}
