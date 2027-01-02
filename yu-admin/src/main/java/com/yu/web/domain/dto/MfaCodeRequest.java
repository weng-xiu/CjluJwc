package com.yu.web.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 身份验证器一次性口令请求（绑定确认 / 解绑共用）。
 */
public class MfaCodeRequest
{
    @NotBlank(message = "请输入身份验证器中的口令")
    @Size(max = 16, message = "口令长度不合法")
    private String code;

    public String getCode()
    {
        return code;
    }

    public void setCode(String code)
    {
        this.code = code;
    }
}
