package com.yu.common.utils.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.exception.ServiceException;

/**
 * 安全上下文工具测试：登录用户解析、未登录异常、密码加密匹配、管理员判定与权限匹配。
 */
class SecurityUtilsTest
{
    @AfterEach
    void clearContext()
    {
        SecurityContextHolder.clearContext();
    }

    private LoginUser bindLoginUser(Long userId)
    {
        SysUser user = new SysUser();
        user.setUserName("alice");
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(userId);
        loginUser.setDeptId(8L);
        loginUser.setUser(user);
        loginUser.setPermissions(new LinkedHashSet<>(Arrays.asList("system:user:*", null, " ", "*:*:*")));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(loginUser, null, List.of()));
        return loginUser;
    }

    @Test
    @DisplayName("已登录：返回上下文中的 LoginUser 与用户/账号信息")
    void resolvesLoginUserFromContext()
    {
        LoginUser loginUser = bindLoginUser(7L);

        assertEquals(loginUser, SecurityUtils.getLoginUser());
        assertEquals(7L, SecurityUtils.getUserId());
        assertEquals("alice", SecurityUtils.getUsername());
        assertInstanceOf(UsernamePasswordAuthenticationToken.class, SecurityUtils.getAuthentication());
    }

    @Test
    @DisplayName("未登录：用户信息/用户ID/账户名读取均抛 401 业务异常")
    void throwsUnauthorizedWhenAnonymous()
    {
        SecurityContextHolder.clearContext();

        ServiceException userEx = assertThrows(ServiceException.class, SecurityUtils::getLoginUser);
        assertTrue(userEx.getMessage().contains("获取用户信息异常"));
        ServiceException idEx = assertThrows(ServiceException.class, SecurityUtils::getUserId);
        assertTrue(idEx.getMessage().contains("获取用户ID异常"));
        ServiceException nameEx = assertThrows(ServiceException.class, SecurityUtils::getUsername);
        assertTrue(nameEx.getMessage().contains("获取用户账户异常"));
    }

    @Test
    @DisplayName("密码：BCrypt 加密后可匹配明文，错误密码不匹配")
    void passwordEncodeAndMatch()
    {
        String encoded = SecurityUtils.encryptPassword("P@ssw0rd");
        assertTrue(encoded.startsWith("$2"));
        assertTrue(SecurityUtils.matchesPassword("P@ssw0rd", encoded));
        assertFalse(SecurityUtils.matchesPassword("wrong", encoded));
    }

    @Test
    @DisplayName("管理员判定：仅 userId 为 1 是管理员，null 安全返回 false")
    void adminDetection()
    {
        assertTrue(SecurityUtils.isAdmin(1L));
        assertTrue(SecurityUtils.isAdmin((Long) 1L));
        assertFalse(SecurityUtils.isAdmin(2L));
        assertFalse(SecurityUtils.isAdmin((Long) null));

        bindLoginUser(1L);
        assertTrue(SecurityUtils.isAdmin());
    }

    @Test
    @DisplayName("权限判定：通配授权可匹配，空白项被过滤，无匹配返回 false")
    void permissionMatching()
    {
        Set<String> wildcard = new LinkedHashSet<>(List.of("*:*:*"));
        assertTrue(SecurityUtils.hasPermi(wildcard, "system:user:list"));

        Set<String> patterns = new LinkedHashSet<>(Arrays.asList("system:user:*", null, " "));
        assertTrue(SecurityUtils.hasPermi(patterns, "system:user:list"));
        assertFalse(SecurityUtils.hasPermi(patterns, "system:role:list"));

        bindLoginUser(7L);
        assertTrue(SecurityUtils.hasPermi("brm:teacher:list"));
    }
}
