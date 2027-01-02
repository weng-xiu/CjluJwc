package com.yu.web.domain.dto;

import jakarta.validation.constraints.NotNull;

/**
 * 取消角色授权用户请求。
 */
public class RoleAuthUserCancelRequest
{
    @NotNull(message = "用户ID不能为空")
    private Long userId;

    @NotNull(message = "角色ID不能为空")
    private Long roleId;

    public Long getUserId()
    {
        return userId;
    }

    public void setUserId(Long userId)
    {
        this.userId = userId;
    }

    public Long getRoleId()
    {
        return roleId;
    }

    public void setRoleId(Long roleId)
    {
        this.roleId = roleId;
    }
}
