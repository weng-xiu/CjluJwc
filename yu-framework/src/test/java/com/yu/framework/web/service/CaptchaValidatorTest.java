package com.yu.framework.web.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.common.constant.CacheConstants;
import com.yu.common.core.redis.RedisCache;
import com.yu.common.exception.user.CaptchaException;
import com.yu.common.exception.user.CaptchaExpireException;

/**
 * 验证码校验组件测试（G5 覆盖率爬坡 · V8.13 · yu-framework）。
 *
 * <p>登录与注册共用同一份验证码校验，锁定：① 缓存无验证码判过期；② 忽略大小写匹配即通过；
 * ③ 不匹配判验证码错误；④ uuid 缺失时按空前缀拼键且不抛空指针。
 * 无论哪种结果验证码都必须删除，防止同一验证码被重放。</p>
 *
 * @author G5
 */
class CaptchaValidatorTest
{
    private RedisCache redisCache;

    private CaptchaValidator validator;

    @BeforeEach
    void setUp()
    {
        redisCache = mock(RedisCache.class);
        validator = new CaptchaValidator();
        ReflectionTestUtils.setField(validator, "redisCache", redisCache);
    }

    @Test
    @DisplayName("缓存无验证码判过期，并始终清理一次性验证码")
    void missingCaptchaExpires()
    {
        when(redisCache.getCacheObject(CacheConstants.CAPTCHA_CODE_KEY + "uuid-1")).thenReturn(null);

        assertThrows(CaptchaExpireException.class, () -> validator.validate("zhangsan", "1234", "uuid-1"));

        verify(redisCache).deleteObject(CacheConstants.CAPTCHA_CODE_KEY + "uuid-1");
    }

    @Test
    @DisplayName("验证码忽略大小写匹配即通过，并清理缓存")
    void matchingCaptchaPassesIgnoreCase()
    {
        when(redisCache.getCacheObject(CacheConstants.CAPTCHA_CODE_KEY + "uuid-2")).thenReturn("AbCd");

        assertDoesNotThrow(() -> validator.validate("zhangsan", "aBcD", "uuid-2"));

        verify(redisCache).deleteObject(CacheConstants.CAPTCHA_CODE_KEY + "uuid-2");
    }

    @Test
    @DisplayName("验证码不匹配判验证码错误，并清理缓存")
    void mismatchedCaptchaFails()
    {
        when(redisCache.getCacheObject(CacheConstants.CAPTCHA_CODE_KEY + "uuid-3")).thenReturn("1234");

        assertThrows(CaptchaException.class, () -> validator.validate("zhangsan", "4321", "uuid-3"));

        verify(redisCache).deleteObject(CacheConstants.CAPTCHA_CODE_KEY + "uuid-3");
    }

    @Test
    @DisplayName("uuid 缺失时按空前缀拼键，不抛空指针")
    void nullUuidFallsBackToEmptyKey()
    {
        when(redisCache.getCacheObject(CacheConstants.CAPTCHA_CODE_KEY)).thenReturn(null);

        assertThrows(CaptchaExpireException.class, () -> validator.validate("zhangsan", "1234", null));

        verify(redisCache).deleteObject(CacheConstants.CAPTCHA_CODE_KEY);
    }
}
