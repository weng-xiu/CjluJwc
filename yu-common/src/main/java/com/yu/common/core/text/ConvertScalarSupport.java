package com.yu.common.core.text;

import com.yu.common.utils.text.StringUtils;

/**
 * 字符串/字符/布尔/枚举转换（A-9：从 {@link Convert} 拆出）。
 *
 * @author ruoyi
 */
final class ConvertScalarSupport
{
    private ConvertScalarSupport()
    {
    }

    /** 转换为字符串，null 或转换失败返回默认值 */
    static String toStr(Object value, String defaultValue)
    {
        if (null == value)
        {
            return defaultValue;
        }
        if (value instanceof String)
        {
            return (String) value;
        }
        return value.toString();
    }

    /** 转换为boolean，支持 true/false、yes/no、ok、1/0、是/否 */
    static Boolean toBool(Object value, Boolean defaultValue)
    {
        if (value == null)
        {
            return defaultValue;
        }
        if (value instanceof Boolean)
        {
            return (Boolean) value;
        }
        String valueStr = toStr(value, null);
        if (StringUtils.isEmpty(valueStr))
        {
            return defaultValue;
        }
        valueStr = valueStr.trim().toLowerCase();
        switch (valueStr)
        {
            case "true":
            case "yes":
            case "ok":
            case "1":
            case "是":
                return true;
            case "false":
            case "no":
            case "0":
            case "否":
                return false;
            default:
                return defaultValue;
        }
    }
}
