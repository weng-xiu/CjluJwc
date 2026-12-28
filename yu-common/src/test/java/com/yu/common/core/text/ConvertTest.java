package com.yu.common.core.text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * G5：{@link Convert} 的契约测试。
 *
 * <p>这个类是全仓最底层的类型转换器，几乎每个 Controller 的入参转换、
 * Excel 导出、字典回填都要经过它。它的错误语义是「转换失败不抛异常、返回默认值」，
 * 所以一旦某个分支退化，表现不是崩溃而是**静默变成 null 或 0**，最容易被忽略。
 * 本测试把保留的每条规则的正例与退化分支都钉住。</p>
 */
class ConvertTest
{
    @Test
    @DisplayName("toStr：null 返回默认值，非字符串走 toString")
    void toStr()
    {
        assertEquals("x", Convert.toStr(null, "x"), "null 必须回落到默认值");
        assertNull(Convert.toStr(null), "无默认值时必须是 null 而不是字符串 \"null\"");
        assertEquals("abc", Convert.toStr("abc"));
        assertEquals("123", Convert.toStr(123));
        assertEquals("true", Convert.toStr(Boolean.TRUE));
    }

    @Test
    @DisplayName("toInt：Number 截断小数，字符串解析失败回落默认值")
    void toInt()
    {
        assertEquals(Integer.valueOf(42), Convert.toInt("42"));
        assertEquals(Integer.valueOf(3), Convert.toInt(3.9d), "Number 走 intValue，直接截断而不是四舍五入");
        assertEquals(Integer.valueOf(-1), Convert.toInt("abc", -1), "脏值必须回落默认值");
        assertNull(Convert.toInt("abc"), "无默认值时脏值是 null，不能是 0（0 会被当成合法值继续跑）");
    }

    @Test
    @DisplayName("toLong：支持科学计数法（雪花 ID / Excel 数字文本常出现）")
    void toLong()
    {
        assertEquals(Long.valueOf(123456789012L), Convert.toLong("123456789012"));
        assertEquals(Long.valueOf(1000L), Convert.toLong("1E3"), "科学计数法必须能解析");
        assertEquals(Long.valueOf(9L), Convert.toLong(9.9d));
        assertEquals(Long.valueOf(-1L), ConvertNumberSupport.toLong("abc", -1L));
    }

    @Test
    @DisplayName("toDouble / toFloat：脏值回落默认值")
    void toDoubleFloat()
    {
        assertEquals(1.25d, Convert.toDouble("1.25"), 0.0001d);
        assertEquals(2.5d, Convert.toDouble(2.5d), 0.0001d);
        assertEquals(-1d, ConvertNumberSupport.toDouble("x", -1d), 0.0001d);
        assertEquals(2.5f, Convert.toFloat("2.5"), 0.0001f);
        assertEquals(0f, ConvertNumberSupport.toFloat("x", 0f), 0.0001f);
    }

    @Test
    @DisplayName("toBool：中文/英文/数字三种真值写法都认，无法识别回落默认值")
    void toBool()
    {
        assertTrue(Convert.toBool(Boolean.TRUE));
        assertTrue(Convert.toBool("true"));
        assertTrue(Convert.toBool(" YES "), "要 trim + 忽略大小写");
        assertTrue(Convert.toBool("1"));
        assertTrue(Convert.toBool("是"));

        assertFalse(Convert.toBool("false"));
        assertFalse(Convert.toBool("no"));
        assertFalse(Convert.toBool("0"));
        assertFalse(Convert.toBool("否"));

        assertNull(Convert.toBool("maybe"), "无法识别必须是 null，不能默认 true");
        assertEquals(Boolean.TRUE, Convert.toBool(null, Boolean.TRUE));
    }

    @Test
    @DisplayName("数组：空串返回空数组，脏元素逐个回落")
    void arrays()
    {
        assertArrayEquals(new Long[] { 1L, 2L }, Convert.toLongArray("1,2"));
        assertArrayEquals(new Long[] {}, Convert.toLongArray(null));
        assertArrayEquals(new String[] { "a", "b" }, Convert.toStrArray("a,b"));
        assertArrayEquals(new String[] {}, Convert.toStrArray(""));
        assertArrayEquals(new String[] { "a", "b" }, ConvertArraySupport.toStrArray("#", "a#b"));
    }

    @Test
    @DisplayName("toBigDecimal：精度不被 double 污染")
    void bigNumbers()
    {
        assertEquals(new BigDecimal("1.10"), Convert.toBigDecimal("1.10"), "必须保留尾随零，金额展示依赖它");
        assertEquals(BigDecimal.ONE, ConvertNumberSupport.toBigDecimal("abc", BigDecimal.ONE));
    }

