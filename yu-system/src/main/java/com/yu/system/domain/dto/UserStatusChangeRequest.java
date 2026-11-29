package com.yu.system.domain.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import com.yu.common.enums.UserStatus;
import com.yu.common.validation.EnumValue;

/**
 * 启用/停用请求，删除态属于内部数据状态，不允许由该接口写入。
 */
public class UserStatusChangeRequest
{
    @NotNull(message = "用户ID不能为空")
    @Positive(message = "用户ID必须大于0")
    private Long userId;

    @NotNull(message = "账号状态不能为空")
    @EnumValue(enumClass = UserStatus.class, allowed = {"OK", "DISABLE"}, message = "账号状态仅支持正常或停用")
    private String status;

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
