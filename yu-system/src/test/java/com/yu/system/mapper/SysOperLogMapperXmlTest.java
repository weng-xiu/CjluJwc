package com.yu.system.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.yu.common.core.domain.entity.SysOperLog;

/** 操作日志保留清理 SQL 契约：时间谓词、批量上限与参数绑定。 */
class SysOperLogMapperXmlTest
{
    private static final String NS = "com.yu.system.mapper.SysOperLogMapper.";
    private static Configuration configuration;

    @BeforeAll
    static void parseMapperXml() throws Exception
    {
        configuration = new Configuration();
        configuration.getTypeAliasRegistry().registerAlias("SysOperLog", SysOperLog.class);
        String resource = "mapper/system/SysOperLogMapper.xml";
        try (InputStream in = Resources.getResourceAsStream(resource))
        {
            new XMLMapperBuilder(in, configuration, resource, configuration.getSqlFragments()).parse();
        }
    }

    @Test
    @DisplayName("deleteExpired：只按 oper_time 删除过期日志并限制单批数量")
    void deleteExpired_hasRetentionPredicateAndLimit()
    {
        Map<String, Object> params = new HashMap<>();
        params.put("operBefore", new Date());
        params.put("limit", 500);
        MappedStatement statement = configuration.getMappedStatement(NS + "deleteExpired");
        BoundSql boundSql = statement.getBoundSql(params);
        String sql = boundSql.getSql().replaceAll("\\s+", " ").trim();

        assertTrue(sql.contains("delete from sys_oper_log"), sql);
        assertTrue(sql.contains("where oper_time < ?"), sql);
        assertTrue(sql.contains("limit ?"), sql);
        assertFalse(sql.contains("${"), "保留清理不得使用字符串拼接：" + sql);
        assertEquals(2, boundSql.getParameterMappings().size());
        assertEquals("operBefore", boundSql.getParameterMappings().get(0).getProperty());
        assertEquals("limit", boundSql.getParameterMappings().get(1).getProperty());
    }
}
