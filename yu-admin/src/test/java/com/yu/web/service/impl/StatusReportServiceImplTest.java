package com.yu.web.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.util.List;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletResponse;
import com.yu.common.exception.ServiceException;
import com.yu.web.domain.StatusReportBatch;
import com.yu.web.domain.StatusReportExportResult;
import com.yu.web.domain.StatusStudentVo;
import com.yu.web.mapper.StatusReportMapper;

/** 报盘同步/异步共用导出逻辑测试。 */
@ExtendWith(MockitoExtension.class)
class StatusReportServiceImplTest
{
    @Mock
    private StatusReportMapper statusReportMapper;

    @InjectMocks
    private StatusReportServiceImpl service;

    @Test
    @DisplayName("直接导出生成了可回读的 xlsx，并保留类型、年度与行数")
    void exportExcelBytesGeneratesWorkbook() throws Exception
    {
        when(statusReportMapper.selectStudentReport("2026", 0L)).thenReturn(List.of(student()));

        StatusReportExportResult result = service.exportExcelBytes("01", "2026", null, null, "tester");

        assertEquals("学生基本信息报盘-2026.xlsx", result.getFileName());
        assertEquals("01", result.getReportType());
        assertEquals("2026", result.getReportYear());
        assertEquals(1, result.getRowCount());
        assertTrue(result.getData().length > 0);
        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(result.getData())))
        {
            Sheet sheet = workbook.getSheetAt(0);
            assertEquals("学生基本信息报盘-2026", sheet.getSheetName());
            assertEquals("张三", sheet.getRow(1).getCell(1).getStringCellValue());
        }
        verify(statusReportMapper, never()).updateBatch(any());
    }

    @Test
    @DisplayName("同步下载复用同一字节生成逻辑并写出响应")
    void exportExcelWritesSharedBytes()
    {
        when(statusReportMapper.selectStudentReport("2026", 0L)).thenReturn(List.of(student()));
        MockHttpServletResponse response = new MockHttpServletResponse();

        service.exportExcel(response, "01", "2026", null, null, "tester");

        assertEquals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet;charset=utf-8",
                response.getContentType());
        assertEquals("utf-8", response.getCharacterEncoding());
        assertTrue(response.getContentAsByteArray().length > 0);
    }

    @Test
    @DisplayName("批次导出使用批次快照口径，成功后回填导出状态")
    void exportExcelBytesUsesBatchSnapshotAndMarksExported()
    {
        StatusReportBatch batch = batch(7L, "0");
        when(statusReportMapper.selectBatchById(7L)).thenReturn(batch);
        when(statusReportMapper.selectStudentReport("2025", 10L)).thenReturn(List.of(student()));

        StatusReportExportResult result = service.exportExcelBytes(null, null, null, 7L, "tester");

        assertEquals(7L, result.getBatchId());
        assertEquals("2025", result.getReportYear());
        ArgumentCaptor<StatusReportBatch> captor = ArgumentCaptor.forClass(StatusReportBatch.class);
        verify(statusReportMapper).updateBatch(captor.capture());
        assertEquals("1", captor.getValue().getBatchStatus());
        assertEquals("tester", captor.getValue().getUpdateBy());
        assertNotNull(captor.getValue().getExportTime());
    }

    @Test
    @DisplayName("已上报批次再次导出不降级批次状态")
    void exportExcelBytesDoesNotDowngradeSubmittedBatch()
    {
        StatusReportBatch batch = batch(8L, "2");
        when(statusReportMapper.selectBatchById(8L)).thenReturn(batch);
        when(statusReportMapper.selectStudentReport("2025", 10L)).thenReturn(List.of(student()));

        service.exportExcelBytes(null, null, null, 8L, "tester");

        verify(statusReportMapper, never()).updateBatch(any());
    }

    @Test
    @DisplayName("缺少上报类型时立即失败，不查询数据")
    void exportExcelBytesRejectsMissingType()
    {
        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.exportExcelBytes(null, "2026", null, null, "tester"));
        assertEquals("请选择上报类型", ex.getMessage());
        verify(statusReportMapper, never()).selectStudentReport(any(), any());
    }

    private StatusStudentVo student()
    {
        StatusStudentVo student = new StatusStudentVo();
        student.setXm("张三");
        return student;
    }

    private StatusReportBatch batch(Long id, String status)
    {
        StatusReportBatch batch = new StatusReportBatch();
        batch.setBatchId(id);
        batch.setReportType("01");
        batch.setReportYear("2025");
        batch.setScopeDeptId(10L);
        batch.setBatchStatus(status);
        return batch;
    }
}
