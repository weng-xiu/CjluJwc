package com.yu.web.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 角色数据权限修改请求。
 */
public class RoleDataScopeRequest
{
    @NotNull(message = "角色ID不能为空")
    private Long roleId;

    @NotBlank(message = "数据范围不能为空")
    @Size(max = 1, message = "数据范围值不合法")
    private String dataScope;

    /** 自定义数据权限的部门集合（dataScope=2 时使用） */
    private Long[] deptIds;

    public Long getRoleId()
    {
        return roleId;
    }

    public void setRoleId(Long roleId)
    {
        this.roleId = roleId;
    }

    public String getDataScope()
    {
        return dataScope;
    }

    public void setDataScope(String dataScope)
    {
        this.dataScope = dataScope;
    }

    public Long[] getDeptIds()
    {
        return deptIds;
    }

    public void setDeptIds(Long[] deptIds)
    {
        this.deptIds = deptIds;
    }
}
