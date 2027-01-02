package com.yu.web.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 角色状态修改请求。
 */
public class RoleStatusChangeRequest
{
    @NotNull(message = "角色ID不能为空")
    private Long roleId;

    @NotBlank(message = "角色状态不能为空")
    @Size(max = 1, message = "角色状态值不合法")
    private String status;

    public Long getRoleId()
    {
        return roleId;
    }

    public void setRoleId(Long roleId)
    {
        this.roleId = roleId;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }
}
