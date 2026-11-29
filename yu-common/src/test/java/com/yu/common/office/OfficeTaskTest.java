package com.yu.common.office;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * 异步任务对外契约测试：进度、终态与敏感字段序列化边界。
 */
class OfficeTaskTest
{
    @Test
    @DisplayName("进度按总数计算，成功终态固定为 100%")
    void progressPercent_usesCountsAndSuccessTerminal()
    {
        OfficeTask task = new OfficeTask();
        task.setTaskStatus(OfficeTask.STATUS_RUNNING);
        task.setTotalCount(3);
        task.setProcessedCount(1);
        assertEquals(33, task.getProgressPercent());

        task.setProcessedCount(3);
        assertEquals(100, task.getProgressPercent());

        task.setTaskStatus(OfficeTask.STATUS_SUCCEEDED);
        task.setTotalCount(0);
        task.setProcessedCount(0);
        assertEquals(100, task.getProgressPercent());
    }

    @Test
    @DisplayName("待执行与执行中不是终态，成功和失败是终态")
    void terminal_onlySuccessAndFailure()
    {
        OfficeTask task = new OfficeTask();
        task.setTaskStatus(OfficeTask.STATUS_PENDING);
        assertFalse(task.isTerminal());
        task.setTaskStatus(OfficeTask.STATUS_RUNNING);
        assertFalse(task.isTerminal());
        task.setTaskStatus(OfficeTask.STATUS_SUCCEEDED);
        assertTrue(task.isTerminal());
        task.setTaskStatus(OfficeTask.STATUS_FAILED);
        assertTrue(task.isTerminal());
    }

    @Test
    @DisplayName("轮询响应不泄露身份快照、请求参数和文件字节")
    void jsonSerialization_ignoresInternalPayloads() throws Exception
    {
        OfficeTask task = new OfficeTask();
        task.setTaskId(1L);
        task.setPrincipalJson("{\"password\":\"secret\"}");
        task.setRequestJson("{\"token\":\"secret\"}");
        task.setInputFileName("grades.xlsx");
        task.setInputData(new byte[] {1, 2, 3});
        task.setResultData(new byte[] {4, 5, 6});
        task.setTaskStatus(OfficeTask.STATUS_RUNNING);

        String json = new ObjectMapper().writeValueAsString(task);
        assertTrue(json.contains("\"terminal\":false"));
        assertFalse(json.contains("principalJson"));
        assertFalse(json.contains("requestJson"));
        assertFalse(json.contains("inputFileName"));
        assertFalse(json.contains("inputData"));
        assertFalse(json.contains("resultData"));
    }

    @Test
    @DisplayName("消息结果与文件结果分别携带计数和下载元数据")
    void resultFactories_buildExpectedPayloads()
    {
        OfficeTaskResult message = OfficeTaskResult.message("{\"ok\":true}", 2, 3);
        assertEquals("{\"ok\":true}", message.getResultJson());
        assertEquals(2, message.getProcessedCount());
        assertEquals(3, message.getTotalCount());
        assertNull(message.getResultData());
        assertNull(message.getContentType());

        OfficeTaskResult file = OfficeTaskResult.file("summary", new byte[] {7, 8}, "result.xlsx", 5);
        assertArrayEquals(new byte[] {7, 8}, file.getResultData());
        assertEquals("result.xlsx", file.getResultFileName());
        assertEquals(OfficeTaskResult.EXCEL_CONTENT_TYPE, file.getContentType());
        assertEquals(5, file.getProcessedCount());
        assertEquals(5, file.getTotalCount());
    }
}
