package com.yu.common.utils.sql;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.yu.common.exception.UtilException;

/**
 * S-7：${} 动态片段的取值护栏。
 *
 * <p>MyBatis 的 ${} 是字面拼接，值只要是「一个名字」就安全，变成「一段 SQL」就危险。
 * 这组断言把边界钉在标识符上：反引号、点号、空格、分号、括号一律不接受——
 * 它们的唯一用途就是让一个名字逃逸成语句片段。</p>
 */
class SqlUtilIdentifierTest
{
    @Test
    @DisplayName("S-7：合法表名/列名原样放行")
    void acceptsPlainIdentifiers()
    {
        assertEquals("sys_user", SqlUtil.assertIdentifier("sys_user", "表名"));
        assertEquals("_tmp1", SqlUtil.assertIdentifier("_tmp1", "表名"));
        assertEquals("a", SqlUtil.assertIdentifier("a", "列名"));
    }

    @Test
    @DisplayName("S-7：空值放行（CARD 分支不用列名，由调用方决定是否必填）")
    void allowsEmpty()
    {
        assertNull(SqlUtil.assertIdentifier(null, "列名"));
        assertEquals("", SqlUtil.assertIdentifier("", "列名"));
    }

    @Test
    @DisplayName("S-7：语句片段一律拒绝")
    void rejectsSqlFragments()
    {
        List<String> payloads = Arrays.asList(
                "sys_user; drop table sys_user",
                "sys_user -- ",
                "`sys_user`",
                "sys_user.col",
                "sys user",
                "(select 1)",
                "sys_user)`",
                "1=1 or user_id");
        for (String payload : payloads)
        {
            UtilException ex = assertThrows(UtilException.class,
                    () -> SqlUtil.assertIdentifier(payload, "表名"), "必须拒绝：" + payload);
            assertEquals(true, ex.getMessage().contains("表名"), "报错要能定位到是哪类值：" + ex.getMessage());
        }
    }

    @Test
    @DisplayName("S-7：超长标识符拒绝（MySQL 上限 64，超长必是拼出来的）")
    void rejectsOverlong()
    {
        String longName = "a".repeat(65);
        assertThrows(UtilException.class, () -> SqlUtil.assertIdentifier(longName, "列名"));
        assertEquals("a".repeat(64), SqlUtil.assertIdentifier("a".repeat(64), "列名"));
    }

    @Test
    @DisplayName("S-7：批量校验遇到任一非法列名即抛")
    void rejectsAnyBadColumnInBatch()
    {
        SqlUtil.assertIdentifiers(Arrays.asList("student_id", "score"), "列名");
        assertThrows(UtilException.class,
                () -> SqlUtil.assertIdentifiers(Arrays.asList("student_id", "score) values (1) -- "), "列名"));
        SqlUtil.assertIdentifiers(null, "列名");
    }

    @Test
    @DisplayName("S-7 余面：白名单外的标识符一律拒绝（只保证是名字不够，还要是预期的名字）")
    void rejectsIdentifierOutsideWhitelist()
    {
        // 白名单内（大小写不敏感）
        assertEquals("tpm_course_offering",
                SqlUtil.assertIdentifierIn("tpm_course_offering", Arrays.asList("TPM_COURSE_OFFERING", "brm_teacher"), "同步目标表名"));
        assertEquals("brm_teacher",
                SqlUtil.assertIdentifierIn("brm_teacher", Arrays.asList("tpm_course_offering", "brm_teacher"), "同步目标表名"));

        // 格式合法但不在白名单 → 拒绝（这正是「配置写错就能写任意表」的入口）
        assertThrows(UtilException.class,
                () -> SqlUtil.assertIdentifierIn("sys_user", Arrays.asList("tpm_course_offering"), "同步目标表名"));

        // 非法格式仍然先被格式校验拦下
        assertThrows(UtilException.class,
                () -> SqlUtil.assertIdentifierIn("sys_user; drop table x", Arrays.asList("tpm_course_offering"), "同步目标表名"));

        // 无白名单（null/空集合）退化为纯格式校验，空值放行
        assertEquals("any_table", SqlUtil.assertIdentifierIn("any_table", null, "同步目标表名"));
        assertEquals("any_table", SqlUtil.assertIdentifierIn("any_table", Collections.emptyList(), "同步目标表名"));
        assertNull(SqlUtil.assertIdentifierIn(null, Arrays.asList("tpm_course_offering"), "同步目标表名"));
    }

    @Test
    @DisplayName("S-7：createTable 只接受 CREATE TABLE 开头")
    void createTablePrefixOnly()
    {
        SqlUtil.assertCreateTableStatement("CREATE TABLE `demo` (`id` int)");
        SqlUtil.assertCreateTableStatement("  create table demo (id int)");

        for (String bad : Arrays.asList("DROP TABLE demo", "select 1", "", "   ", null))
        {
            assertThrows(UtilException.class, () -> SqlUtil.assertCreateTableStatement(bad), "必须拒绝：" + bad);
        }
    }

    @Test
    @DisplayName("escapeOrderBySql：空值/合法排序串放行，非法字符与超长串拒绝")
    void escapeOrderBySqlGuards()
    {
        assertNull(SqlUtil.escapeOrderBySql(null));
        assertEquals("", SqlUtil.escapeOrderBySql(""));
        assertEquals("name asc, id desc", SqlUtil.escapeOrderBySql("name asc, id desc"));

        UtilException bad = assertThrows(UtilException.class,
                () -> SqlUtil.escapeOrderBySql("name; drop table sys_user"));
        assertEquals(true, bad.getMessage().contains("参数不符合规范"));

        UtilException tooLong = assertThrows(UtilException.class,
                () -> SqlUtil.escapeOrderBySql("a".repeat(501)));
        assertEquals(true, tooLong.getMessage().contains("超过最大限制"));
    }

    @Test
    @DisplayName("filterKeyword：空值放行，含敏感关键字（含空白拆分）拒绝")
    void filterKeywordGuards()
    {
        SqlUtil.filterKeyword(null);
        SqlUtil.filterKeyword("");
        SqlUtil.filterKeyword("normal_table_name");

        UtilException direct = assertThrows(UtilException.class,
                () -> SqlUtil.filterKeyword("1 and sleep(5)"));
        assertEquals(true, direct.getMessage().contains("敏感关键词"));

        UtilException splitBySpace = assertThrows(UtilException.class,
                () -> SqlUtil.filterKeyword("s l e e p ( 5 )"));
        assertEquals(true, splitBySpace.getMessage().contains("sleep"));

        UtilException userFunc = assertThrows(UtilException.class,
                () -> SqlUtil.filterKeyword("select user()"));
        assertEquals(true, userFunc.getMessage().contains("user()"));
    }

    @Test
    @DisplayName("白名单集合含 null 元素时跳过空项继续匹配")
    void whitelistSkipsNullCandidates()
    {
        assertEquals("brm_teacher",
                SqlUtil.assertIdentifierIn("brm_teacher", Arrays.asList(null, "brm_teacher"), "同步目标表名"));
        SqlUtil.assertIdentifiers(Collections.emptyList(), "列名");
    }
}
