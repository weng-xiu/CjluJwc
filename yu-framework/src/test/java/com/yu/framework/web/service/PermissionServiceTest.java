package com.yu.framework.web.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.yu.common.core.domain.entity.SysRole;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.utils.security.SecurityUtils;

/**
 * 权限表达式服务测试（G5 覆盖率爬坡 · V6.38 · yu-framework）。
 *
 * <p>{@code @ss} 是全部接口级鉴权的落点，锁定：① 空权限/未登录/权限集为空一律拒绝；② 通配 {@code *:*} 与精确匹配（含首尾空格）通过；
 * ③ 任一权限命中即通过、全部不命中拒绝；④ 角色匹配支持超级管理员、精确角色键与任一角色，禁用/空角色集拒绝；
 * ⑤ 取反语义与正向严格相反。PermissionContextHolder 依请求作用域，用 MockHttpServletRequest 构造。</p>
 *
 * @author G5
 */
class PermissionServiceTest
{
    private final PermissionService service = new PermissionService();

    private MockedStatic<SecurityUtils> security;

    @BeforeEach
    void setUp()
    {
        security = mockStatic(SecurityUtils.class);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));
    }

    @AfterEach
    void tearDown()
    {
        security.close();
        RequestContextHolder.resetRequestAttributes();
    }

    private LoginUser loginUser(String[] permissions, SysRole... roles)
    {
        SysUser user = new SysUser();
        user.setUserId(7L);
        user.setRoles(Arrays.asList(roles));
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(7L);
        loginUser.setUser(user);
        loginUser.setPermissions(new HashSet<>(Arrays.asList(permissions)));
        security.when(SecurityUtils::getLoginUser).thenReturn(loginUser);
        return loginUser;
    }

    private SysRole role(String roleKey)
    {
        SysRole role = new SysRole();
        role.setRoleKey(roleKey);
        return role;
    }

    @Nested
    @DisplayName("权限点")
    class Permissions
    {
        @Test
        @DisplayName("空权限、未登录、权限集为空一律拒绝")
        void rejectsEmptyContext()
        {
            assertFalse(service.hasPermi(""));
            assertFalse(service.hasPermi(null));

            security.when(SecurityUtils::getLoginUser).thenReturn(null);
            assertFalse(service.hasPermi("tpm:plan:query"));

            LoginUser empty = loginUser(new String[0]);
            empty.setPermissions(Collections.emptySet());
            assertFalse(service.hasPermi("tpm:plan:query"));
        }

        @Test
        @DisplayName("通配权限与精确权限（忽略首尾空格）通过")
        void acceptsWildcardAndExact()
        {
            loginUser(new String[] { "*:*:*" });
            assertTrue(service.hasPermi("tpm:plan:query"));

            loginUser(new String[] { "tpm:plan:query" });
            assertTrue(service.hasPermi(" tpm:plan:query "));
        }

        @Test
        @DisplayName("未授予的权限拒绝，取反为真")
        void rejectsMissingPermission()
        {
            loginUser(new String[] { "tpm:plan:query" });

            assertFalse(service.hasPermi("tpm:plan:remove"));
            assertTrue(service.lacksPermi("tpm:plan:remove"));
            assertFalse(service.lacksPermi("tpm:plan:query"));
        }

        @Test
        @DisplayName("任一权限命中即通过")
        void checksAnyPermission()
        {
            loginUser(new String[] { "tpm:plan:query" });

            assertTrue(service.hasAnyPermi("tpm:plan:remove,tpm:plan:query"));
            assertFalse(service.hasAnyPermi("tpm:plan:remove, tpm:plan:edit"));
            assertFalse(service.hasAnyPermi(""));
        }
    }

    @Nested
    @DisplayName("角色")
    class Roles
    {
        @Test
        @DisplayName("超级管理员与精确角色键通过")
        void acceptsAdminAndExactRole()
        {
            loginUser(new String[0], role("admin"));
            assertTrue(service.hasRole("anything"));

            loginUser(new String[0], role("teacher"));
            assertTrue(service.hasRole(" teacher "));
        }

        @Test
        @DisplayName("空角色、未登录、角色集为空、未命中均拒绝")
        void rejectsMissingRole()
        {
            assertFalse(service.hasRole(""));
            assertFalse(service.hasRole(null));

            security.when(SecurityUtils::getLoginUser).thenReturn(null);
            assertFalse(service.hasRole("teacher"));

            SysUser user = new SysUser();
            user.setRoles(Collections.emptyList());
            LoginUser loginUser = new LoginUser();
            loginUser.setUser(user);
            security.when(SecurityUtils::getLoginUser).thenReturn(loginUser);
            assertFalse(service.hasRole("teacher"));

            loginUser(new String[0], role("student"));
            assertFalse(service.hasRole("teacher"));
        }

        @Test
        @DisplayName("取反语义与正向相反")
        void lacksRoleIsInverse()
        {
            loginUser(new String[0], role("teacher"));

            assertTrue(service.lacksRole("student"));
            assertFalse(service.lacksRole("teacher"));
        }

        @Test
        @DisplayName("任一角色命中即通过")
        void checksAnyRole()
        {
            loginUser(new String[0], role("teacher"));

            assertTrue(service.hasAnyRoles("student,teacher"));
            assertFalse(service.hasAnyRoles("student,admin"));
            assertFalse(service.hasAnyRoles(""));
        }
    }
}
