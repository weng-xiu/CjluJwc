package com.yu.common.spi.auth;

import java.util.Set;

/**
 * 角色权限查询 SPI。
 */
public interface RolePermissionQuery
{
    /**
     * 根据用户 ID 查询角色权限
     */
    Set<String> selectRolePermissionByUserId(Long userId);
}
