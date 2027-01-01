package com.yu.common.utils.poi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.lang.reflect.Field;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.yu.common.annotation.Excel;

/**
 * Excel 导出取值工具测试：单级/多级 targetAttr 与空中间对象的边界行为。
 */
class ExcelValueUtilsTest
{
    public static class Deep
    {
        private String value = "深层值";
    }

    public static class Inner
    {
        private Deep deep = new Deep();

        private String name = "单级值";
    }

    public static class Holder
    {
        @Excel(name = "多级", targetAttr = "deep.value")
        private Inner multi = new Inner();

        @Excel(name = "单级", targetAttr = "name")
        private Inner single = new Inner();

        @Excel(name = "空中间", targetAttr = "deep.value")
        private Inner missing = null;

        @Excel(name = "普通")
        private String plain = "普通值";
    }

    private static Object valueOf(Holder holder, String fieldName) throws Exception
    {
        Field field = Holder.class.getDeclaredField(fieldName);
        return ExcelValueUtils.getTargetValue(holder, field, field.getAnnotation(Excel.class));
    }

    @Test
    @DisplayName("targetAttr 含点时按点分段逐级取嵌套属性")
    void readsMultiLevelTargetAttr() throws Exception
    {
        assertEquals("深层值", valueOf(new Holder(), "multi"));
    }

    @Test
    @DisplayName("targetAttr 无点时取直接子属性；未声明时取字段自身值")
    void readsSingleLevelAndPlainValue() throws Exception
    {
        assertEquals("单级值", valueOf(new Holder(), "single"));
        assertEquals("普通值", valueOf(new Holder(), "plain"));
    }

    @Test
    @DisplayName("中间对象为 null 时不抛空指针，直接返回 null")
    void returnsNullWhenIntermediateIsNull() throws Exception
    {
        assertNull(valueOf(new Holder(), "missing"));
    }
}
