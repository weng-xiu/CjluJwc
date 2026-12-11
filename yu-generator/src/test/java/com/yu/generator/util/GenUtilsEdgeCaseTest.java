package com.yu.generator.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.yu.common.constant.GenConstants;
import com.yu.generator.config.GenConfig;
import com.yu.generator.domain.GenTable;
import com.yu.generator.domain.GenTableColumn;

/**
 * 代码生成工具类边界测试（G5 覆盖率爬坡 · V6.43 · yu-generator）。
 *
 * <p>补 {@link GenUtils} 里几条「真实库里会遇到、但常规用例不会走到」的分支：</p>
 * <p>① 列类型既不是字符串/文本、也不是时间/数字（如 {@code json}）时只落默认类型，不猜控件；
 * ② 数字类型带括号但小数位为 0（{@code decimal(10,0)}）与不带括号（{@code int}）的归类；
 * ③ 前缀去重开关打开但前缀名单为空时不得动表名；
 * ④ 长度解析的两种兜底：括号内为空、以及超长数字串（避免 Integer 溢出）。</p>
 *
 * @author G5
 */
class GenUtilsEdgeCaseTest
{
    @BeforeEach
    void setUpGenConfig()
    {
        GenConfig.author = "yu";
        GenConfig.packageName = "com.yu.system";
        GenConfig.autoRemovePre = true;
        GenConfig.tablePrefix = "sys_";
    }

    @AfterEach
    void resetGenConfig()
    {
        GenConfig.author = null;
        GenConfig.packageName = null;
        GenConfig.autoRemovePre = false;
        GenConfig.tablePrefix = null;
    }

    @Test
    @DisplayName("initColumnField：非字符串/时间/数字类型（json）只落默认 String，不猜控件")
    void initColumnField_unclassifiedType()
    {
        GenTableColumn column = column("ext_json", "json");

        GenUtils.initColumnField(column, table());

        assertEquals(GenConstants.TYPE_STRING, column.getJavaType());
        assertNull(column.getHtmlType());
        assertEquals(GenConstants.REQUIRE, column.getIsInsert());
    }

    @Test
    @DisplayName("initColumnField：数字类型的小数位为 0、或压根不带括号时回落长整型")
    void initColumnField_numberFallbacks()
    {
        GenTableColumn zeroScale = column("amount", "decimal(10,0)");
        GenUtils.initColumnField(zeroScale, table());
        assertEquals(GenConstants.TYPE_LONG, zeroScale.getJavaType());

        GenTableColumn noLength = column("sort_no", "int");
        GenUtils.initColumnField(noLength, table());
        assertEquals(GenConstants.TYPE_LONG, noLength.getJavaType());
    }

    @Test
    @DisplayName("convertClassName：去前缀开关打开但前缀名单为空时保留原表名")
    void convertClassName_emptyPrefix()
    {
        GenConfig.tablePrefix = "";

        assertEquals("SysStudent", GenUtils.convertClassName("sys_student"));

        GenConfig.autoRemovePre = false;
        GenConfig.tablePrefix = "sys_";
        assertEquals("SysStudent", GenUtils.convertClassName("sys_student"));
    }

    @Test
    @DisplayName("getColumnLength：括号内为空与超长数字串都回落 0")
    void getColumnLength_invalidInputs()
    {
        assertEquals(0, GenUtils.getColumnLength("varchar()"));
        assertEquals(0, GenUtils.getColumnLength("varchar(1234567890)"));
        assertEquals(64, GenUtils.getColumnLength(" varchar(64) "));
    }

    private static GenTable table()
    {
        GenTable table = new GenTable();
        table.setTableId(1L);
        table.setTableName("sys_student");
        table.setTableComment("学生信息表");
        table.setCreateBy("admin");
        table.setColumns(new ArrayList<>());
        return table;
    }

    private static GenTableColumn column(String columnName, String columnType)
    {
        GenTableColumn column = new GenTableColumn();
        column.setTableId(1L);
        column.setColumnName(columnName);
        column.setColumnType(columnType);
        return column;
    }
}
