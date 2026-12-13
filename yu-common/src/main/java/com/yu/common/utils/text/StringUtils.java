package com.yu.common.utils.text;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 字符串工具类
 *
 * <p>公开方法按业务实际使用收敛；实现按职责下沉到同包支撑类：
 * {@link StringCheckSupport}（空值判定/去空格）、{@link StringCompareSupport}（包含/前后缀/相等）、
 * {@link StringFormatSupport}（截取/脱敏/格式化/分隔串）、{@link StringNamingSupport}（命名转换/通配匹配/补齐）。</p>
 *
 * @author ruoyi
 */
@SuppressWarnings("deprecation")
public class StringUtils extends org.apache.commons.lang3.StringUtils
{
    /** 获取参数不为空值 */
    public static <T> T nvl(T value, T defaultValue)
    {
        return StringCheckSupport.nvl(value, defaultValue);
    }

    /** 判断一个Collection是否为空， 包含List，Set，Queue */
    public static boolean isEmpty(Collection<?> coll)
    {
        return StringCheckSupport.isEmpty(coll);
    }

    /** 判断一个Collection是否非空，包含List，Set，Queue */
    public static boolean isNotEmpty(Collection<?> coll)
    {
        return StringCheckSupport.isNotEmpty(coll);
    }

    /** 判断一个对象数组是否为空 */
    public static boolean isEmpty(Object[] objects)
    {
        return StringCheckSupport.isEmpty(objects);
    }

    /** 判断一个对象数组是否非空 */
    public static boolean isNotEmpty(Object[] objects)
    {
        return StringCheckSupport.isNotEmpty(objects);
    }

    /** 判断一个Map是否为空 */
    public static boolean isEmpty(Map<?, ?> map)
    {
        return StringCheckSupport.isEmpty(map);
    }

    /** 判断一个Map是否非空 */
    public static boolean isNotEmpty(Map<?, ?> map)
    {
        return StringCheckSupport.isNotEmpty(map);
    }

    /** 判断一个字符串是否为空串 */
    public static boolean isEmpty(String str)
    {
        return StringCheckSupport.isEmpty(str);
    }

    /** 判断一个字符串是否为非空串 */
    public static boolean isNotEmpty(String str)
    {
        return StringCheckSupport.isNotEmpty(str);
    }

    /** 判断一个对象是否为空 */
    public static boolean isNull(Object object)
    {
        return StringCheckSupport.isNull(object);
    }

    /** 判断一个对象是否非空 */
    public static boolean isNotNull(Object object)
    {
        return StringCheckSupport.isNotNull(object);
    }

    /** 去空格 */
    public static String trim(String str)
    {
        return StringCheckSupport.trim(str);
    }

    /** 替换指定字符串的指定区间内字符为"*" */
    public static String hide(CharSequence str, int startInclude, int endExclude)
    {
        return StringFormatSupport.hide(str, startInclude, endExclude);
    }

    /** 截取字符串 */
    public static String substring(final String str, int start)
    {
        return StringFormatSupport.substring(str, start);
    }

    /** 截取字符串 */
    public static String substring(final String str, int start, int end)
    {
        return StringFormatSupport.substring(str, start, end);
    }

    /** 在字符串中查找第一个出现的 `open` 和最后一个出现的 `close` 之间的子字符串 */
    public static String substringBetweenLast(final String str, final String open, final String close)
    {
        return StringFormatSupport.substringBetweenLast(str, open, close);
    }

    /** 判断是否为空，并且不是空白字符 */
    public static boolean hasText(String str)
    {
        return StringCheckSupport.hasText(str);
    }

    /**
     * 格式化文本, {} 表示占位符<br>
     * 例：format("this is {} for {}", "a", "b") -> this is a for b
     */
    public static String format(String template, Object... params)
    {
        return StringFormatSupport.format(template, params);
    }

    /** 是否为http(s)://开头 */
    public static boolean ishttp(String link)
    {
        return StringFormatSupport.ishttp(link);
    }

    /** 字符串转list */
    public static final List<String> str2List(String str, String sep)
    {
        return StringFormatSupport.str2List(str, sep);
    }

    /** 检查子字符串是否存在 */
    public static boolean contains(final CharSequence seq, final CharSequence searchSeq)
    {
        return StringCompareSupport.contains(seq, searchSeq);
    }

    /** 判断给定的collection列表中是否包含数组array 判断给定的数组array中是否包含给定的元素value */
    public static boolean containsAny(Collection<String> collection, String... array)
    {
        return StringCompareSupport.containsAny(collection, array);
    }

