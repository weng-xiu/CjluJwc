package com.yu.framework.web.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Date;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;

import com.yu.common.constant.CacheConstants;
import com.yu.common.constant.Constants;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.core.redis.RedisCache;
import com.yu.common.enums.UserStatus;
import com.yu.common.exception.ServiceException;
import com.yu.common.exception.user.BlackListException;
import com.yu.common.exception.user.CaptchaException;
import com.yu.common.exception.user.CaptchaExpireException;
import com.yu.common.exception.user.UserNotExistsException;
import com.yu.common.exception.user.UserPasswordNotMatchException;
import com.yu.common.spi.auth.AuthAccountService;
import com.yu.common.spi.auth.AuthConfigService;
import com.yu.common.spi.auth.MfaService;
import com.yu.common.utils.i18n.MessageUtils;
import com.yu.common.utils.ip.IpUtils;
import com.yu.common.utils.spring.SpringUtils;
import com.yu.framework.manager.AsyncManager;
import com.yu.framework.manager.factory.AsyncFactory;
import com.yu.framework.security.context.AuthenticationContextHolder;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SysLoginServiceTest
{
    private static final String USERNAME = "teacher01";
    private static final String PASSWORD = "StrongPass1";

    @Mock
    private TokenService tokenService;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private RedisCache redisCache;

    @Mock
    private AuthAccountService userService;

    @Mock
    private AuthConfigService configService;

    @Mock
    private CaptchaValidator captchaValidator;

    @Mock
    private MfaService mfaService;

    @Mock
    private UserDetailsServiceImpl userDetailsService;

    private AsyncManager asyncManager;

    private SysLoginService loginService;
    private MockedStatic<SpringUtils> spring;
    private MockedStatic<AsyncManager> async;
    private MockedStatic<AsyncFactory> asyncFactory;
    private MockedStatic<MessageUtils> messages;
    private MockedStatic<IpUtils> ip;

    @BeforeEach
    void setUp()
    {
        loginService = new SysLoginService();
        org.springframework.test.util.ReflectionTestUtils.setField(loginService, "tokenService", tokenService);
        org.springframework.test.util.ReflectionTestUtils.setField(loginService, "authenticationManager", authenticationManager);
        org.springframework.test.util.ReflectionTestUtils.setField(loginService, "redisCache", redisCache);
        org.springframework.test.util.ReflectionTestUtils.setField(loginService, "userService", userService);
        org.springframework.test.util.ReflectionTestUtils.setField(loginService, "configService", configService);
        org.springframework.test.util.ReflectionTestUtils.setField(loginService, "captchaValidator", captchaValidator);
        org.springframework.test.util.ReflectionTestUtils.setField(loginService, "mfaService", mfaService);
        org.springframework.test.util.ReflectionTestUtils.setField(loginService, "userDetailsService", userDetailsService);

        spring = mockStatic(SpringUtils.class);
        ThreadPoolTaskExecutor executor = mock(ThreadPoolTaskExecutor.class);
        spring.when(() -> SpringUtils.getBean("asyncLogExecutor")).thenReturn(executor);
        async = mockStatic(AsyncManager.class);
        asyncManager = mock(AsyncManager.class);
        async.when(AsyncManager::me).thenReturn(asyncManager);
        asyncFactory = mockStatic(AsyncFactory.class);
        messages = mockStatic(MessageUtils.class);
        ip = mockStatic(IpUtils.class);
        ip.when(IpUtils::getIpAddr).thenReturn("127.0.0.1");
    }

    @AfterEach
    void tearDown()
    {
        AuthenticationContextHolder.clearContext();
        ip.close();
        messages.close();
        asyncFactory.close();
        async.close();
        spring.close();
    }

    @Test
    @DisplayName("登录成功：未启用 MFA 时清理缓存、更新登录信息并签发令牌")
    void loginSuccessWithoutMfa()
    {
        LoginUser loginUser = authenticatedUser();
        when(tokenService.createToken(loginUser)).thenReturn("jwt-token");

        assertEquals("jwt-token", loginService.login(USERNAME, PASSWORD, "code", "uuid"));

        verify(redisCache).deleteObject(CacheConstants.PWD_ERR_CNT_KEY + USERNAME);
        verify(redisCache).deleteObject(CacheConstants.SYS_USER_NAME_KEY + USERNAME);
        verify(userService).updateLoginInfo(eq(7L), eq("127.0.0.1"), any(Date.class));
        verify(mfaService).isEnabled(7L);
        verify(mfaService, never()).verifyCode(any(), any());
        asyncFactory.verify(() -> AsyncFactory.recordLogininfor(USERNAME, Constants.LOGIN_SUCCESS, null));
        assertNull(AuthenticationContextHolder.getContext());
    }

    @Test
    @DisplayName("MFA：启用后校验去除首尾空白的一次性口令")
    void loginSuccessWithMfa()
    {
        LoginUser loginUser = authenticatedUser();
        when(mfaService.isEnabled(7L)).thenReturn(true);
        when(mfaService.verifyCode(7L, "123456")).thenReturn(true);
        when(tokenService.createToken(loginUser)).thenReturn("mfa-token");

        assertEquals("mfa-token", loginService.login(USERNAME, PASSWORD, "code", "uuid", " 123456 "));
        verify(mfaService).verifyCode(7L, "123456");
    }

    @Test
    @DisplayName("MFA：口令缺失或错误时拒绝签发令牌")
    void rejectsMfaFailure()
    {
        authenticatedUser();
        when(mfaService.isEnabled(7L)).thenReturn(true);

        ServiceException error = assertThrows(ServiceException.class,
                () -> loginService.login(USERNAME, PASSWORD, "code", "uuid", " "));
        assertEquals("MFA 校验失败：一次性口令不正确或已过期", error.getMessage());
        verify(tokenService, never()).createToken(any());
        verify(redisCache, never()).deleteObject(any(String.class));
        asyncFactory.verify(() -> AsyncFactory.recordLogininfor(USERNAME, Constants.LOGIN_SUCCESS, null), never());
        asyncFactory.verify(() -> AsyncFactory.recordLogininfor(USERNAME, Constants.LOGIN_FAIL, "MFA 校验失败"));
        assertNull(AuthenticationContextHolder.getContext());
    }

    @Test
    @DisplayName("认证失败：密码错误与通用异常映射为不同业务异常")
    void mapsAuthenticationFailures()
    {
        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("bad"), new IllegalStateException("denied"));
        assertThrows(UserPasswordNotMatchException.class,
                () -> loginService.login(USERNAME, PASSWORD, "code", "uuid"));
        assertNull(AuthenticationContextHolder.getContext());

        ServiceException error = assertThrows(ServiceException.class,
                () -> loginService.login(USERNAME, PASSWORD, "code", "uuid"));
        assertEquals("denied", error.getMessage());
        assertNull(AuthenticationContextHolder.getContext());
    }

    @Test
    @DisplayName("验证码：过期和错误均保留原异常并停止认证")
    void propagatesCaptchaFailures()
    {
        when(configService.selectCaptchaEnabled()).thenReturn(true);
        CaptchaExpireException expired = new CaptchaExpireException();
        doThrow(expired).when(captchaValidator).validate(USERNAME, "code", "uuid");
        assertSame(expired, assertThrows(CaptchaExpireException.class,
                () -> loginService.validateCaptcha(USERNAME, "code", "uuid")));

        CaptchaException invalid = new CaptchaException();
        doThrow(invalid).when(captchaValidator).validate(USERNAME, "code", "uuid");
        assertSame(invalid, assertThrows(CaptchaException.class,
                () -> loginService.validateCaptcha(USERNAME, "code", "uuid")));
        verify(authenticationManager, never()).authenticate(any());
    }

    @Test
    @DisplayName("前置校验：空账号、非法密码长度和非法用户名长度均被拒绝")
    void rejectsInvalidCredentialsBeforeAuthentication()
    {
        assertThrows(UserNotExistsException.class, () -> loginService.loginPreCheck("", PASSWORD));
        assertThrows(UserPasswordNotMatchException.class, () -> loginService.loginPreCheck(USERNAME, "a"));
        assertThrows(UserPasswordNotMatchException.class, () -> loginService.loginPreCheck("a", PASSWORD));
        verify(authenticationManager, never()).authenticate(any());
    }

    @Test
    @DisplayName("前置校验：命中 IP 黑名单时拒绝登录")
    void rejectsBlacklistedIp()
    {
        when(configService.selectConfigByKey("sys.login.blackIPList")).thenReturn("10.0.0.1");
        ip.when(() -> IpUtils.isMatchedIp("10.0.0.1", "127.0.0.1")).thenReturn(true);

        assertThrows(BlackListException.class, () -> loginService.loginPreCheck(USERNAME, PASSWORD));
        verify(authenticationManager, never()).authenticate(any());
    }

    @Test
    @DisplayName("第三方免登：已映射用户签发令牌、清理缓存并记录免登审计")
    void loginBySso_success()
    {
        SysUser user = ssoUser();
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(9L);
        when(userService.selectUserByUserNameWithoutCache("zhangsan")).thenReturn(user);
        when(mfaService.isEnabled(9L)).thenReturn(false);
        when(userDetailsService.createLoginUser(user)).thenReturn(loginUser);
        when(tokenService.createToken(loginUser)).thenReturn("sso-token");

        assertEquals("sso-token", loginService.loginBySso("zhangsan", "wecom"));

        verify(redisCache).deleteObject(CacheConstants.PWD_ERR_CNT_KEY + "zhangsan");
        verify(redisCache).deleteObject(CacheConstants.SYS_USER_NAME_KEY + "zhangsan");
        verify(userService).updateLoginInfo(eq(9L), eq("127.0.0.1"), any(Date.class));
        asyncFactory.verify(() -> AsyncFactory.recordLogininfor("zhangsan", Constants.LOGIN_SUCCESS, "wecom 免登成功"));
    }

    @Test
    @DisplayName("第三方免登：空账号、用户不存在、已删除/停用均拒绝")
    void loginBySso_rejectsInvalidUsers()
    {
        assertThrows(ServiceException.class, () -> loginService.loginBySso("", "wecom"));

        messages.when(() -> MessageUtils.message("user.not.exists")).thenReturn("用户不存在");
        ServiceException missing = assertThrows(ServiceException.class,
                () -> loginService.loginBySso("ghost", "wecom"));
        assertEquals("用户不存在", missing.getMessage());

        SysUser deleted = ssoUser();
        deleted.setDelFlag(UserStatus.DELETED.getCode());
        when(userService.selectUserByUserNameWithoutCache("deleted")).thenReturn(deleted);
        messages.when(() -> MessageUtils.message("user.password.delete")).thenReturn("用户已删除");
        assertEquals("用户已删除", assertThrows(ServiceException.class,
                () -> loginService.loginBySso("deleted", "wecom")).getMessage());

        SysUser disabled = ssoUser();
        disabled.setStatus(UserStatus.DISABLE.getCode());
        when(userService.selectUserByUserNameWithoutCache("disabled")).thenReturn(disabled);
        messages.when(() -> MessageUtils.message("user.blocked")).thenReturn("用户已停用");
        assertEquals("用户已停用", assertThrows(ServiceException.class,
                () -> loginService.loginBySso("disabled", "wecom")).getMessage());
    }

    @Test
    @DisplayName("第三方免登：启用 MFA 的账号拒绝走免登，不签发令牌")
    void loginBySso_rejectsMfaEnabledAccount()
    {
        SysUser user = ssoUser();
        when(userService.selectUserByUserNameWithoutCache("zhangsan")).thenReturn(user);
        when(mfaService.isEnabled(9L)).thenReturn(true);

        ServiceException error = assertThrows(ServiceException.class,
                () -> loginService.loginBySso("zhangsan", "wecom"));

        assertTrue(error.getMessage().contains("多因子"));
        verify(tokenService, never()).createToken(any());
        asyncFactory.verify(() -> AsyncFactory.recordLogininfor("zhangsan", Constants.LOGIN_FAIL, "MFA 账号不允许免登"));
    }

    private SysUser ssoUser()
    {
        SysUser user = new SysUser();
        user.setUserId(9L);
        user.setUserName("zhangsan");
        user.setStatus("0");
        user.setDelFlag("0");
        return user;
    }

    private LoginUser authenticatedUser()
    {
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(7L);
        Authentication authentication = mock(Authentication.class);
        when(authentication.getPrincipal()).thenReturn(loginUser);
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        return loginUser;
    }
}
