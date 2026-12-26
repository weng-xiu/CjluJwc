package com.yu.common.utils.sign;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TotpUtilsTest
{
    private static final String RFC_SECRET = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ";

    @Test
    @DisplayName("TOTP：与 RFC 6238 的 SHA1 测试向量一致")
    void rfc6238Vectors()
    {
        assertEquals("287082", TotpUtils.getCode(RFC_SECRET, 59L));
        assertEquals("081804", TotpUtils.getCode(RFC_SECRET, 1111111109L));
        assertEquals("050471", TotpUtils.getCode(RFC_SECRET, 1111111111L));
        assertEquals("005924", TotpUtils.getCode(RFC_SECRET, 1234567890L));
        assertEquals("279037", TotpUtils.getCode(RFC_SECRET, 2000000000L));
    }

    @Test
    @DisplayName("Locale：土耳其大小写与阿拉伯数字环境仍输出 RFC 兼容口令")
    void localeIndependent()
    {
        Locale previous = Locale.getDefault();
        try
        {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            assertArrayEquals("foobar".getBytes(StandardCharsets.US_ASCII),
                    TotpUtils.base32Decode("mzxw 6ytb-oi="));

            Locale.setDefault(Locale.forLanguageTag("ar-EG"));
            assertEquals("287082", TotpUtils.getCode(RFC_SECRET, 59L));
        }
        finally
        {
            Locale.setDefault(previous);
        }
    }

    @Test
    @DisplayName("Base32：逐长度编码与 RFC 4648 一致并可无损回环")
    void base32RoundTrip()
    {
        String[] samples = { "", "f", "fo", "foo", "foob", "fooba", "foobar" };
        String[] encoded = { "", "MY", "MZXQ", "MZXW6", "MZXW6YQ", "MZXW6YTB", "MZXW6YTBOI" };
        for (int i = 0; i < samples.length; i++)
        {
            byte[] raw = samples[i].getBytes(StandardCharsets.US_ASCII);
            assertEquals(encoded[i], TotpUtils.base32Encode(raw));
            assertArrayEquals(raw, TotpUtils.base32Decode(encoded[i]));
        }
        assertArrayEquals("foobar".getBytes(StandardCharsets.US_ASCII),
                TotpUtils.base32Decode("mzxw 6ytb-oi="), "解码应忽略大小写、空格、连字符与填充");
    }

    @Test
    @DisplayName("Base32：拒绝字母表外字符")
    void base32RejectsInvalidCharacters()
    {
        IllegalArgumentException ascii = assertThrows(IllegalArgumentException.class,
                () -> TotpUtils.base32Decode("ABC1"));
        assertTrue(ascii.getMessage().contains("1"));
        assertThrows(IllegalArgumentException.class, () -> TotpUtils.base32Decode("AB中"));
    }

    @Test
    @DisplayName("密钥：生成 160 位随机 Base32 密钥")
    void generateSecret()
    {
        String first = TotpUtils.generateSecret();
        String second = TotpUtils.generateSecret();
        assertTrue(first.matches("[A-Z2-7]{32}"));
        assertTrue(second.matches("[A-Z2-7]{32}"));
        assertNotEquals(first, second);
    }

    @Test
    @DisplayName("校验：接受当前口令与首尾空白，拒绝空值和错误口令")
    void verifyCode()
    {
        String code = TotpUtils.getCode(RFC_SECRET);
        assertTrue(TotpUtils.verify(RFC_SECRET, " " + code + " "));
        assertFalse(TotpUtils.verify(RFC_SECRET, "not-a-code"));
        assertFalse(TotpUtils.verify("", code));
        assertFalse(TotpUtils.verify(RFC_SECRET, " "));
    }

    @Test
    @DisplayName("配置 URI：正确编码发行方和账户并固定互通参数")
    void buildOtpauthUri()
    {
        assertEquals("otpauth://totp/CJLU%20JWC:teacher%201?secret=" + RFC_SECRET
                        + "&issuer=CJLU%20JWC&algorithm=SHA1&digits=6&period=30",
                TotpUtils.buildOtpauthUri("CJLU JWC", "teacher 1", RFC_SECRET));
    }
}
