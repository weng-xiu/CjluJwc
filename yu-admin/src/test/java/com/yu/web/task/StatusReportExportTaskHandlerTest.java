package com.yu.web.task;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import com.alibaba.fastjson2.JSON;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.exception.ServiceException;
import com.yu.common.office.OfficeTaskContext;
import com.yu.common.office.OfficeTaskResult;
import com.yu.web.domain.StatusReportExportResult;
import com.yu.web.service.impl.StatusReportServiceImpl;

/** 报盘异步导出处理器契约测试。 */
@ExtendWith(MockitoExtension.class)
class StatusReportExportTaskHandlerTest
{
    @Mock
    private StatusReportServiceImpl statusReportService;

    @Mock
    private OfficeTaskContext context;

    @InjectMocks
    private StatusReportExportTaskHandler handler;

    @BeforeEach
    void setUp()
    {
        SysUser user = new SysUser();
        user.setUserName("tester");
        LoginUser loginUser = new LoginUser(1L, 2L, user, Collections.emptySet());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(loginUser, null));
    }

    @AfterEach
    void tearDown()
    {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("执行导出并返回可持久化的文件结果与行数摘要")
    void executeReturnsFileResult() throws Exception
    {
        StatusReportExportTaskHandler.Request request = request("01", "2026", 10L, null);
        when(context.request(StatusReportExportTaskHandler.Request.class)).thenReturn(request);
        when(statusReportService.exportExcelBytes("01", "2026", 10L, null, "tester"))
                .thenReturn(new StatusReportExportResult(new byte[] { 1, 2 }, "学生基本信息报盘-2026.xlsx",
                        3, "01", "2026", null));

        OfficeTaskResult result = handler.execute(context);

        assertArrayEquals(new byte[] { 1, 2 }, result.getResultData());
        assertEquals("学生基本信息报盘-2026.xlsx", result.getResultFileName());
        assertEquals(3, result.getTotalCount());
        assertEquals(3, result.getProcessedCount());
        assertEquals("报盘导出完成，共 3 行", JSON.parseObject(result.getResultJson()).getString("message"));
        verify(statusReportService).exportExcelBytes("01", "2026", 10L, null, "tester");
    }

    @Test
    @DisplayName("请求缺失时明确失败，不生成空文件伪装成功")
    void executeRejectsMissingRequest()
    {
        when(context.request(StatusReportExportTaskHandler.Request.class)).thenReturn(null);

        ServiceException ex = assertThrows(ServiceException.class, () -> handler.execute(context));
        assertEquals("报盘导出参数缺失", ex.getMessage());
    }

    @Test
    @DisplayName("业务键按批次或直接导出范围隔离，并限制数据库字段长度")
    void bizKeyScopesAndTruncates()
    {
        assertEquals("batch:7", StatusReportExportTaskHandler.bizKey(request(null, null, null, 7L)));
        assertEquals("direct:01:2026:10", StatusReportExportTaskHandler.bizKey(request("01", "2026", 10L, null)));
        String longYear = "2".repeat(200);
        String key = StatusReportExportTaskHandler.bizKey(request("01", longYear, 10L, null));
        assertTrue(key.length() <= 100);
    }

    private StatusReportExportTaskHandler.Request request(String type, String year, Long deptId, Long batchId)
    {
        StatusReportExportTaskHandler.Request request = new StatusReportExportTaskHandler.Request();
        request.setReportType(type);
        request.setReportYear(year);
        request.setDeptId(deptId);
        request.setBatchId(batchId);
        return request;
    }
}
