package com.yu.framework.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.google.code.kaptcha.impl.DefaultKaptcha;

/**
 * 验证码配置测试（G5 覆盖率爬坡 · V6.38 · yu-framework）。
 *
 * <p>验证码图片参数与数学验证码的文本生成器都从这里下发，锁定两套 Bean 的关键配置不被误改：
 * 普通验证码 160×60/字号 38/4 位/会话键 kaptchaCode；数学验证码 160×60/字号 35/6 位/会话键 kaptchaCodeMath，
 * 且文本生成器指向本仓 KaptchaTextCreator、噪点实现为 NoNoise。</p>
 *
 * @author G5
 */
class CaptchaConfigTest
{
    private final CaptchaConfig config = new CaptchaConfig();

    @Test
    @DisplayName("普通验证码：尺寸、字号、长度与会话键")
    void configuresPlainCaptcha()
    {
        DefaultKaptcha kaptcha = config.getKaptchaBean();

        assertNotNull(kaptcha.getConfig());
        assertEquals("160", kaptcha.getConfig().getProperties().getProperty("kaptcha.image.width"));
        assertEquals("60", kaptcha.getConfig().getProperties().getProperty("kaptcha.image.height"));
        assertEquals("38", kaptcha.getConfig().getProperties().getProperty("kaptcha.textproducer.font.size"));
        assertEquals("4", kaptcha.getConfig().getProperties().getProperty("kaptcha.textproducer.char.length"));
        assertEquals("kaptchaCode", kaptcha.getConfig().getProperties().getProperty("kaptcha.session.key"));
        assertEquals("yes", kaptcha.getConfig().getProperties().getProperty("kaptcha.border"));
        assertEquals("black", kaptcha.getConfig().getProperties().getProperty("kaptcha.textproducer.font.color"));
    }

    @Test
    @DisplayName("数学验证码：文本生成器、长度、字号、噪点与会话键")
    void configuresMathCaptcha()
    {
        DefaultKaptcha kaptcha = config.getKaptchaBeanMath();

        assertNotNull(kaptcha.getConfig());
        assertEquals("com.yu.framework.config.KaptchaTextCreator",
                kaptcha.getConfig().getProperties().getProperty("kaptcha.textproducer.impl"));
        assertEquals("6", kaptcha.getConfig().getProperties().getProperty("kaptcha.textproducer.char.length"));
        assertEquals("35", kaptcha.getConfig().getProperties().getProperty("kaptcha.textproducer.font.size"));
        assertEquals("3", kaptcha.getConfig().getProperties().getProperty("kaptcha.textproducer.char.space"));
        assertEquals("com.google.code.kaptcha.impl.NoNoise",
                kaptcha.getConfig().getProperties().getProperty("kaptcha.noise.impl"));
        assertEquals("kaptchaCodeMath", kaptcha.getConfig().getProperties().getProperty("kaptcha.session.key"));
        assertEquals("105,179,90", kaptcha.getConfig().getProperties().getProperty("kaptcha.border.color"));
    }
}
