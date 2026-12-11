package com.yu.generator.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.yu.common.constant.GenConstants;

/**
 * 代码生成表模型单元测试（G5 覆盖率爬坡 · V6.43 · yu-generator）。
 *
 * <p>补的是 {@link GenTable} 的两处空档：生成类型字段的存取，以及
 * {@code isSub} 在 tplCategory 为 null 时的判定——模板里
 * {@code #if($table.isSub())} 直接使用该口径，null 必须安全地判为 false，
 * 否则单表预览会掉进主子表模板分支。</p>
 *
 * @author G5
 */
class GenTableTest
{
    @Test
    @DisplayName("生成类型存取：setGenType / getGenType 原样往返")
    void genTypeRoundTrip()
    {
        GenTable table = new GenTable();
        table.setGenType("zip");
        assertEquals("zip", table.getGenType());
    }

    @Test
    @DisplayName("isSub：只有 tplCategory 等于 sub 才为真，null 与 crud 均为假")
    void isSubBranches()
    {
        GenTable table = new GenTable();
        assertFalse(table.isSub(), "tplCategory 为 null 时不得判为主子表");

        table.setTplCategory(GenConstants.TPL_SUB);
        assertTrue(table.isSub());

        table.setTplCategory(GenConstants.TPL_CRUD);
        assertFalse(table.isSub());

        assertFalse(GenTable.isSub(null));
        assertTrue(GenTable.isSub(GenConstants.TPL_SUB));
    }
}
