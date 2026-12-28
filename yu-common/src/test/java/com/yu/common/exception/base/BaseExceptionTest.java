package com.yu.common.exception.base;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;

import java.util.Arrays;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import com.yu.common.utils.i18n.MessageUtils;

/**
 * 基础异常测试：构造器字段透传与 getMessage 的国际化/默认消息回退口径。
 */
class BaseExceptionTest
{
    @Test
    @DisplayName("四参构造与各 getter 正确保存模块、错误码、参数、默认消息")
    void gettersAndFullConstructor()
    {
        Object[] args = new Object[] { "a" };
        BaseException e = new BaseException("mod", "code", args, "default");

        assertEquals("mod", e.getModule());
        assertEquals("code", e.getCode());
        assertEquals(args, e.getArgs());
        assertEquals("default", e.getDefaultMessage());
    }

    @Test
    @DisplayName("三参/双参/单参构造器按既定位置填充字段")
    void otherConstructors()
    {
        BaseException noDefault = new BaseException("mod", "code", new Object[0]);
        assertEquals("mod", noDefault.getModule());
        assertEquals("code", noDefault.getCode());
        assertNull(noDefault.getDefaultMessage());

        BaseException moduleDefault = new BaseException("mod", "仅默认消息");
        assertEquals("mod", moduleDefault.getModule());
        assertNull(moduleDefault.getCode());
        assertEquals("仅默认消息", moduleDefault.getDefaultMessage());

        BaseException codeArgs = new BaseException("code", new Object[] { 1 });
        assertNull(codeArgs.getModule());
        assertEquals("code", codeArgs.getCode());
        assertEquals(1, codeArgs.getArgs().length);

        BaseException onlyDefault = new BaseException("默认消息");
        assertNull(onlyDefault.getModule());
        assertNull(onlyDefault.getCode());
        assertEquals("默认消息", onlyDefault.getDefaultMessage());
    }

    @Test
    @DisplayName("getMessage：有错误码时优先国际化文案，取不到则回退默认消息")
    void getMessagePrefersI18nThenDefault()
    {
        try (MockedStatic<MessageUtils> msg = mockStatic(MessageUtils.class))
        {
            msg.when(() -> MessageUtils.message(eq("E01"), any())).thenReturn("国际化文案");
            BaseException e = new BaseException(null, "E01", new Object[] { "x" }, "默认");
            assertEquals("国际化文案", e.getMessage());
        }

        try (MockedStatic<MessageUtils> msg = mockStatic(MessageUtils.class))
        {
            msg.when(() -> MessageUtils.message(eq("E02"), any())).thenReturn(null);
            BaseException e = new BaseException(null, "E02", null, "默认兜底");
            assertEquals("默认兜底", e.getMessage());
        }

        assertNull(new BaseException("mod", null, Arrays.asList("x").toArray(), null).getMessage());
        assertEquals("无错误码", new BaseException("mod", "无错误码").getMessage());
    }
}
