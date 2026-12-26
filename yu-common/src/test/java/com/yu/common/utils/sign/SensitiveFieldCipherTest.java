package com.yu.common.utils.sign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SensitiveFieldCipherTest
{
    private static final String KEY = "test-only-encryption-key";

    @Test
    @DisplayName("SM4：中文与二进制安全的随机密文可无损回环")
    void sm4RoundTrip()
    {
        String plainText = "长江大学教务系统-测试明文";
        String first = SensitiveFieldCipher.encrypt(plainText, KEY);
        String second = SensitiveFieldCipher.encrypt(plainText, KEY);
        assertTrue(first.startsWith("SM4:"));
        assertNotEquals(first, second, "随机 IV 不应产生相同密文");
        assertEquals(plainText, SensitiveFieldCipher.decrypt(first, KEY));
        assertEquals(plainText, SensitiveFieldCipher.decrypt(second, KEY));
    }

    @Test
    @DisplayName("空值：有效密钥下原样返回，空密钥始终拒绝")
    void emptyInputsAndKeys()
    {
        assertNull(SensitiveFieldCipher.encrypt(null, KEY));
        assertEquals("", SensitiveFieldCipher.encrypt("", KEY));
        assertNull(SensitiveFieldCipher.decrypt(null, KEY));
        assertEquals("", SensitiveFieldCipher.decrypt("", KEY));
        assertThrows(IllegalArgumentException.class, () -> SensitiveFieldCipher.encrypt("x", ""));
        assertThrows(IllegalArgumentException.class, () -> SensitiveFieldCipher.decrypt("x", null));
    }

    @Test
    @DisplayName("认证：错误密钥与被篡改的认证标签都必须拒绝")
    void rejectsWrongKeyAndTampering()
    {
        String encrypted = SensitiveFieldCipher.encrypt("authenticated", KEY);
        assertThrows(IllegalStateException.class, () -> SensitiveFieldCipher.decrypt(encrypted, "wrong-key"));

        byte[] all = Base64.getDecoder().decode(encrypted.substring(4));
        all[16] ^= 1;
        String tampered = "SM4:" + Base64.getEncoder().encodeToString(all);
        assertThrows(IllegalStateException.class, () -> SensitiveFieldCipher.decrypt(tampered, KEY));
    }

    @Test
    @DisplayName("格式：拒绝过短密文与非法 Base64")
    void rejectsMalformedCiphertext()
    {
        String shortCipher = "SM4:" + Base64.getEncoder().encodeToString(new byte[48]);
        assertThrows(IllegalStateException.class, () -> SensitiveFieldCipher.decrypt(shortCipher, KEY));
        assertThrows(IllegalStateException.class, () -> SensitiveFieldCipher.decrypt("not-base64", KEY));
    }

    @Test
    @DisplayName("兼容：仍可读取旧版 AES-GCM 密文")
    void decryptsLegacyAesGcm() throws Exception
    {
        String plainText = "legacy-ciphertext";
        byte[] iv = new byte[] { 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11 };
        byte[] key = MessageDigest.getInstance("SHA-256").digest(KEY.getBytes(StandardCharsets.UTF_8));
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv));
        byte[] encrypted = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
        byte[] all = new byte[iv.length + encrypted.length];
        System.arraycopy(iv, 0, all, 0, iv.length);
        System.arraycopy(encrypted, 0, all, iv.length, encrypted.length);

        assertEquals(plainText, SensitiveFieldCipher.decrypt(Base64.getEncoder().encodeToString(all), KEY));
    }
}
