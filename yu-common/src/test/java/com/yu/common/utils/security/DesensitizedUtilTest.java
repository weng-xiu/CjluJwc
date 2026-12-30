package com.yu.common.utils.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 脱敏工具测试：密码全星号、车牌按长度隐藏中间位，空值返回空串。
 */
class DesensitizedUtilTest
{
    @Test
    @DisplayName("password：空/null 返回空串，非空按长度输出星号")
    void desensitizePassword()
    {
        assertEquals("", DesensitizedUtil.password(null));
        assertEquals("", DesensitizedUtil.password(""));
        assertEquals("", DesensitizedUtil.password("   "));
        assertEquals("******", DesensitizedUtil.password("abc123"));
    }

    @Test
    @DisplayName("carLicense：空值返回空串，7/8 位隐藏中间，其他长度原样返回")
    void desensitizeCarLicense()
    {
        assertEquals("", DesensitizedUtil.carLicense(null));
        assertEquals("", DesensitizedUtil.carLicense(""));

        String normal = "鄂A12345";
        String maskedNormal = DesensitizedUtil.carLicense(normal);
        assertEquals(normal.length(), maskedNormal.length());
        assertTrue(maskedNormal.contains("*"));
        assertNotEquals(normal, maskedNormal);

        String newEnergy = "鄂A123456";
        String maskedNew = DesensitizedUtil.carLicense(newEnergy);
        assertEquals(newEnergy.length(), maskedNew.length());
        assertTrue(maskedNew.contains("*"));

        assertEquals("short", DesensitizedUtil.carLicense("short"));
    }
}
