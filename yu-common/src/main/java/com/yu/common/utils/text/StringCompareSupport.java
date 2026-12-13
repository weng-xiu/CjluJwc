package com.yu.common.utils.text;

import java.util.Collection;

import org.apache.commons.lang3.Strings;

/**
 * 字符串包含/前后缀/相等/替换判定（A-9：从 {@link StringUtils} 拆出）。
 *
 * @author ruoyi
 */
@SuppressWarnings("deprecation")
final class StringCompareSupport
{
    private StringCompareSupport()
    {
    }

    /** 检查子字符串是否存在 */
    static boolean contains(final CharSequence seq, final CharSequence searchSeq)
    {
        return Strings.CS.contains(seq, searchSeq);
    }

    /** 判断给定的collection列表中是否包含数组array 判断给定的数组array中是否包含给定的元素value */
    static boolean containsAny(Collection<String> collection, String... array)
    {
        if (StringCheckSupport.isEmpty(collection) || StringCheckSupport.isEmpty(array))
        {
            return false;
        }
        else
        {
            for (String str : array)
            {
                if (collection.contains(str))
                {
                    return true;
                }
            }
            return false;
        }
    }

    /** 判断是否包含给定数组中的任意一个。 */
    static boolean containsAny(final CharSequence cs, final CharSequence... searchCharSequences)
    {
        return Strings.CS.containsAny(cs, searchCharSequences);
    }

    /** 查找指定字符串是否包含指定字符串列表中的任意一个字符串同时串忽略大小写 */
    static boolean containsAnyIgnoreCase(CharSequence cs, CharSequence... searchCharSequences)
    {
        if (org.apache.commons.lang3.StringUtils.isEmpty(cs) || StringCheckSupport.isEmpty(searchCharSequences))
        {
            return false;
        }
        for (CharSequence testStr : searchCharSequences)
        {
            if (containsIgnoreCase(cs, testStr))
            {
                return true;
            }
        }
        return false;
    }

    /** 检查是否包含要搜索的字符串，忽略大小写 */
    static boolean containsIgnoreCase(final CharSequence str, final CharSequence searchStr)
    {
        return Strings.CI.contains(str, searchStr);
    }

    /** 检查字符串是否以任意前缀开始 */
    static boolean startsWithAny(final CharSequence sequence, final CharSequence... searchStrings)
    {
        return Strings.CS.startsWithAny(sequence, searchStrings);
    }

    /** 不区分大小写地检查一个字符串是否以指定前缀开头。 */
    static boolean startsWithIgnoreCase(final CharSequence str, final CharSequence prefix)
    {
        return Strings.CI.startsWith(str, prefix);
    }

    /** 比较两个字符串是否相同 */
    static boolean equals(final CharSequence cs1, final CharSequence cs2)
    {
        return Strings.CS.equals(cs1, cs2);
    }

    /** 替换字符串中所有匹配的字符 */
    static String replace(final String text, final String searchString, final String replacement)
    {
        return Strings.CS.replace(text, searchString, replacement);
    }

    /** 仅当子字符串位于源字符串末尾时才将其移除，否则返回源字符串。 */
    static String removeEnd(final String str, final String remove)
    {
        return Strings.CS.removeEnd(str, remove);
    }

    /** 查找字符串首次出现位置的索引 */
    static int indexOf(final CharSequence seq, final CharSequence searchSeq)
    {
        return Strings.CS.indexOf(seq, searchSeq);
    }

    /** 检查字符串是否以指定的后缀结尾 */
    static boolean endsWith(final CharSequence str, final CharSequence suffix)
    {
        return Strings.CS.endsWith(str, suffix);
    }

    /** 将给定的字符串与数组进行比较 */
    static boolean equalsAny(final CharSequence string, final CharSequence... searchStrings)
    {
        return Strings.CS.equalsAny(string, searchStrings);
    }

    /** 不区分大小写地检查字符序列是否以指定的后缀结尾 */
    static boolean endsWithIgnoreCase(final CharSequence str, final CharSequence suffix)
    {
        return Strings.CI.endsWith(str, suffix);
    }

    /** 指定范围内查找字符串,忽略大小写 */
    static int indexOfIgnoreCase(final CharSequence str, final CharSequence searchStr)
    {
        return Strings.CI.indexOf(str, searchStr);
    }

    /** 比较并忽略大小写判断是否等于数组中的任意一个 */
    static boolean equalsAnyIgnoreCase(final CharSequence string, final CharSequence... searchStrings)
    {
        return Strings.CI.equalsAny(string, searchStrings);
    }
}
