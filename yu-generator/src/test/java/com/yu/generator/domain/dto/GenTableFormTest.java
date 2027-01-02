package com.yu.generator.domain.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.yu.generator.domain.GenTable;
import com.yu.generator.domain.GenTableColumn;

/**
 * 代码生成修改表单的字段承载测试（V8.45）。
 *
 * <p>{@link GenTableForm} 是 {@code GenTable} 实体的入参替身：字段名必须与前端 editTable.vue 提交的
 * payload 逐个对齐，否则控制器到实体的搬运会静默丢字段。这里逐字段回读一遍，既锁住命名，
 * 也保证「只声明客户端可写字段」的取值链路被单测覆盖（yu-generator 覆盖率棘轮 0.97）。</p>
 *
 * @author V8.45
 */
class GenTableFormTest
{
    @Test
    @DisplayName("字段承载：全部可写字段可写入并原值回读")
    void fields_roundTrip()
    {
        GenTableForm form = new GenTableForm();
        GenTableColumn pkColumn = new GenTableColumn();
        pkColumn.setColumnName("id");
        GenTable subTable = new GenTable();
        subTable.setTableName("sub_demo");
        List<GenTableColumn> columns = List.of(pkColumn);
        Map<String, Object> params = Map.of("treeCode", "dept_id");

        form.setTableId(1L);
        form.setTableName("demo");
        form.setTableComment("测试表");
        form.setSubTableName("sub_demo");
        form.setSubTableFkName("demo_id");
        form.setClassName("Demo");
        form.setTplCategory("crud");
        form.setTplWebType("element-plus");
        form.setPackageName("com.yu.demo");
        form.setModuleName("demo");
        form.setBusinessName("demo");
        form.setFunctionName("演示");
        form.setFunctionAuthor("tester");
        form.setFormColNum(2);
        form.setGenType("0");
        form.setGenPath("/demo");
        form.setPkColumn(pkColumn);
        form.setSubTable(subTable);
        form.setColumns(columns);
        form.setOptions("{\"treeCode\":\"dept_id\"}");
        form.setTreeCode("dept_id");
        form.setTreeParentCode("parent_id");
        form.setTreeName("dept_name");
        form.setParentMenuId(2000L);
        form.setParentMenuName("系统管理");
        form.setView(true);
        form.setRemark("备注");
        form.setParams(params);

        assertEquals(1L, form.getTableId());
        assertEquals("demo", form.getTableName());
        assertEquals("测试表", form.getTableComment());
        assertEquals("sub_demo", form.getSubTableName());
        assertEquals("demo_id", form.getSubTableFkName());
        assertEquals("Demo", form.getClassName());
        assertEquals("crud", form.getTplCategory());
        assertEquals("element-plus", form.getTplWebType());
        assertEquals("com.yu.demo", form.getPackageName());
        assertEquals("demo", form.getModuleName());
        assertEquals("demo", form.getBusinessName());
        assertEquals("演示", form.getFunctionName());
        assertEquals("tester", form.getFunctionAuthor());
        assertEquals(2, form.getFormColNum());
        assertEquals("0", form.getGenType());
        assertEquals("/demo", form.getGenPath());
        assertSame(pkColumn, form.getPkColumn());
        assertSame(subTable, form.getSubTable());
        assertSame(columns, form.getColumns());
        assertEquals("{\"treeCode\":\"dept_id\"}", form.getOptions());
        assertEquals("dept_id", form.getTreeCode());
        assertEquals("parent_id", form.getTreeParentCode());
        assertEquals("dept_name", form.getTreeName());
        assertEquals(2000L, form.getParentMenuId());
        assertEquals("系统管理", form.getParentMenuName());
        assertTrue(form.isView());
        assertEquals("备注", form.getRemark());
        assertSame(params, form.getParams());
    }

    @Test
    @DisplayName("默认值：新建表单不带任何实体审计字段与只读派生字段")
    void defaults_areEmpty()
    {
        GenTableForm form = new GenTableForm();
        assertFalse(form.isView());
        assertEquals(null, form.getTableId());
        assertEquals(null, form.getTableName());
        assertEquals(null, form.getParams());
    }
}
