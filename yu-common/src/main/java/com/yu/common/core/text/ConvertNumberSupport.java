package com.yu.common.core.text;

import java.math.BigDecimal;

import com.yu.common.utils.text.StringUtils;

/**
 * 数值类型转换（A-9：从 {@link Convert} 拆出）。
 *
 * @author ruoyi
 */
final class ConvertNumberSupport
{
    private ConvertNumberSupport()
    {
    }

    /** 转换为int，null 或转换失败返回默认值 */
    static Integer toInt(Object value, Integer defaultValue)
    {
        if (value == null)
        {
            return defaultValue;
        }
        if (value instanceof Integer)
        {
            return (Integer) value;
        }
        if (value instanceof Number)
        {
            return ((Number) value).intValue();
        }
        final String valueStr = ConvertScalarSupport.toStr(value, null);
        if (StringUtils.isEmpty(valueStr))
        {
            return defaultValue;
        }
        try
        {
            return Integer.parseInt(valueStr.trim());
        }
        catch (Exception e)
        {
            // empty-catch-ok: 转换工具公开契约要求非法输入返回调用方默认值
            return defaultValue;
        }
    }

    /** 转换为long，null 或转换失败返回默认值（支持科学计数法） */
    static Long toLong(Object value, Long defaultValue)
    {
        if (value == null)
        {
            return defaultValue;
        }
        if (value instanceof Long)
        {
            return (Long) value;
        }
        if (value instanceof Number)
        {
            return ((Number) value).longValue();
        }
        final String valueStr = ConvertScalarSupport.toStr(value, null);
        if (StringUtils.isEmpty(valueStr))
        {
            return defaultValue;
        }
        try
        {
            // 支持科学计数法
            return new BigDecimal(valueStr.trim()).longValue();
        }
        catch (Exception e)
        {
            // empty-catch-ok: 转换工具公开契约要求非法输入返回调用方默认值
            return defaultValue;
        }
    }

    /** 转换为double，null 或转换失败返回默认值（支持科学计数法） */
    static Double toDouble(Object value, Double defaultValue)
    {
        if (value == null)
        {
            return defaultValue;
        }
        if (value instanceof Double)
        {
            return (Double) value;
        }
        if (value instanceof Number)
        {
            return ((Number) value).doubleValue();
        }
        final String valueStr = ConvertScalarSupport.toStr(value, null);
        if (StringUtils.isEmpty(valueStr))
        {
            return defaultValue;
        }
        try
        {
            // 支持科学计数法
            return new BigDecimal(valueStr.trim()).doubleValue();
        }
        catch (Exception e)
        {
            // empty-catch-ok: 转换工具公开契约要求非法输入返回调用方默认值
            return defaultValue;
        }
    }

    /** 转换为Float，null 或转换失败返回默认值 */
    static Float toFloat(Object value, Float defaultValue)
    {
        if (value == null)
        {
            return defaultValue;
        }
        if (value instanceof Float)
        {
            return (Float) value;
        }
        if (value instanceof Number)
        {
            return ((Number) value).floatValue();
        }
        final String valueStr = ConvertScalarSupport.toStr(value, null);
        if (StringUtils.isEmpty(valueStr))
        {
            return defaultValue;
        }
        try
        {
            return Float.parseFloat(valueStr.trim());
        }
        catch (Exception e)
        {
            // empty-catch-ok: 转换工具公开契约要求非法输入返回调用方默认值
            return defaultValue;
        }
    }

    /** 转换为BigDecimal，null 或转换失败返回默认值 */
    static BigDecimal toBigDecimal(Object value, BigDecimal defaultValue)
    {
        if (value == null)
        {
            return defaultValue;
        }
        if (value instanceof BigDecimal)
        {
            return (BigDecimal) value;
        }
        if (value instanceof Long)
        {
            return new BigDecimal((Long) value);
        }
        if (value instanceof Double)
        {
            return BigDecimal.valueOf((Double) value);
        }
        if (value instanceof Integer)
        {
            return new BigDecimal((Integer) value);
        }
        final String valueStr = ConvertScalarSupport.toStr(value, null);
        if (StringUtils.isEmpty(valueStr))
        {
            return defaultValue;
        }
        try
        {
            return new BigDecimal(valueStr);
        }
        catch (Exception e)
        {
            // empty-catch-ok: 转换工具公开契约要求非法输入返回调用方默认值
            return defaultValue;
        }
    }
}
