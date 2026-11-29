package com.yu.system.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * 用户生命周期请求；具体状态集合由服务层按用户类别校验。
 */
public class UserLifecycleChangeRequest
{
    @NotNull(message = "用户ID不能为空")
    @Positive(message = "用户ID必须大于0")
    private Long userId;

    @NotBlank(message = "生命周期状态不能为空")
    @Size(max = 20, message = "生命周期状态长度不能超过20个字符")
    private String accountStatus;

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getAccountStatus() { return accountStatus; }
    public void setAccountStatus(String accountStatus) { this.accountStatus = accountStatus; }
}
