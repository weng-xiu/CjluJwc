package com.yu.common.utils.html;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * HTML 字符转义与实体解码（A-9：从 {@link HTMLFilter} 拆出）。
 *
 * @author ruoyi
 */
final class HtmlEscapeSupport
{
    /** regex flag union representing /si modifiers in php **/
    private static final int REGEX_FLAGS_SI = Pattern.CASE_INSENSITIVE | Pattern.DOTALL;

    private static final Pattern P_ENTITY = Pattern.compile("&#(\\d+);?");
    private static final Pattern P_ENTITY_UNICODE = Pattern.compile("&#x([0-9a-f]+);?");
    private static final Pattern P_ENCODE = Pattern.compile("%([0-9a-f]{2});?");
    private static final Pattern P_VALID_ENTITIES = Pattern.compile("&([^&;]*)(?=(;|&|$))");
    private static final Pattern P_VALID_QUOTES = Pattern.compile("(>|^)([^<]+?)(<|$)", Pattern.DOTALL);
    private static final Pattern P_AMP = Pattern.compile("&");
    private static final Pattern P_QUOTE = Pattern.compile("\"");
    private static final Pattern P_LEFT_ARROW = Pattern.compile("<");
    private static final Pattern P_RIGHT_ARROW = Pattern.compile(">");

    private HtmlEscapeSupport()
    {
    }

    /** 十进制码位转单字符字符串 */
    static String chr(final int decimal)
    {
        return String.valueOf((char) decimal);
    }

    /** HTML 特殊字符转义（& " < >） */
    static String htmlSpecialChars(final String s)
    {
        String result = s;
        result = regexReplace(P_AMP, "&amp;", result);
        result = regexReplace(P_QUOTE, "&quot;", result);
        result = regexReplace(P_LEFT_ARROW, "&lt;", result);
        result = regexReplace(P_RIGHT_ARROW, "&gt;", result);
        return result;
    }

    /** 正则整体替换 */
    static String regexReplace(final Pattern regexPattern, final String replacement, final String s)
    {
        Matcher m = regexPattern.matcher(s);
        return m.replaceAll(replacement);
    }

    /** 判断字符串是否精确命中数组中的某一项（跳过 null 项） */
    static boolean inArray(final String s, final String[] array)
    {
        for (String item : array)
        {
            if (item != null && item.equals(s))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * 解码十进制/十六进制/百分号编码的实体，并校验实体白名单后按需转义引号。
     *
     * @param allowedEntities 允许的实体白名单
     * @param encodeQuotes    是否处理引号
     */
    static String decodeEntities(String s, final String[] allowedEntities, final boolean encodeQuotes)
    {
        StringBuffer buf = new StringBuffer();

        Matcher m = P_ENTITY.matcher(s);
        while (m.find())
        {
            final String match = m.group(1);
            final int decimal = Integer.decode(match).intValue();
            m.appendReplacement(buf, Matcher.quoteReplacement(chr(decimal)));
        }
        m.appendTail(buf);
        s = buf.toString();

        buf = new StringBuffer();
        m = P_ENTITY_UNICODE.matcher(s);
        while (m.find())
        {
            final String match = m.group(1);
            final int decimal = Integer.valueOf(match, 16).intValue();
            m.appendReplacement(buf, Matcher.quoteReplacement(chr(decimal)));
        }
        m.appendTail(buf);
        s = buf.toString();

        buf = new StringBuffer();
        m = P_ENCODE.matcher(s);
        while (m.find())
        {
            final String match = m.group(1);
            final int decimal = Integer.valueOf(match, 16).intValue();
            m.appendReplacement(buf, Matcher.quoteReplacement(chr(decimal)));
        }
        m.appendTail(buf);
        s = buf.toString();

        s = validateEntities(s, allowedEntities, encodeQuotes);
        return s;
    }

    private static String validateEntities(final String s, final String[] allowedEntities,
            final boolean encodeQuotes)
    {
        StringBuffer buf = new StringBuffer();

        // validate entities throughout the string
        Matcher m = P_VALID_ENTITIES.matcher(s);
        while (m.find())
        {
            final String one = m.group(1); // ([^&;]*)
            final String two = m.group(2); // (?=(;|&|$))
            m.appendReplacement(buf, Matcher.quoteReplacement(checkEntity(one, two, allowedEntities)));
        }
        m.appendTail(buf);

        return encodeQuotes(buf.toString(), encodeQuotes);
    }

    private static String encodeQuotes(final String s, final boolean encode)
    {
        if (encode)
        {
            StringBuffer buf = new StringBuffer();
            Matcher m = P_VALID_QUOTES.matcher(s);
            while (m.find())
            {
                final String one = m.group(1); // (>|^)
                final String two = m.group(2); // ([^<]+?)
                final String three = m.group(3); // (<|$)
                // 不替换双引号为&quot;，防止json格式无效 regexReplace(P_QUOTE, "&quot;", two)
                m.appendReplacement(buf, Matcher.quoteReplacement(one + two + three));
            }
            m.appendTail(buf);
            return buf.toString();
        }
        else
        {
            return s;
        }
    }

    private static String checkEntity(final String preamble, final String term, final String[] allowedEntities)
    {
        return ";".equals(term) && inArray(preamble, allowedEntities) ? '&' + preamble : "&amp;" + preamble;
    }
}
