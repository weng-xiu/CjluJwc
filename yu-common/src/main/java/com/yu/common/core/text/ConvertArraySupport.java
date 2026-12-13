package com.yu.common.core.text;

import com.yu.common.utils.text.StringUtils;

/**
 * 分隔字符串转数组（A-9：从 {@link Convert} 拆出）。
 *
 * @author ruoyi
 */
final class ConvertArraySupport
{
    private ConvertArraySupport()
    {
    }

    /** 转换为Long数组（逗号分隔） */
    static Long[] toLongArray(String str)
    {
        return toLongArray(",", str);
    }

    /** 转换为Long数组 */
    static Long[] toLongArray(String split, String str)
    {
        if (StringUtils.isEmpty(str))
        {
            return new Long[] {};
        }
        String[] arr = str.split(split);
        final Long[] longs = new Long[arr.length];
        for (int i = 0; i < arr.length; i++)
        {
            final Long v = ConvertNumberSupport.toLong(arr[i], null);
            longs[i] = v;
        }
        return longs;
    }

    /** 转换为String数组（逗号分隔） */
    static String[] toStrArray(String str)
    {
        if (StringUtils.isEmpty(str))
        {
            return new String[] {};
        }
        return toStrArray(",", str);
    }

    /** 转换为String数组 */
    static String[] toStrArray(String split, String str)
    {
        return str.split(split);
    }
}
