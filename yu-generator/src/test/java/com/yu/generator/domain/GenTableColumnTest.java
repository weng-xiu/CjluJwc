package com.yu.generator.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.yu.common.constant.GenConstants;

/**
 * 代码生成字段模型单元测试（G5 覆盖率爬坡 · V6.43 · yu-generator）。
 *
 * <p>{@link GenTableColumn} 是模板里被读得最多的一类：22 个 .vm 都通过
 * {@code column.isPk() / isList() / isQuery() / readConverterExp()} 这类方法取布尔与字典文案。
 * 这些方法全部是「'1' 才算真」的字符串口径，一旦把 null 或 "0" 判成真，
 * 生成的 Domain / 列表 / 查询条件就会整片错位，因此逐个取值口径钉住。</p>
 *
 * @author G5
 */
class GenTableColumnTest
{
    @Test
    @DisplayName("字段读写：属性存取与首字母大写的 Java 字段名")
    void accessorsRoundTrip()
    {
        GenTableColumn column = new GenTableColumn();
        column.setColumnId(1L);
        column.setTableId(2L);
        column.setColumnName("student_name");
        column.setColumnComment("学生姓名");
        column.setColumnType("varchar(64)");
        column.setJavaType(GenConstants.TYPE_STRING);
        column.setJavaField("studentName");
        column.setQueryType(GenConstants.QUERY_LIKE);
        column.setHtmlType(GenConstants.HTML_INPUT);
        column.setDictType("sys_user_sex");
        column.setSort(3);

        assertEquals(1L, column.getColumnId());
        assertEquals(2L, column.getTableId());
        assertEquals("student_name", column.getColumnName());
        assertEquals("学生姓名", column.getColumnComment());
        assertEquals("varchar(64)", column.getColumnType());
        assertEquals(GenConstants.TYPE_STRING, column.getJavaType());
        assertEquals("studentName", column.getJavaField());
        assertEquals("StudentName", column.getCapJavaField());
        assertEquals(GenConstants.QUERY_LIKE, column.getQueryType());
        assertEquals(GenConstants.HTML_INPUT, column.getHtmlType());
        assertEquals("sys_user_sex", column.getDictType());
        assertEquals(3, column.getSort());
    }

    @Test
    @DisplayName("布尔口径：只有 \"1\" 为真，null 与 \"0\" 均为假（实例与静态重载同口径）")
    void booleanFlagsOnlyAcceptOne()
    {
        GenTableColumn column = new GenTableColumn();

        column.setIsPk("1");
        assertTrue(column.isPk());
        column.setIsPk("0");
        assertFalse(column.isPk());
        assertTrue(column.isPk("1"));
        assertFalse(column.isPk("0"));
        assertFalse(column.isPk(null));

        column.setIsIncrement("1");
        assertTrue(column.isIncrement());
        column.setIsIncrement("0");
        assertFalse(column.isIncrement());
        assertTrue(column.isIncrement("1"));
        assertFalse(column.isIncrement(null));

        column.setIsRequired("1");
        assertTrue(column.isRequired());
        column.setIsRequired("0");
        assertFalse(column.isRequired());
        assertTrue(column.isRequired("1"));
        assertFalse(column.isRequired(null));

        column.setIsInsert("1");
        assertTrue(column.isInsert());
        column.setIsInsert("0");
        assertFalse(column.isInsert());
        assertTrue(column.isInsert("1"));
        assertFalse(column.isInsert(null));

        column.setIsEdit("1");
        assertTrue(column.isEdit());
        column.setIsEdit("0");
        assertFalse(column.isEdit());
        assertTrue(column.isEdit("1"));
        assertFalse(column.isEdit(null));

        column.setIsList("1");
        assertTrue(column.isList());
        column.setIsList("0");
        assertFalse(column.isList());
        assertTrue(column.isList("1"));
        assertFalse(column.isList(null));

        column.setIsQuery("1");
        assertTrue(column.isQuery());
        column.setIsQuery("0");
        assertFalse(column.isQuery());
        assertTrue(column.isQuery("1"));
        assertFalse(column.isQuery(null));
    }

    @Test
    @DisplayName("超类字段与可用字段：审计/树字段默认忽略，白名单字段单独放行")
    void superAndUsableColumnRecognition()
    {
        GenTableColumn column = new GenTableColumn();

        column.setJavaField("createBy");
        assertTrue(column.isSuperColumn());
        assertFalse(column.isUsableColumn());
        assertTrue(GenTableColumn.isSuperColumn("orderNum"));
        assertFalse(GenTableColumn.isSuperColumn("studentName"));
        assertTrue(GenTableColumn.isUsableColumn("parentId"));
        assertTrue(GenTableColumn.isUsableColumn("remark"));
        assertFalse(GenTableColumn.isUsableColumn("createBy"));
    }

    @Test
    @DisplayName("readConverterExp：注释括号内的枚举拆成 0=正常,1=停用；无括号时原样返回")
    void readConverterExpBothBranches()
    {
        GenTableColumn column = new GenTableColumn();

        column.setColumnComment("状态（0正常 1停用）");
        assertEquals("0=正常,1=停用", column.readConverterExp());

        // 多个空格产生的空片段必须跳过，不能生成 "=,,"
        column.setColumnComment("性别（0男  1女）");
        assertEquals("0=男,1=女", column.readConverterExp());

        column.setColumnComment("学生姓名");
        assertEquals("学生姓名", column.readConverterExp());

        column.setColumnComment(null);
        assertNull(column.readConverterExp());
    }
}
