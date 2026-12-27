package com.yu.framework.web.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Base64;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.Environment;

/**
 * 令牌签名密钥派生与启动期策略测试（G5 覆盖率爬坡 · V8.16 · yu-framework）。
 *
 * <p>锁定：同一 secret 派生稳定密钥与 kid、不同 secret 的 kid 不同；仅本地/测试 profile 允许缺省密钥，
 * 生产 profile 必须 fail-fast；随机密钥满足 HS512 的 64 字节长度。</p>
 *
 * @author G5
 */
class TokenKeySupportTest
{
    @Test
    @DisplayName("签名密钥：SHA-512 派生固定 64 字节且可复现")
    void deriveSignKeyIsStable64Bytes()
    {
        SecretKey first = TokenKeySupport.deriveSignKey("secret-a");
        SecretKey second = TokenKeySupport.deriveSignKey("secret-a");

        assertArrayEquals(first.getEncoded(), second.getEncoded(), "同一 secret 必须派生出同一签名密钥");
        assertEquals(64, first.getEncoded().length, "HS512 建议密钥长度不少于 64 字节");
        assertNotEquals(
                Base64.getEncoder().encodeToString(first.getEncoded()),
                Base64.getEncoder().encodeToString(TokenKeySupport.deriveSignKey("secret-b").getEncoded()));
    }

    @Test
    @DisplayName("kid：SHA-256 前 6 字节十六进制，稳定且随密钥变化")
    void deriveKidIsStable12Hex()
    {
        String kid = TokenKeySupport.deriveKid("secret-a");

        assertEquals(12, kid.length());
        assertTrue(kid.matches("[0-9a-f]{12}"), "kid 必须是 12 位小写十六进制：" + kid);
        assertEquals(kid, TokenKeySupport.deriveKid("secret-a"));
        assertNotEquals(kid, TokenKeySupport.deriveKid("secret-b"));
    }

    @Test
    @DisplayName("缺省密钥策略：仅 dev/it/test 或无 profile 时允许")
    void secretOptionalProfileRules()
    {
        assertTrue(TokenKeySupport.isSecretOptionalProfile(null), "无环境对象按本地处理");

        Environment empty = mock(Environment.class);
        when(empty.getActiveProfiles()).thenReturn(new String[0]);
        assertTrue(TokenKeySupport.isSecretOptionalProfile(empty), "无激活 profile 按本地处理");

        Environment dev = mock(Environment.class);
        when(dev.getActiveProfiles()).thenReturn(new String[] { "dev" });
        assertTrue(TokenKeySupport.isSecretOptionalProfile(dev));

        Environment prod = mock(Environment.class);
        when(prod.getActiveProfiles()).thenReturn(new String[] { "prod" });
        assertFalse(TokenKeySupport.isSecretOptionalProfile(prod), "生产 profile 不得使用一次性随机密钥");

        Environment mixed = mock(Environment.class);
        when(mixed.getActiveProfiles()).thenReturn(new String[] { "prod", "it" });
        assertTrue(TokenKeySupport.isSecretOptionalProfile(mixed), "任一激活 profile 为本地/测试即允许");
    }

    @Test
    @DisplayName("随机密钥：Base64 解码后为 64 字节且每次不同")
    void generateRandomSecretIs64RandomBytes()
    {
        String first = TokenKeySupport.generateRandomSecret();
        String second = TokenKeySupport.generateRandomSecret();

        assertEquals(64, Base64.getDecoder().decode(first).length);
        assertNotEquals(first, second);
    }
}
