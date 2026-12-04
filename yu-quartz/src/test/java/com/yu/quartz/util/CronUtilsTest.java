package com.yu.quartz.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Date;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * cron 表达式工具类测试（G5 覆盖率爬坡 · V6.27 · yu-quartz）。
 *
 * <p>纯静态工具、无任何容器依赖，直接基于 Quartz {@link org.quartz.CronExpression}
 * 的真实解析行为断言：合法/非法表达式判定、错误消息契约（合法返回 null、非法返回消息不抛出）、
 * 下次执行时间计算（非法表达式转抛 IllegalArgumentException）。</p>
 *
 * @author G5
 */
class CronUtilsTest
{
    /** 每 5 秒触发一次的合法 Quartz cron（6 段：秒 分 时 日 月 周）。 */
    private static final String VALID_CRON = "0/5 * * * * ?";

    @Test
    @DisplayName("构造器：静态工具类可实例化（覆盖隐式无参构造）")
    void constructor_isAccessible()
    {
        assertNotNull(new CronUtils());
    }

    @Test
    @DisplayName("isValid：合法表达式返回 true")
    void isValid_validExpression_returnsTrue()
    {
        assertTrue(CronUtils.isValid(VALID_CRON));
    }

    @Test
    @DisplayName("isValid：非法表达式返回 false 而非抛异常")
    void isValid_invalidExpression_returnsFalse()
    {
        assertFalse(CronUtils.isValid("not-a-cron"));
    }

    @Test
    @DisplayName("getInvalidMessage：合法表达式返回 null")
    void getInvalidMessage_valid_returnsNull()
    {
        assertNull(CronUtils.getInvalidMessage(VALID_CRON));
    }

    @Test
    @DisplayName("getInvalidMessage：非法表达式返回解析错误消息且不抛异常（公开契约）")
    void getInvalidMessage_invalid_returnsMessage()
    {
        String message = CronUtils.getInvalidMessage("99 99 99 99 99 99");
        assertNotNull(message);
        assertFalse(message.isEmpty());
    }

    @Test
    @DisplayName("getNextExecution：合法表达式返回晚于当前时刻的下次执行时间")
    void getNextExecution_valid_returnsFutureDate()
    {
        long before = System.currentTimeMillis();
        Date next = CronUtils.getNextExecution(VALID_CRON);
        assertNotNull(next);
        assertTrue(next.getTime() >= before, "下次执行时间不应早于调用时刻");
    }

    @Test
    @DisplayName("getNextExecution：非法表达式把 ParseException 转抛为 IllegalArgumentException")
    void getNextExecution_invalid_throwsIllegalArgument()
    {
        assertThrows(IllegalArgumentException.class,
                () -> CronUtils.getNextExecution("broken-cron"));
    }
}
