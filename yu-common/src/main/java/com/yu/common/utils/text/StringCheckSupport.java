package com.yu.common.utils.text;

import java.util.Collection;
import java.util.Map;

/**
 * 字符串/集合/Map 的空值判定与去空格（A-9：从 {@link StringUtils} 拆出）。
 *
 * @author ruoyi
 */
final class StringCheckSupport
{
    /** 空字符串 */
    private static final String NULLSTR = "";

    private StringCheckSupport()
    {
    }

    /** 获取参数不为空值 */
    static <T> T nvl(T value, T defaultValue)
    {
        return value != null ? value : defaultValue;
    }

    /** 判断一个Collection是否为空， 包含List，Set，Queue */
    static boolean isEmpty(Collection<?> coll)
    {
        return isNull(coll) || coll.isEmpty();
    }

    /** 判断一个Collection是否非空，包含List，Set，Queue */
    static boolean isNotEmpty(Collection<?> coll)
    {
        return !isEmpty(coll);
    }

    /** 判断一个对象数组是否为空 */
    static boolean isEmpty(Object[] objects)
    {
        return isNull(objects) || (objects.length == 0);
    }

    /** 判断一个对象数组是否非空 */
    static boolean isNotEmpty(Object[] objects)
    {
        return !isEmpty(objects);
    }

    /** 判断一个Map是否为空 */
    static boolean isEmpty(Map<?, ?> map)
    {
        return isNull(map) || map.isEmpty();
    }

    /** 判断一个Map是否非空 */
    static boolean isNotEmpty(Map<?, ?> map)
    {
        return !isEmpty(map);
    }

    /** 判断一个字符串是否为空串 */
    static boolean isEmpty(String str)
    {
        return isNull(str) || NULLSTR.equals(str.trim());
    }

    /** 判断一个字符串是否为非空串 */
    static boolean isNotEmpty(String str)
    {
        return !isEmpty(str);
    }

    /** 判断一个对象是否为空 */
    static boolean isNull(Object object)
    {
        return object == null;
    }

    /** 判断一个对象是否非空 */
    static boolean isNotNull(Object object)
    {
        return !isNull(object);
    }

    /** 去空格 */
    static String trim(String str)
    {
        return (str == null ? "" : str.trim());
    }

    /** 判断是否为空，并且不是空白字符 */
    static boolean hasText(String str)
    {
        return (str != null && !str.isEmpty() && containsText(str));
    }

    private static boolean containsText(CharSequence str)
    {
        int strLen = str.length();
        for (int i = 0; i < strLen; i++)
        {
            if (!Character.isWhitespace(str.charAt(i)))
            {
                return true;
            }
        }
        return false;
    }
}
