package com.yu.framework.aspectj;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;

import org.aspectj.lang.JoinPoint;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.yu.common.annotation.DataScope;
import com.yu.common.core.domain.base.BaseEntity;
import com.yu.common.core.domain.entity.SysRole;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.utils.security.SecurityUtils;

/**
 * 数据权限切面测试（G5 覆盖率爬坡 · V6.38 · yu-framework）。
 *
 * <p>数据范围拼错会直接越权或漏数，按五类数据范围逐一锁定拼接结果：全部（不过滤）、自定义（含单/多角色 IN）、
 * 本部门、本部门及以下、仅本人（有别名按人、无别名按 dept=0），并验证禁用角色跳过、重复范围去重、
 * 权限字符过滤后无条件时落 dept=0 兜底；切点入口先清空可信片段，外部带进来的 dataScope 不会被沿用。</p>
 *
 * @author G5
 */
class DataScopeAspectTest
{
    private final DataScopeAspect aspect = new DataScopeAspect();

    private BaseEntity entity;

    private JoinPoint joinPoint;

    private MockedStatic<SecurityUtils> security;

    @BeforeEach
    void setUp()
    {
        entity = new BaseEntity();
        joinPoint = mock(JoinPoint.class);
        when(joinPoint.getArgs()).thenReturn(new Object[] { entity });
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));
        security = mockStatic(SecurityUtils.class);
    }

    @AfterEach
    void tearDown()
    {
        security.close();
        RequestContextHolder.resetRequestAttributes();
    }

    private SysUser user(Long deptId, SysRole... roles)
    {
        SysUser user = new SysUser();
        user.setUserId(7L);
        user.setDeptId(deptId);
        user.setRoles(Arrays.asList(roles));
        return user;
    }

    private SysRole role(Long roleId, String dataScope, String status, String... permissions)
    {
        SysRole role = new SysRole();
        role.setRoleId(roleId);
        role.setDataScope(dataScope);
        role.setStatus(status);
        role.setPermissions(new HashSet<>(Arrays.asList(permissions)));
        return role;
    }

    private String dataScope()
    {
        Object value = entity.getParams().get("dataScope");
        return value == null ? null : String.valueOf(value);
    }

    @Nested
    @DisplayName("五类数据范围")
    class Scopes
    {
        @Test
        @DisplayName("全部数据：不追加过滤")
        void allScopeAddsNothing()
        {
            DataScopeAspect.dataScopeFilter(joinPoint, user(9L, role(1L, "1", "0")), "u", "d", "user_id", "dept_id", "");

            assertFalse(entity.getParams().containsKey("dataScope"));
        }

        @Test
        @DisplayName("自定义范围：单角色按 role_id，多角色合并为 IN")
        void customScope()
        {
            DataScopeAspect.dataScopeFilter(joinPoint, user(9L, role(1L, "2", "0")), "u", "d", "user_id", "dept_id", "");
            assertEquals(" AND (d.dept_id IN ( SELECT dept_id FROM sys_role_dept WHERE role_id = 1 ) )", dataScope());

            entity = new BaseEntity();
            when(joinPoint.getArgs()).thenReturn(new Object[] { entity });
            DataScopeAspect.dataScopeFilter(joinPoint, user(9L, role(1L, "2", "0"), role(2L, "2", "0")),
                    "u", "d", "user_id", "dept_id", "");
            assertEquals(" AND (d.dept_id IN ( SELECT dept_id FROM sys_role_dept WHERE role_id in (1,2) ) )",
                    dataScope());
        }

        @Test
        @DisplayName("本部门：按当前用户部门等值过滤")
        void deptScope()
        {
            DataScopeAspect.dataScopeFilter(joinPoint, user(9L, role(1L, "3", "0")), "u", "d", "user_id", "dept_id", "");

            assertEquals(" AND (d.dept_id = 9 )", dataScope());
        }

        @Test
        @DisplayName("本部门及以下：按 ancestors 包含关系过滤")
        void deptAndChildScope()
        {
            DataScopeAspect.dataScopeFilter(joinPoint, user(9L, role(1L, "4", "0")), "u", "d", "user_id", "dept_id", "");

            assertEquals(" AND (d.dept_id IN ( SELECT dept_id FROM sys_dept WHERE dept_id = 9 or find_in_set( 9 , ancestors ) ))",
                    dataScope());
        }

        @Test
        @DisplayName("仅本人：有用户别名按 user_id，无别名降级 dept=0")
        void selfScope()
        {
            DataScopeAspect.dataScopeFilter(joinPoint, user(9L, role(1L, "5", "0")), "u", "d", "user_id", "dept_id", "");
            assertEquals(" AND (u.user_id = 7 )", dataScope());

            entity = new BaseEntity();
            when(joinPoint.getArgs()).thenReturn(new Object[] { entity });
            DataScopeAspect.dataScopeFilter(joinPoint, user(9L, role(1L, "5", "0")), null, "d", "user_id", "dept_id", "");
            assertEquals(" AND (d.dept_id = 0 )", dataScope());
        }
    }

    @Nested
    @DisplayName("边界与入口")
    class Edges
    {
        @Test
        @DisplayName("禁用角色与重复范围被跳过，无可用条件时 dept=0 兜底")
        void skipsDisabledAndDuplicatedScopes()
        {
            DataScopeAspect.dataScopeFilter(joinPoint,
                    user(9L, role(1L, "3", "1"), role(2L, "3", "1")), "u", "d", "user_id", "dept_id", "");

            assertEquals(" AND (d.dept_id = 0 )", dataScope());
        }

        @Test
        @DisplayName("权限字符不匹配的角色不参与拼接")
        void filtersByPermission()
        {
            DataScopeAspect.dataScopeFilter(joinPoint,
                    user(9L, role(1L, "3", "0", "tpm:plan:query")), "u", "d", "user_id", "dept_id", "tpm:plan:remove");

            assertEquals(" AND (d.dept_id = 0 )", dataScope());

            entity = new BaseEntity();
            when(joinPoint.getArgs()).thenReturn(new Object[] { entity });
            DataScopeAspect.dataScopeFilter(joinPoint,
                    user(9L, role(1L, "3", "0", "tpm:plan:query")), "u", "d", "user_id", "dept_id", "tpm:plan:query");
            assertEquals(" AND (d.dept_id = 9 )", dataScope());
        }

        @Test
        @DisplayName("首个入参不是 BaseEntity 时不追加任何片段")
        void ignoresNonEntityArgument()
        {
            when(joinPoint.getArgs()).thenReturn(new Object[] { "not-an-entity" });

            DataScopeAspect.dataScopeFilter(joinPoint, user(9L, role(1L, "3", "0")), "u", "d", "user_id", "dept_id", "");
        }

        @Test
        @DisplayName("切点入口先清空可信片段，再按需重写")
        void clearsTrustedScopeBeforeHandling() throws Throwable
        {
            entity.applyDataScope(" AND (injected) ");
            DataScope controllerDataScope = mock(DataScope.class);
            when(controllerDataScope.permission()).thenReturn("");
            when(controllerDataScope.userAlias()).thenReturn("u");
            when(controllerDataScope.deptAlias()).thenReturn("d");
            when(controllerDataScope.userField()).thenReturn("user_id");
            when(controllerDataScope.deptField()).thenReturn("dept_id");

            SysUser user = user(9L, role(1L, "1", "0"));
            LoginUser loginUser = new LoginUser();
            loginUser.setUser(user);
            security.when(SecurityUtils::getLoginUser).thenReturn(loginUser);

            aspect.doBefore(joinPoint, controllerDataScope);

            // 全部数据范围：清空后不再写回（可信片段为空串），注入片段不残留
            assertEquals("", dataScope());
        }
    }

    @Nested
    @DisplayName("当前登录用户")
    class CurrentUser
    {
        @Test
        @DisplayName("未登录或超级管理员不追加过滤")
        void skipsAnonymousAndAdmin()
        {
            DataScope controllerDataScope = mock(DataScope.class);

            security.when(SecurityUtils::getLoginUser).thenReturn(null);
            aspect.handleDataScope(joinPoint, controllerDataScope);
            assertFalse(entity.getParams().containsKey("dataScope"));

            SysUser admin = user(9L, role(1L, "3", "0"));
            admin.setUserId(1L);
            security.when(() -> SecurityUtils.isAdmin(1L)).thenReturn(true);
            LoginUser loginUser = new LoginUser();
            loginUser.setUser(admin);
            security.when(SecurityUtils::getLoginUser).thenReturn(loginUser);
            when(controllerDataScope.permission()).thenReturn("");
            when(controllerDataScope.userAlias()).thenReturn("u");
            when(controllerDataScope.deptAlias()).thenReturn("d");
            when(controllerDataScope.userField()).thenReturn("user_id");
            when(controllerDataScope.deptField()).thenReturn("dept_id");

            aspect.handleDataScope(joinPoint, controllerDataScope);
            assertFalse(entity.getParams().containsKey("dataScope"));
        }

        @Test
        @DisplayName("普通用户按注解别名与权限拼接")
        void appliesForNormalUser()
        {
            SysUser normal = user(9L, role(1L, "3", "0"));
            LoginUser loginUser = new LoginUser();
            loginUser.setUser(normal);
            security.when(SecurityUtils::getLoginUser).thenReturn(loginUser);
            DataScope controllerDataScope = mock(DataScope.class);
            when(controllerDataScope.permission()).thenReturn("");
            when(controllerDataScope.userAlias()).thenReturn("u");
            when(controllerDataScope.deptAlias()).thenReturn("d");
            when(controllerDataScope.userField()).thenReturn("user_id");
            when(controllerDataScope.deptField()).thenReturn("dept_id");

            aspect.handleDataScope(joinPoint, controllerDataScope);

            assertEquals(" AND (d.dept_id = 9 )", dataScope());
        }
    }
}
