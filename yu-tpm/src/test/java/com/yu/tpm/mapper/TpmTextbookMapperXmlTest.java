package com.yu.tpm.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.yu.tpm.domain.TpmTextbook;
import com.yu.tpm.domain.TpmTextbookOrder;
import com.yu.tpm.domain.TpmTextbookReceive;
import com.yu.tpm.domain.TpmTextbookSelection;

/**
 * F9 教材管理 Mapper XML 结构测试（不连数据库）：解析五份 XML 并锁定过滤条件与字段映射。
 */
class TpmTextbookMapperXmlTest {

    private static Configuration configuration;

    @BeforeAll
    static void parse() throws Exception {
        configuration = new Configuration();
        configuration.getTypeAliasRegistry().registerAlias("TpmTextbook", TpmTextbook.class);
        configuration.getTypeAliasRegistry().registerAlias("TpmTextbookSelection", TpmTextbookSelection.class);
        configuration.getTypeAliasRegistry().registerAlias("TpmTextbookOrder", TpmTextbookOrder.class);
        configuration.getTypeAliasRegistry().registerAlias("TpmTextbookReceive", TpmTextbookReceive.class);
        String[] resources = {
            "mapper/tpm/TpmTextbookMapper.xml",
            "mapper/tpm/TpmTextbookSelectionMapper.xml",
            "mapper/tpm/TpmTextbookOrderMapper.xml",
            "mapper/tpm/TpmTextbookReceiveMapper.xml",
            "mapper/tpm/TpmTextbookStatMapper.xml"
        };
        for (String resource : resources) {
            try (InputStream in = Resources.getResourceAsStream(resource)) {
                new XMLMapperBuilder(in, configuration, resource, configuration.getSqlFragments()).parse();
            }
        }
    }

    private String sqlOf(String namespace, String statement, Object param) {
        BoundSql bs = configuration.getMappedStatement(namespace + "." + statement).getBoundSql(param);
        String sql = bs.getSql().replaceAll("\\s+", " ").trim().toLowerCase();
        assertFalse(sql.contains("${"), "禁止使用字符串拼接参数：" + sql);
        return sql;
    }

    @Test
    @DisplayName("教材目录：列表只查未删除且关键字/类别/状态条件可拼接")
    void textbookList() {
        TpmTextbook q = new TpmTextbook();
        q.setTextbookCode("TB");
        q.setTitle("数学");
        q.setCategory("规划教材");
        q.setStatus("0");
        String sql = sqlOf("com.yu.tpm.mapper.TpmTextbookMapper", "selectTpmTextbookList", q);
        assertTrue(sql.contains("del_flag = '0'"));
        assertTrue(sql.contains("textbook_code like concat('%', ?, '%')"));
        assertTrue(sql.contains("title like concat('%', ?, '%')"));
        assertTrue(sql.contains("category = ?"));
        assertTrue(sql.contains("status = ?"));

        String all = sqlOf("com.yu.tpm.mapper.TpmTextbookMapper", "selectTpmTextbookList", new TpmTextbook());
        assertFalse(all.contains("like concat"));
    }

    @Test
    @DisplayName("教材选用：列表联表展示且支持学期/课程/教材/类型/状态与名称模糊过滤")
    void selectionList() {
        TpmTextbookSelection q = new TpmTextbookSelection();
        q.setSemesterId(10L);
        q.setCourseId(20L);
        q.setTextbookId(30L);
        q.setSelectType("1");
        q.setStatus("2");
        q.setCourseName("数学");
        q.setTextbookTitle("高等");
        String sql = sqlOf("com.yu.tpm.mapper.TpmTextbookSelectionMapper", "selectTpmTextbookSelectionList", q);
        assertTrue(sql.contains("from tpm_textbook_selection s"));
        assertTrue(sql.contains("left join tpm_textbook tb"));
        assertTrue(sql.contains("left join tpm_course_library c"));
        assertTrue(sql.contains("s.semester_id = ?"));
        assertTrue(sql.contains("s.status = ?"));
        assertTrue(sql.contains("c.course_name like concat('%', ?, '%')"));
        assertTrue(sql.contains("tb.title like concat('%', ?, '%')"));

        String empty = sqlOf("com.yu.tpm.mapper.TpmTextbookSelectionMapper", "selectTpmTextbookSelectionList", new TpmTextbookSelection());
        assertTrue(empty.contains("s.del_flag = '0'"));
        assertFalse(empty.contains("s.semester_id = ?"));
    }

    @Test
    @DisplayName("征订与领用：联表查询带学期/班级/教材过滤，领用支持领用人/类型/状态过滤")
    void orderAndReceiveList() {
        TpmTextbookOrder oq = new TpmTextbookOrder();
        oq.setSemesterId(10L);
        oq.setClassId(20L);
        oq.setTextbookId(30L);
        oq.setStatus("0");
        String osql = sqlOf("com.yu.tpm.mapper.TpmTextbookOrderMapper", "selectTpmTextbookOrderList", oq);
        assertTrue(osql.contains("left join brm_class cl"));
        assertTrue(osql.contains("o.class_id = ?"));
        assertTrue(osql.contains("o.status = ?"));

        TpmTextbookReceive rq = new TpmTextbookReceive();
        rq.setSemesterId(10L);
        rq.setClassId(20L);
        rq.setTextbookId(30L);
        rq.setReceiverId(40L);
        rq.setReceiverName("张");
        rq.setReceiverType("1");
        rq.setStatus("0");
        String rsql = sqlOf("com.yu.tpm.mapper.TpmTextbookReceiveMapper", "selectTpmTextbookReceiveList", rq);
        assertTrue(rsql.contains("r.receiver_name like concat('%', ?, '%')"));
        assertTrue(rsql.contains("r.receiver_type = ?"));
        assertTrue(rsql.contains("r.status = ?"));
    }

    @Test
    @DisplayName("看板：统计条件与未选用课程排除已生效选用")
    void statQueries() {
        Map<String, Object> params = new HashMap<>();
        params.put("semesterId", 10L);
        params.put("status", "3");
        String countSql = sqlOf("com.yu.tpm.mapper.TpmTextbookStatMapper", "countSelections", params);
        assertTrue(countSql.contains("semester_id = ?"));
        assertTrue(countSql.contains("status = ?"));

        String unused = sqlOf("com.yu.tpm.mapper.TpmTextbookStatMapper", "selectUnusedCourses", params);
        assertTrue(unused.contains("not exists"));
        assertTrue(unused.contains("s.status = '3'"));
        assertTrue(unused.contains("s.semester_id = ?"));
        assertEquals(1, configuration.getMappedStatement("com.yu.tpm.mapper.TpmTextbookStatMapper.sumOrderCount")
                .getBoundSql(params).getParameterMappings().size());
    }
}
