package com.yu.framework.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 验证码文本生成器测试（G5 覆盖率爬坡 · V6.34 · yu-framework）。
 *
 * <p>算式由 Random 生成，无法注入种子，故用「判定式校验」而非固定期望值：
 * 每次输出必须严格符合 {@code a op b=?@result} 形态，且 result 必须等于按输入算子重算的结果；
 * 乘法/加法/减法/除法四条分支各跑多轮，除法分支额外要求整除。循环 300 次覆盖三类算子与除法回退加法的分支。</p>
 *
 * @author G5
 */
class KaptchaTextCreatorTest
{
    /** 输出形态：操作数 算子 操作数 =?@ 结果 */
    private static final Pattern EXPRESSION = Pattern.compile("^(\\d+)([*/+\\-])(\\d+)=\\?@(-?\\d+)$");

    @Test
    @DisplayName("生成的算式形态合法且结果与算子一致")
    void generatesValidArithmeticExpression()
    {
        KaptchaTextCreator creator = new KaptchaTextCreator();
        for (int i = 0; i < 300; i++)
        {
            String text = creator.getText();
            assertNotNull(text);
            Matcher matcher = EXPRESSION.matcher(text);
            assertTrue(matcher.matches(), "算式形态不合法: " + text);

            int left = Integer.parseInt(matcher.group(1));
            String operator = matcher.group(2);
            int right = Integer.parseInt(matcher.group(3));
            int result = Integer.parseInt(matcher.group(4));

            switch (operator)
            {
                case "*":
                    assertEquals(left * right, result, "乘法结果不符: " + text);
                    break;
                case "+":
                    assertEquals(left + right, result, "加法结果不符: " + text);
                    break;
                case "-":
                    assertTrue(left >= right, "减法必须大数在前: " + text);
                    assertEquals(left - right, result, "减法结果不符: " + text);
                    break;
                case "/":
                    assertTrue(right != 0, "除数不能为 0: " + text);
                    assertEquals(0, left % right, "除法必须整除: " + text);
                    assertEquals(left / right, result, "除法结果不符: " + text);
                    break;
                default:
                    throw new AssertionError("未知算子: " + text);
            }
        }
    }

    @Test
    @DisplayName("连续两次生成不强制相同（随机源未退化为常量）")
    void producesVaryingExpressions()
    {
        KaptchaTextCreator creator = new KaptchaTextCreator();
        boolean varied = false;
        String previous = creator.getText();
        for (int i = 0; i < 50; i++)
        {
            String current = creator.getText();
            if (!current.equals(previous))
            {
                varied = true;
                break;
            }
            previous = current;
        }
        assertTrue(varied);
        assertNotEquals("", creator.getText());
    }
}
