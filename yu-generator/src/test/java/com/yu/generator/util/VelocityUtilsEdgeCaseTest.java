package com.yu.generator.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.apache.velocity.VelocityContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.yu.common.constant.GenConstants;
import com.yu.generator.domain.GenTable;
import com.yu.generator.domain.GenTableColumn;

/**
 * 模板上下文与文件名边界测试（G5 覆盖率爬坡 · V6.43 · yu-generator）。
 *
 * <p>补 {@link VelocityUtils} 三处「配置不全」的分支：</p>
 * <p>① 树表 options 只配了 treeCode、没配 parentCode/treeName 时，上下文不得出现空键值对；
 * ② tplCategory 缺失（老数据/手工导入）时按单表渲染，且前端模板回落 js 目录；
 * ③ 出现子表 domain 模板但当前不是主子表时，文件名必须仍按主表类名生成，
 * 不能因为模板名里带 sub 就把子表类名写进主表文件路径。</p>
 *
 * @author G5
 */
class VelocityUtilsEdgeCaseTest
{
    @Test
    @DisplayName("setTreeVelocityContext：缺 parentCode/treeName 时不写入对应键")
    void treeContextWithoutOptionalKeys()
    {
        GenTable table = table();
        table.setTplCategory(GenConstants.TPL_TREE);
        table.setOptions("{\"treeCode\":\"dept_id\"}");

        VelocityContext context = new VelocityContext();
        VelocityUtils.setTreeVelocityContext(context, table);

        assertEquals("deptId", context.get("treeCode"));
        assertFalse(context.containsKey("tree_parent_code"));
        assertFalse(context.containsKey("tree_name"));
        assertTrue(context.containsKey("expandColumn"));
    }

    @Test
    @DisplayName("getTemplateList：tplCategory 与前端类型都为 null 时按 js 单表模板")
    void templateListWithoutCategory()
    {
        GenTable table = table();
        table.setTplCategory(null);
        table.setTplWebType(null);

        List<String> templates = VelocityUtils.getTemplateList(table);

        assertTrue(templates.contains("vm/js/api.js.vm"));
        assertFalse(templates.contains("vm/vue/index.vue.vm"));
        assertFalse(templates.contains("vm/vue/index-tree.vue.vm"));
    }

    @Test
    @DisplayName("getFileName：非主子表时子表 domain 模板仍按主表类名落路径")
    void subDomainTemplateWithCrudCategory()
    {
        GenTable table = table();
        table.setTplCategory(GenConstants.TPL_CRUD);

        String fileName = VelocityUtils.getFileName("vm/java/sub-domain.java.vm", table);

        assertEquals("main/java/com/yu/system/domain/Student.java", fileName);
    }

    private static GenTable table()
    {
        GenTable table = new GenTable();
        table.setTableId(1L);
        table.setTableName("sys_student");
        table.setPackageName("com.yu.system");
        table.setModuleName("system");
        table.setClassName("Student");
        table.setBusinessName("student");
        table.setFunctionName("学生信息");
        table.setColumns(new ArrayList<>(List.of(column("dept_id"), column("dept_name"))));
        return table;
    }

    private static GenTableColumn column(String columnName)
    {
        GenTableColumn column = new GenTableColumn();
        column.setColumnName(columnName);
        column.setJavaField(com.yu.common.utils.text.StringUtils.toCamelCase(columnName));
        column.setJavaType(GenConstants.TYPE_STRING);
        column.setIsList(GenConstants.REQUIRE);
        return column;
    }
}