    /** 判断是否包含给定数组中的任意一个。 */
    public static boolean containsAny(final CharSequence cs, final CharSequence... searchCharSequences)
    {
        return StringCompareSupport.containsAny(cs, searchCharSequences);
    }

    /** 查找指定字符串是否包含指定字符串列表中的任意一个字符串同时串忽略大小写 */
    public static boolean containsAnyIgnoreCase(CharSequence cs, CharSequence... searchCharSequences)
    {
        return StringCompareSupport.containsAnyIgnoreCase(cs, searchCharSequences);
    }

    /** 检查是否包含要搜索的字符串，忽略大小写 */
    public static boolean containsIgnoreCase(final CharSequence str, final CharSequence searchStr)
    {
        return StringCompareSupport.containsIgnoreCase(str, searchStr);
    }

    /** 检查字符串是否以任意前缀开始 */
    public static boolean startsWithAny(final CharSequence sequence, final CharSequence... searchStrings)
    {
        return StringCompareSupport.startsWithAny(sequence, searchStrings);
    }

    /** 不区分大小写地检查一个字符串是否以指定前缀开头。 */
    public static boolean startsWithIgnoreCase(final CharSequence str, final CharSequence prefix)
    {
        return StringCompareSupport.startsWithIgnoreCase(str, prefix);
    }

    /** 比较两个字符串是否相同 */
    public static boolean equals(final CharSequence cs1, final CharSequence cs2)
    {
        return StringCompareSupport.equals(cs1, cs2);
    }

    /** 替换字符串中所有匹配的字符 */
    public static String replace(final String text, final String searchString, final String replacement)
    {
        return StringCompareSupport.replace(text, searchString, replacement);
    }

    /** 仅当子字符串位于源字符串末尾时才将其移除，否则返回源字符串。 */
    public static String removeEnd(final String str, final String remove)
    {
        return StringCompareSupport.removeEnd(str, remove);
    }

    /** 查找字符串首次出现位置的索引 */
    public static int indexOf(final CharSequence seq, final CharSequence searchSeq)
    {
        return StringCompareSupport.indexOf(seq, searchSeq);
    }

    /** 检查字符串是否以指定的后缀结尾 */
    public static boolean endsWith(final CharSequence str, final CharSequence suffix)
    {
        return StringCompareSupport.endsWith(str, suffix);
    }

    /** 将给定的字符串与数组进行比较 */
    public static boolean equalsAny(final CharSequence string, final CharSequence... searchStrings)
    {
        return StringCompareSupport.equalsAny(string, searchStrings);
    }

    /** 不区分大小写地检查字符序列是否以指定的后缀结尾 */
    public static boolean endsWithIgnoreCase(final CharSequence str, final CharSequence suffix)
    {
        return StringCompareSupport.endsWithIgnoreCase(str, suffix);
    }

    /** 指定范围内查找字符串,忽略大小写 */
    public static int indexOfIgnoreCase(final CharSequence str, final CharSequence searchStr)
    {
        return StringCompareSupport.indexOfIgnoreCase(str, searchStr);
    }

    /** 比较并忽略大小写判断是否等于数组中的任意一个 */
    public static boolean equalsAnyIgnoreCase(final CharSequence string, final CharSequence... searchStrings)
    {
        return StringCompareSupport.equalsAnyIgnoreCase(string, searchStrings);
    }

    /** 驼峰转下划线命名 */
    public static String toUnderScoreCase(String str)
    {
        return StringNamingSupport.toUnderScoreCase(str);
    }

    /** 是否包含字符串 */
    public static boolean inStringIgnoreCase(String str, String... strs)
    {
        return StringNamingSupport.inStringIgnoreCase(str, strs);
    }

    /** 将下划线大写方式命名的字符串转换为驼峰式。例如：HELLO_WORLD->HelloWorld */
    public static String convertToCamelCase(String name)
    {
        return StringNamingSupport.convertToCamelCase(name);
    }

    /** 驼峰式命名法 例如：user_name->userName */
    public static String toCamelCase(String s)
    {
        return StringNamingSupport.toCamelCase(s);
    }

    /** 查找指定字符串是否匹配指定字符串列表中的任意一个字符串 */
    public static boolean matches(String str, List<String> strs)
    {
        return StringNamingSupport.matches(str, strs);
    }

    /** 数字左边补齐0，使之达到指定长度。注意，如果数字转换为字符串后，长度大于size，则只保留 最后size个字符。 */
    public static final String padl(final Number num, final int size)
    {
        return StringNamingSupport.padl(num, size);
    }
}
