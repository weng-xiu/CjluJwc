package com.yu.framework.web.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.redis.RedisCache;
import com.yu.common.exception.user.UserPasswordNotMatchException;
import com.yu.common.exception.user.UserPasswordRetryLimitExceedException;
import com.yu.framework.security.context.AuthenticationContextHolder;
import com.yu.common.spi.auth.AuthAccountService;

/**
 * 登录密码校验测试（G5 覆盖率爬坡 · V6.34 · yu-framework）。
 *
 * <p>锁定 G2 的登录锁定语义与密码加载兜底：错次计数键为「账号 + 来源 IP」双维度（非 Web 上下文降级 unknown）；
 * 错密码累加计数并按 lockTime 分钟续期、达上限直接抛重试超限、校验通过清零；缓存对象缺密码时绕过缓存从库重取，
 * 库中也无密码则判定不匹配；管理员解锁按前缀清除全部组合键。Redis 与用户服务全 Mock，不连 Redis/库。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SysPasswordServiceTest
{
    private static final String USERNAME = "admin";

    private static final String RAW_PASSWORD = "admin123";

    private static final String ENCODED_PASSWORD = new BCryptPasswordEncoder().encode(RAW_PASSWORD);

    @Mock
    private RedisCache redisCache;

    @Mock
    private AuthAccountService userService;

    @InjectMocks
    private SysPasswordService sysPasswordService;

    @BeforeEach
    void setUp()
    {
        ReflectionTestUtils.setField(sysPasswordService, "maxRetryCount", 5);
        ReflectionTestUtils.setField(sysPasswordService, "lockTime", 10);
    }

    @AfterEach
    void tearDown()
    {
        AuthenticationContextHolder.clearContext();
    }

    @Test
    @DisplayName("密码错误时计数 +1 并按锁定分钟数续期，抛密码不匹配")
    void incrementsRetryCountOnWrongPassword()
    {
        when(redisCache.getCacheObject(any())).thenReturn(3);
        AuthenticationContextHolder.setContext(new UsernamePasswordAuthenticationToken(USERNAME, "wrong-pass"));

        assertThrows(UserPasswordNotMatchException.class,
                () -> sysPasswordService.validate(user(ENCODED_PASSWORD)));

        ArgumentCaptor<String> key = ArgumentCaptor.forClass(String.class);
        verify(redisCache).setCacheObject(key.capture(), eq(4), eq(10), eq(TimeUnit.MINUTES));
        assertTrue(key.getValue().startsWith("pwd_err_cnt:admin:"));
    }

    @Test
    @DisplayName("首次错误（无计数）从 1 开始计")
    void startsRetryCountFromOne()
    {
        when(redisCache.getCacheObject(any())).thenReturn(null);
        AuthenticationContextHolder.setContext(new UsernamePasswordAuthenticationToken(USERNAME, "wrong-pass"));

        assertThrows(UserPasswordNotMatchException.class,
                () -> sysPasswordService.validate(user(ENCODED_PASSWORD)));

        verify(redisCache).setCacheObject(any(), eq(1), eq(10), eq(TimeUnit.MINUTES));
    }

    @Test
    @DisplayName("达到上限后直接抛重试超限，不再比对密码")
    void rejectsWhenRetryLimitExceeded()
    {
        when(redisCache.getCacheObject(any())).thenReturn(5);
        AuthenticationContextHolder.setContext(new UsernamePasswordAuthenticationToken(USERNAME, RAW_PASSWORD));

        assertThrows(UserPasswordRetryLimitExceedException.class,
                () -> sysPasswordService.validate(user(ENCODED_PASSWORD)));

        verify(redisCache, never()).deleteObject(any(String.class));
        verify(redisCache, never()).deleteObject(anyCollection());
        verify(redisCache, never()).setCacheObject(any(), any(), any(Integer.class), any());
    }

    @Test
    @DisplayName("密码正确时清除错次计数")
    void clearsRetryCountOnSuccess()
    {
        when(redisCache.getCacheObject(any())).thenReturn(2);
        AuthenticationContextHolder.setContext(new UsernamePasswordAuthenticationToken(USERNAME, RAW_PASSWORD));

        sysPasswordService.validate(user(ENCODED_PASSWORD));

        verify(redisCache).deleteObject(any(String.class));
    }

    @Test
    @DisplayName("缓存对象缺密码时从库重取并校验成功")
    void reloadsPasswordWhenCachedUserHasNone()
    {
        SysUser fresh = user(ENCODED_PASSWORD);
        when(userService.selectUserByUserNameWithoutCache(USERNAME)).thenReturn(fresh);

        assertTrue(sysPasswordService.matches(user(null), RAW_PASSWORD));
        verify(userService).selectUserByUserNameWithoutCache(USERNAME);
    }

    @Test
    @DisplayName("库中也取不到密码时判定不匹配")
    void rejectsWhenPasswordUnavailableEverywhere()
    {
        when(userService.selectUserByUserNameWithoutCache(USERNAME)).thenReturn(null);

        assertFalse(sysPasswordService.matches(user(""), RAW_PASSWORD));
    }

    @Test
    @DisplayName("管理员解锁按前缀清除全部账号+IP 组合键")
    void clearsAllKeysByPrefix()
    {
        when(redisCache.keys("pwd_err_cnt:admin:*")).thenReturn(Arrays.asList("pwd_err_cnt:admin:1.1.1.1", "pwd_err_cnt:admin:unknown"));

        sysPasswordService.clearLoginRecordCache(USERNAME);

        verify(redisCache).deleteObject(Arrays.asList("pwd_err_cnt:admin:1.1.1.1", "pwd_err_cnt:admin:unknown"));
    }

    @Test
    @DisplayName("无错次记录时解锁不执行删除")
    void skipsDeleteWhenNoKeys()
    {
        when(redisCache.keys("pwd_err_cnt:admin:*")).thenReturn(Collections.emptyList());

        sysPasswordService.clearLoginRecordCache(USERNAME);

        verify(redisCache, never()).deleteObject(any(String.class));
        verify(redisCache, never()).deleteObject(anyCollection());
    }

    private SysUser user(String encodedPassword)
    {
        SysUser user = new SysUser();
        user.setUserName(USERNAME);
        user.setPassword(encodedPassword);
        return user;
    }
}
