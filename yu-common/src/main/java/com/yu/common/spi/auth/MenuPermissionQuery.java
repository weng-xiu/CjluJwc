package com.yu.common.spi.auth;

import java.util.Set;

/**
 * 菜单权限查询 SPI。
 */
public interface MenuPermissionQuery
{
    /**
     * 根据用户 ID 查询菜单权限
     */
    Set<String> selectMenuPermsByUserId(Long userId);

    /**
     * 根据角色 ID 查询菜单权限
     */
    Set<String> selectMenuPermsByRoleId(Long roleId);
}
