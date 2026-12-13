package com.yu.common.spi.auth;

/**
 * 多因子认证能力 SPI。
 */
public interface MfaService
{
    /**
     * 用户是否已启用 MFA
     */
    boolean isEnabled(Long userId);

    /**
     * 校验一次性口令
     */
    boolean verifyCode(Long userId, String code);
}
