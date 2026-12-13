package com.yu.common.spi.auth;

/**
 * 认证所需的参数配置能力 SPI。
 */
public interface AuthConfigService
{
    /**
     * 获取验证码开关
     */
    boolean selectCaptchaEnabled();

    /**
     * 根据键名查询参数值
     */
    String selectConfigByKey(String configKey);
}
