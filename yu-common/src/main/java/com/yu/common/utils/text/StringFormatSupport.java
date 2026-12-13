package com.yu.common.utils.text;

import java.util.ArrayList;
import java.util.List;

import com.yu.common.constant.Constants;
import com.yu.common.core.text.StrFormatter;

/**
 * 字符串截取、脱敏、格式化与分隔串转换（A-9：从 {@link StringUtils} 拆出）。
 *
 * @author ruoyi
 */
final class StringFormatSupport
{
    /** 空字符串 */
    private static final String NULLSTR = "";

    /** 星号 */
    private static final char ASTERISK = '*';

    private StringFormatSupport()
    {
    }

    /** 替换指定字符串的指定区间内字符为"*" */
    static String hide(CharSequence str, int startInclude, int endExclude)
    {
        if (org.apache.commons.lang3.StringUtils.isEmpty(str))
        {
            return NULLSTR;
        }
        final int strLength = str.length();
        if (startInclude > strLength)
        {
            return NULLSTR;
        }
        if (endExclude > strLength)
        {
            endExclude = strLength;
        }
        if (startInclude > endExclude)
        {
            // 如果起始位置大于结束位置，不替换
            return NULLSTR;
        }
        final char[] chars = new char[strLength];
        for (int i = 0; i < strLength; i++)
        {
            if (i >= startInclude && i < endExclude)
            {
                chars[i] = ASTERISK;
            }
            else
            {
                chars[i] = str.charAt(i);
            }
        }
        return new String(chars);
    }

    /** 截取字符串 */
    static String substring(final String str, int start)
    {
        if (str == null)
        {
            return NULLSTR;
        }

        if (start < 0)
        {
            start = str.length() + start;
        }

        if (start < 0)
        {
            start = 0;
        }
        if (start > str.length())
        {
            return NULLSTR;
        }

        return str.substring(start);
    }

    /** 截取字符串（指定结束位置） */
    static String substring(final String str, int start, int end)
    {
        if (str == null)
        {
            return NULLSTR;
        }

        if (end < 0)
        {
            end = str.length() + end;
        }
        if (start < 0)
        {
            start = str.length() + start;
        }

        if (end > str.length())
        {
            end = str.length();
        }

        if (start > end)
        {
            return NULLSTR;
        }

        if (start < 0)
        {
            start = 0;
        }
        if (end < 0)
        {
            end = 0;
        }

        return str.substring(start, end);
    }

    /** 在字符串中查找第一个出现的 `open` 和最后一个出现的 `close` 之间的子字符串 */
    static String substringBetweenLast(final String str, final String open, final String close)
    {
        if (StringCheckSupport.isEmpty(str) || StringCheckSupport.isEmpty(open)
                || StringCheckSupport.isEmpty(close))
        {
            return NULLSTR;
        }
        final int start = str.indexOf(open);
        if (start != org.apache.commons.lang3.StringUtils.INDEX_NOT_FOUND)
        {
            final int end = str.lastIndexOf(close);
            if (end != org.apache.commons.lang3.StringUtils.INDEX_NOT_FOUND)
            {
                return str.substring(start + open.length(), end);
            }
        }
        return NULLSTR;
    }

    /**
     * 格式化文本, {} 表示占位符<br>
     * 此方法只是简单将占位符 {} 按照顺序替换为参数<br>
     * 如果想输出 {} 使用 \\转义 { 即可，如果想输出 {} 之前的 \ 使用双转义符 \\\\ 即可<br>
     */
    static String format(String template, Object... params)
    {
        if (StringCheckSupport.isEmpty(params) || StringCheckSupport.isEmpty(template))
        {
            return template;
        }
        return StrFormatter.format(template, params);
    }

    /** 是否为http(s)://开头 */
    static boolean ishttp(String link)
    {
        return StringCompareSupport.startsWithAny(link, Constants.HTTP, Constants.HTTPS);
    }

    /** 字符串转list */
    static List<String> str2List(String str, String sep)
    {
        return str2List(str, sep, true, false);
    }

    /** 字符串转list（可指定是否过滤空白与去首尾空格） */
    static List<String> str2List(String str, String sep, boolean filterBlank, boolean trim)
    {
        List<String> list = new ArrayList<String>();
        if (StringCheckSupport.isEmpty(str))
        {
            return list;
        }

        // 过滤空白字符串
        if (filterBlank && org.apache.commons.lang3.StringUtils.isBlank(str))
        {
            return list;
        }
        String[] split = str.split(sep);
        for (String string : split)
        {
            if (filterBlank && org.apache.commons.lang3.StringUtils.isBlank(string))
            {
                continue;
            }
            if (trim)
            {
                string = string.trim();
            }
            list.add(string);
        }

        return list;
    }
}
