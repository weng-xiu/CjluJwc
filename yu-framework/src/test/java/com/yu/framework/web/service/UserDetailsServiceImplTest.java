package com.yu.framework.web.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.enums.UserStatus;
import com.yu.common.exception.ServiceException;
import com.yu.common.spi.auth.AuthAccountService;
import com.yu.common.utils.i18n.MessageUtils;

class UserDetailsServiceImplTest
{
    private AuthAccountService userService;
    private SysPasswordService passwordService;
    private SysPermissionService permissionService;
    private UserDetailsServiceImpl userDetailsService;
    private MockedStatic<MessageUtils> messages;

    @BeforeEach
    void setUp()
    {
        userService = mock(AuthAccountService.class);
        passwordService = mock(SysPasswordService.class);
        permissionService = mock(SysPermissionService.class);
        userDetailsService = new UserDetailsServiceImpl();
        ReflectionTestUtils.setField(userDetailsService, "userService", userService);
        ReflectionTestUtils.setField(userDetailsService, "passwordService", passwordService);
        ReflectionTestUtils.setField(userDetailsService, "permissionService", permissionService);
        messages = mockStatic(MessageUtils.class);
    }

    @AfterEach
    void tearDown()
    {
        messages.close();
    }

    @Test
    @DisplayName("认证账号不存在、已删除或已停用时均拒绝进入密码校验")
    void rejectsUnavailableAccounts()
    {
        SysUser deleted = user(2L);
        deleted.setDelFlag(UserStatus.DELETED.getCode());
        SysUser disabled = user(3L);
        disabled.setStatus(UserStatus.DISABLE.getCode());
        when(userService.selectUserByUserNameWithoutCache("missing")).thenReturn(null);
        when(userService.selectUserByUserNameWithoutCache("deleted")).thenReturn(deleted);
        when(userService.selectUserByUserNameWithoutCache("disabled")).thenReturn(disabled);
        messages.when(() -> MessageUtils.message("user.not.exists")).thenReturn("用户不存在");
        messages.when(() -> MessageUtils.message("user.password.delete")).thenReturn("用户已删除");
        messages.when(() -> MessageUtils.message("user.blocked")).thenReturn("用户已停用");

        ServiceException missing = assertThrows(ServiceException.class,
                () -> userDetailsService.loadUserByUsername("missing"));
        ServiceException deletedError = assertThrows(ServiceException.class,
                () -> userDetailsService.loadUserByUsername("deleted"));
        ServiceException disabledError = assertThrows(ServiceException.class,
                () -> userDetailsService.loadUserByUsername("disabled"));

        assertEquals("用户不存在", missing.getMessage());
        assertEquals("用户已删除", deletedError.getMessage());
        assertEquals("用户已停用", disabledError.getMessage());
        verifyNoInteractions(passwordService, permissionService);
    }

    @Test
    @DisplayName("正常账号先校验密码，再携带用户、部门和菜单权限创建登录主体")
    void loadsValidAccount()
    {
        SysUser user = user(7L);
        user.setDeptId(11L);
        Set<String> permissions = new HashSet<>();
        permissions.add("system:user:list");
        when(userService.selectUserByUserNameWithoutCache("valid")).thenReturn(user);
        when(permissionService.getMenuPermission(user)).thenReturn(permissions);

        UserDetails details = userDetailsService.loadUserByUsername("valid");

        LoginUser loginUser = (LoginUser) details;
        assertEquals(7L, loginUser.getUserId());
        assertEquals(11L, loginUser.getDeptId());
        assertSame(user, loginUser.getUser());
        assertSame(permissions, loginUser.getPermissions());
        verify(passwordService).validate(user);
        verify(permissionService).getMenuPermission(user);
    }

    @Test
    @DisplayName("密码校验失败时不创建登录主体，也不查询菜单权限")
    void propagatesPasswordValidationFailure()
    {
        SysUser user = user(7L);
        ServiceException failure = new ServiceException("密码校验失败");
        when(userService.selectUserByUserNameWithoutCache("valid")).thenReturn(user);
        doThrow(failure).when(passwordService).validate(user);

        ServiceException actual = assertThrows(ServiceException.class,
                () -> userDetailsService.loadUserByUsername("valid"));

        assertSame(failure, actual);
        verifyNoInteractions(permissionService);
    }

    private SysUser user(Long userId)
    {
        SysUser user = new SysUser();
        user.setUserId(userId);
        user.setUserName("user" + userId);
        user.setDelFlag(UserStatus.OK.getCode());
        user.setStatus(UserStatus.OK.getCode());
        return user;
    }
}
