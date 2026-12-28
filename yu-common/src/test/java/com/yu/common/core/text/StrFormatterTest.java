package com.yu.common.core.text;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 字符串占位符格式化测试：正常替换、剩余片段、无占位符、转义与空入参。
 */
class StrFormatterTest
{
    @Test
    @DisplayName("空模板或无参数时原样返回")
    void emptyPatternOrArgs()
    {
        assertEquals(null, StrFormatter.format(null, "a"));
        assertEquals("", StrFormatter.format("", "a"));
        assertEquals("only", StrFormatter.format("only"));
        assertEquals("only", StrFormatter.format("only", (Object[]) null));
        assertEquals("only", StrFormatter.format("only", new Object[0]));
    }

    @Test
    @DisplayName("按顺序替换 {}，参数不足时保留剩余占位符，参数多余时追加剩余模板")
    void replacesPlaceholdersInOrder()
    {
        assertEquals("this is a for b", StrFormatter.format("this is {} for {}", "a", "b"));
        assertEquals("hello", StrFormatter.format("hello"));
        assertEquals("a and {} left", StrFormatter.format("{} and {} left", "a"));
        assertEquals("x-y-z", StrFormatter.format("x-{}-{}", "y", "z"));
        assertEquals("trailing-a", StrFormatter.format("trailing-{}", "a"));
        assertEquals("a tail", StrFormatter.format("{} tail", "a", "b"));
    }

    @Test
    @DisplayName("单反斜杠转义占位符，消费一个参数继续匹配后续占位符")
    void escapedPlaceholder()
    {
        assertEquals("this is {} for a", StrFormatter.format("this is \\{} for {}", "a", "b"));
        assertEquals("no-argx", StrFormatter.format("no-{}x", "arg"));
    }

    @Test
    @DisplayName("双反斜杠保留一个反斜杠并正常替换占位符")
    void doubleBackslashEscapesBackslashOnly()
    {
        assertEquals("this is \\a for b", StrFormatter.format("this is \\\\{} for {}", "a", "b"));
    }

    @Test
    @DisplayName("无占位符但带参数时，首轮即返回原模板")
    void noPlaceholderWithArgsReturnsPattern()
    {
        assertEquals("plain text", StrFormatter.format("plain text", "unused", "args"));
    }
}