    @Test
    @DisplayName("utf8Str：对象按 UTF-8 转字符串")
    void utf8Str()
    {
        assertEquals("中文", Convert.utf8Str("中文"));
        assertEquals("123", Convert.utf8Str(123));
        assertNull(Convert.utf8Str(null));
    }

    @Test
    @DisplayName("数值转换：null/空串回落默认值，目标类型直通不重复解析")
    void numericConversionDefaultsAndPassthrough()
    {
        assertEquals(Integer.valueOf(5), Convert.toInt(null, 5));
        assertEquals(Integer.valueOf(5), Convert.toInt("", 5));
        assertEquals(Integer.valueOf(5), Convert.toInt("   ", 5));
        assertEquals(Integer.valueOf(7), Convert.toInt(Integer.valueOf(7)));
        assertEquals(Integer.valueOf(8), Convert.toInt(Long.valueOf(8L)));

        assertEquals(Long.valueOf(5L), ConvertNumberSupport.toLong(null, 5L));
        assertEquals(Long.valueOf(5L), ConvertNumberSupport.toLong("", 5L));
        assertEquals(Long.valueOf(8L), ConvertNumberSupport.toLong(Long.valueOf(8L), 0L));
        assertEquals(Long.valueOf(9L), ConvertNumberSupport.toLong(Integer.valueOf(9), 0L));

        assertEquals(1.5d, ConvertNumberSupport.toDouble(null, 1.5d), 0.0001d);
        assertEquals(1.5d, ConvertNumberSupport.toDouble("", 1.5d), 0.0001d);
        assertEquals(2.5d, ConvertNumberSupport.toDouble(Double.valueOf(2.5d), 0d), 0.0001d);
        assertEquals(3.0d, ConvertNumberSupport.toDouble(Integer.valueOf(3), 0d), 0.0001d);

        assertEquals(1.5f, ConvertNumberSupport.toFloat(null, 1.5f), 0.0001f);
        assertEquals(1.5f, ConvertNumberSupport.toFloat("", 1.5f), 0.0001f);
        assertEquals(2.5f, ConvertNumberSupport.toFloat(Float.valueOf(2.5f), 0f), 0.0001f);
        assertEquals(3.0f, ConvertNumberSupport.toFloat(Integer.valueOf(3), 0f), 0.0001f);

        assertEquals(BigDecimal.ONE, ConvertNumberSupport.toBigDecimal(null, BigDecimal.ONE));
        assertEquals(BigDecimal.ONE, ConvertNumberSupport.toBigDecimal("", BigDecimal.ONE));
        assertEquals(BigDecimal.TEN, ConvertNumberSupport.toBigDecimal(BigDecimal.TEN, BigDecimal.ONE));
        assertEquals(BigDecimal.valueOf(5L), ConvertNumberSupport.toBigDecimal(5L, BigDecimal.ONE));
        assertEquals(BigDecimal.valueOf(2.5d), ConvertNumberSupport.toBigDecimal(2.5d, BigDecimal.ONE));
        assertEquals(BigDecimal.valueOf(3), ConvertNumberSupport.toBigDecimal(3, BigDecimal.ONE));
    }

    @Test
    @DisplayName("字符集转换：byte[]/Byte[]/ByteBuffer 与 charset 为空分支")
    void charsetSupportBranches()
    {
        byte[] utf8 = "中文".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        assertEquals("中文", Convert.utf8Str(utf8));
        assertEquals("中", Convert.utf8Str(new byte[] { (byte) 0xE4, (byte) 0xB8, (byte) 0xAD }));
        Byte[] boxed = new Byte[] { utf8[0], utf8[1], utf8[2] };
        assertEquals("中", Convert.utf8Str(boxed));
        assertEquals("中文", Convert.utf8Str(java.nio.ByteBuffer.wrap(utf8)));

        assertEquals("utf8", ConvertCharsetSupport.str("utf8", java.nio.charset.StandardCharsets.UTF_8));
        assertNull(ConvertCharsetSupport.str((Object) null, java.nio.charset.StandardCharsets.UTF_8));
        assertNull(ConvertCharsetSupport.str((byte[]) null, java.nio.charset.StandardCharsets.UTF_8));
        assertEquals("AB", ConvertCharsetSupport.str(new byte[] { 'A', 'B' }, null));
        assertEquals("AB", ConvertCharsetSupport.str(java.nio.ByteBuffer.wrap(new byte[] { 'A', 'B' }), null));
        assertEquals("123", ConvertCharsetSupport.str(123, null));
    }
}
