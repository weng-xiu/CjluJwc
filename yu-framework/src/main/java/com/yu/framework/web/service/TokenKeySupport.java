package com.yu.framework.web.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Set;

import org.springframework.core.env.Environment;

import io.jsonwebtoken.security.Keys;

/**
 * 令牌签名密钥派生与启动期密钥策略（A-9：从 {@link TokenService} 拆出）。
 *
 * @author yu
 */
final class TokenKeySupport
{
    /** 允许缺省 token.secret 的 profile：仅本地/测试，其余（prod 等）启动即失败。 */
    private static final Set<String> SECRET_OPTIONAL_PROFILES = Set.of("dev", "it", "test");

    private TokenKeySupport()
    {
    }

    /** 由明文密钥派生固定长度的 HMAC 签名密钥（SHA-512 摘要 → 64 字节 → HS512）。 */
    static javax.crypto.SecretKey deriveSignKey(String rawSecret)
    {
        try
        {
            byte[] keyBytes = MessageDigest.getInstance("SHA-512").digest(rawSecret.getBytes(StandardCharsets.UTF_8));
            return Keys.hmacShaKeyFor(keyBytes);
        }
        catch (java.security.NoSuchAlgorithmException e)
        {
            throw new IllegalStateException("SHA-512 不可用，无法初始化令牌签名密钥", e);
        }
    }

    /**
     * S-4：由密钥派生 kid（SHA-256 摘要前 12 位十六进制）。
     *
     * <p>kid 只是密钥的公开标识，不泄露密钥本身（无法从摘要反推 64 字节随机密钥）；
     * 用派生的好处是同一 secret 的所有实例自动得到同一个 kid，无需额外的集中配置项。</p>
     */
    static String deriveKid(String rawSecret)
    {
        try
        {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(rawSecret.getBytes(StandardCharsets.UTF_8));
            // 取前 6 字节（48 位）已足够区分密钥代次；HexFormat 保证字节转十六进制不带符号扩展
            return java.util.HexFormat.of().formatHex(digest, 0, 6);
        }
        catch (java.security.NoSuchAlgorithmException e)
        {
            throw new IllegalStateException("SHA-256 不可用，无法派生令牌 kid", e);
        }
    }

    /** 当前 profile 是否属于允许缺省密钥的本地/测试环境（无激活 profile 时按本地处理）。 */
    static boolean isSecretOptionalProfile(Environment environment)
    {
        String[] profiles = environment == null ? new String[0] : environment.getActiveProfiles();
        if (profiles.length == 0)
        {
            return true;
        }
        for (String profile : profiles)
        {
            if (SECRET_OPTIONAL_PROFILES.contains(profile))
            {
                return true;
            }
        }
        return false;
    }

    /** 生成 64 字节（HS512 建议 >= 64 字节）安全随机密钥，Base64 编码。 */
    static String generateRandomSecret()
    {
        byte[] bytes = new byte[64];
        new SecureRandom().nextBytes(bytes);
        return java.util.Base64.getEncoder().encodeToString(bytes);
    }
}
