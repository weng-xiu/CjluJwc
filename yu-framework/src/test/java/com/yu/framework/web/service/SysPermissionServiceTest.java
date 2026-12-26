package com.yu.framework.web.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.common.core.domain.entity.SysRole;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.spi.auth.MenuPermissionQuery;
import com.yu.common.spi.auth.RolePermissionQuery;

@ExtendWith(MockitoExtension.class)
class SysPermissionServiceTest
{
    @Mock
    private RolePermissionQuery roleService;

    @Mock
    private MenuPermissionQuery menuService;

    @InjectMocks
    private SysPermissionService permissionService;

    @Test
    @DisplayName("角色权限：管理员使用超级角色，普通用户按用户 ID 查询")
    void rolePermissions()
    {
        SysUser admin = user(1L);
        assertEquals(Collections.singleton("admin"), permissionService.getRolePermission(admin));
        verifyNoInteractions(roleService);

        SysUser normal = user(7L);
        Set<String> roles = new HashSet<>(Arrays.asList("teacher", "staff"));
        when(roleService.selectRolePermissionByUserId(7L)).thenReturn(roles);
        assertEquals(roles, permissionService.getRolePermission(normal));
    }

    @Test
    @DisplayName("菜单权限：管理员只使用通配权限，不触发额外查询")
    void adminMenuPermission()
    {
        assertEquals(Collections.singleton("*:*:*"), permissionService.getMenuPermission(user(1L)));
        verifyNoInteractions(menuService);
    }

    @Test
    @DisplayName("菜单权限：没有角色列表时按用户 ID 查询")
    void menuPermissionWithoutRoles()
    {
        SysUser user = user(7L);
        Set<String> permissions = new HashSet<>(Arrays.asList("tpm:plan:list", "tpm:plan:query"));
        when(menuService.selectMenuPermsByUserId(7L)).thenReturn(permissions);

        assertEquals(permissions, permissionService.getMenuPermission(user));
        verify(menuService).selectMenuPermsByUserId(7L);
    }

    @Test
    @DisplayName("菜单权限：合并正常角色并回写权限，跳过禁用与管理员角色")
    void menuPermissionWithRoles()
    {
        SysUser user = user(7L);
        SysRole teacher = role(10L, "0");
        SysRole disabled = role(11L, "1");
        SysRole admin = role(1L, "0");
        user.setRoles(Arrays.asList(teacher, disabled, admin));
        Set<String> permissions = new HashSet<>(Arrays.asList("aem:grade:list", "aem:grade:query"));
        when(menuService.selectMenuPermsByRoleId(10L)).thenReturn(permissions);

        Set<String> actual = permissionService.getMenuPermission(user);

        assertEquals(permissions, actual);
        assertEquals(permissions, teacher.getPermissions());
        assertNull(disabled.getPermissions());
        assertNull(admin.getPermissions());
        verify(menuService).selectMenuPermsByRoleId(10L);
        verify(menuService, never()).selectMenuPermsByUserId(7L);
    }

    private SysUser user(Long userId)
    {
        SysUser user = new SysUser();
        user.setUserId(userId);
        return user;
    }

    private SysRole role(Long roleId, String status)
    {
        SysRole role = new SysRole();
        role.setRoleId(roleId);
        role.setStatus(status);
        return role;
    }
}
