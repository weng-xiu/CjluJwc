package com.yu.common.core.text;

import java.math.BigDecimal;

/**
 * 类型转换器
 *
 * <p>公开方法按业务实际使用收敛；实现按职责下沉到同包支撑类：
 * {@link ConvertScalarSupport}（字符串/布尔）、{@link ConvertNumberSupport}（数值）、
 * {@link ConvertArraySupport}（分隔串转数组）、{@link ConvertCharsetSupport}（UTF-8 字节串）。</p>
 *
 * @author ruoyi
 */
public class Convert
{
    /** 转换为字符串，null 或转换失败返回默认值 */
    public static String toStr(Object value, String defaultValue)
    {
        return ConvertScalarSupport.toStr(value, defaultValue);
    }

    /** 转换为字符串，null 或转换失败返回 null */
    public static String toStr(Object value)
    {
        return ConvertScalarSupport.toStr(value, null);
    }

    /** 转换为int，null 或转换失败返回默认值 */
    public static Integer toInt(Object value, Integer defaultValue)
    {
        return ConvertNumberSupport.toInt(value, defaultValue);
    }

    /** 转换为int，null 或转换失败返回 null */
    public static Integer toInt(Object value)
    {
        return ConvertNumberSupport.toInt(value, null);
    }

    /** 转换为Long数组（逗号分隔） */
    public static Long[] toLongArray(String str)
    {
        return ConvertArraySupport.toLongArray(str);
    }

    /** 转换为String数组（逗号分隔） */
    public static String[] toStrArray(String str)
    {
        return ConvertArraySupport.toStrArray(str);
    }

    /** 转换为long，null 或转换失败返回 null */
    public static Long toLong(Object value)
    {
        return ConvertNumberSupport.toLong(value, null);
    }

    /** 转换为double，null 或转换失败返回 null */
    public static Double toDouble(Object value)
    {
        return ConvertNumberSupport.toDouble(value, null);
    }

    /** 转换为Float，null 或转换失败返回 null */
    public static Float toFloat(Object value)
    {
        return ConvertNumberSupport.toFloat(value, null);
    }

    /** 转换为boolean，支持 true/false、yes/no、ok、1/0、是/否 */
    public static Boolean toBool(Object value, Boolean defaultValue)
    {
        return ConvertScalarSupport.toBool(value, defaultValue);
    }

    /** 转换为boolean，null 或转换失败返回 null */
    public static Boolean toBool(Object value)
    {
        return ConvertScalarSupport.toBool(value, null);
    }

    /** 转换为BigDecimal，null 或转换失败返回 null */
    public static BigDecimal toBigDecimal(Object value)
    {
        return ConvertNumberSupport.toBigDecimal(value, null);
    }

    /** 将对象转为UTF-8字符串 */
    public static String utf8Str(Object obj)
    {
        return ConvertCharsetSupport.utf8Str(obj);
    }
}
