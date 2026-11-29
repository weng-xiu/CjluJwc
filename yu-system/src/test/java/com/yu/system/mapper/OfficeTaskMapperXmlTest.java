package com.yu.system.mapper;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.yu.common.office.OfficeTask;
import com.yu.common.office.OfficeTaskResult;

/**
 * 异步任务 Mapper 结构测试：状态机谓词、元数据列与生成列不可写。
 */
class OfficeTaskMapperXmlTest
{
    private static final String NS = "com.yu.system.mapper.OfficeTaskMapper.";

    private static Configuration configuration;

    @BeforeAll
    static void parseMapperXml() throws Exception
    {
        configuration = new Configuration();
        String resource = "mapper/system/OfficeTaskMapper.xml";
        try (InputStream in = Resources.getResourceAsStream(resource))
        {
            new XMLMapperBuilder(in, configuration, resource, configuration.getSqlFragments()).parse();
        }
    }

    @Test
    @DisplayName("插入语句不写 active_key 生成列")
    void insert_doesNotWriteGeneratedActiveKey()
    {
        String sql = normalize(sqlOf("insert", new OfficeTask()));
        assertTrue(sql.contains("insert into sys_office_task"), sql);
        assertFalse(sql.contains("active_key"), sql);
    }

    @Test
    @DisplayName("状态抢占与进度更新都带旧状态谓词")
    void stateTransitions_requireExpectedPreviousStatus()
    {
        Map<String, Object> running = params("taskId", 1L, "startTime", new Date());
        Map<String, Object> progress = params("taskId", 1L, "processed", 1, "total", 2);
        Map<String, Object> complete = params("taskId", 1L, "endTime", new Date(),
                "result", OfficeTaskResult.message("{}", 2, 2));
        Map<String, Object> fail = params("taskId", 1L, "errorMsg", "failed", "endTime", new Date());

        assertTrue(normalize(sqlOf("markRunning", running)).contains("where task_id = ? and task_status = '0'"));
        assertTrue(normalize(sqlOf("updateProgress", progress)).contains("where task_id = ? and task_status = '1'"));
        assertTrue(normalize(sqlOf("complete", complete)).contains("where task_id = ? and task_status = '1'"));
        assertTrue(normalize(sqlOf("fail", fail)).contains("task_status in ('0','1')"));
    }

    @Test
    @DisplayName("元数据轮询查询不读取身份快照、输入文件和结果字节")
    void findMetaById_selectsOnlySafeColumns()
    {
        String sql = normalize(sqlOf("findMetaById", params("taskId", 1L)));
        assertTrue(sql.contains("t.result_json"), sql);
        assertFalse(sql.contains("principal_json"), sql);
        assertFalse(sql.contains("request_json"), sql);
        assertFalse(sql.contains("input_data"), sql);
        assertFalse(sql.contains("result_data"), sql);
    }

    @Test
    @DisplayName("清理只删除已终态且过期任务，并保留批次 limit")
    void deleteExpired_onlyTerminalAndBatched()
    {
        String sql = normalize(sqlOf("deleteExpired", params("expireBefore", new Date(), "limit", 200)));
        assertTrue(sql.contains("task_status in ('2','3')"), sql);
        assertTrue(sql.contains("expire_time < ?"), sql);
        assertTrue(sql.contains("limit ?"), sql);
    }

    private String sqlOf(String statementId, Object parameter)
    {
        MappedStatement statement = configuration.getMappedStatement(NS + statementId);
        return statement.getBoundSql(parameter).getSql();
    }

    private Map<String, Object> params(Object... entries)
    {
        Map<String, Object> map = new HashMap<>();
        for (int i = 0; i < entries.length; i += 2)
        {
            map.put((String) entries[i], entries[i + 1]);
        }
        return map;
    }

    private String normalize(String sql)
    {
        return sql.replaceAll("\\s+", " ").trim().toLowerCase();
    }
}
