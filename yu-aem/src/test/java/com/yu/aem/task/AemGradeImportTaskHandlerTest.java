package com.yu.aem.task;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.yu.aem.domain.AemGradeImportResult;
import com.yu.aem.domain.AemGradeRecord;
import com.yu.aem.service.impl.AemGradeRecordServiceImpl;
import com.yu.common.exception.ServiceException;
import com.yu.common.office.OfficeTaskContext;
import com.yu.common.office.OfficeTaskResult;
import com.yu.common.utils.security.SecurityUtils;

/**
 * 成绩异步导入处理器测试：复用 Excel 解析和同步 importGrade 事务口径。
 */
@ExtendWith(MockitoExtension.class)
class AemGradeImportTaskHandlerTest
{
    @Mock
    private AemGradeRecordServiceImpl aemGradeRecordService;

    @InjectMocks
    private AemGradeImportTaskHandler handler;

    @Test
    @DisplayName("解析 Excel 后透传 operator 与算法编码，并返回可轮询结果")
    void execute_importsParsedRowsAndReturnsSummary() throws Exception
    {
        AemGradeImportTaskHandler.Request request = new AemGradeImportTaskHandler.Request();
        request.setAlgorithmCode("GPA4");
        FakeContext context = new FakeContext(workbook(false), "grades.xlsx", JSON.toJSONString(request));
        AemGradeImportResult result = new AemGradeImportResult();
        result.setProcessed(1);
        result.setAffectedRows(1);
        when(aemGradeRecordService.importGrade(anyList(), eq("tester"), eq("GPA4"))).thenReturn(result);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            OfficeTaskResult taskResult = handler.execute(context);
            JSONObject payload = JSON.parseObject(taskResult.getResultJson());
            assertEquals(1, payload.getIntValue("processed"));
            assertEquals(1, payload.getIntValue("affectedRows"));
            assertEquals("导入成功，共处理 1 条成绩", payload.getString("message"));
            assertEquals(1, taskResult.getTotalCount());
            assertEquals(1, taskResult.getProcessedCount());
        }

        ArgumentCaptor<List<AemGradeRecord>> records = ArgumentCaptor.forClass(List.class);
        verify(aemGradeRecordService).importGrade(records.capture(), eq("tester"), eq("GPA4"));
        assertEquals(1, records.getValue().size());
        assertEquals(101L, records.getValue().get(0).getStudentId());
        assertEquals(201L, records.getValue().get(0).getCourseId());
        assertArrayEquals(new String[] {"0/1", "1/1"}, context.progress.toArray(new String[0]));
    }

    @Test
    @DisplayName("存在跳过行时终态仍保持已处理总数，不回退进度")
    void execute_keepsProcessedCountWhenRowsAreSkipped() throws Exception
    {
        FakeContext context = new FakeContext(workbook(false), "grades.xlsx", null);
        AemGradeImportResult result = new AemGradeImportResult();
        result.setProcessed(0);
        result.addSkippedRow(2);
        when(aemGradeRecordService.importGrade(anyList(), eq("tester"), eq((String) null))).thenReturn(result);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            OfficeTaskResult taskResult = handler.execute(context);
            JSONObject payload = JSON.parseObject(taskResult.getResultJson());
            assertEquals(0, payload.getIntValue("processed"));
            assertEquals(1, payload.getIntValue("skipped"));
            assertEquals(1, taskResult.getTotalCount());
            assertEquals(1, taskResult.getProcessedCount());
        }

        assertEquals(List.of("0/1", "1/1"), context.progress);
    }

    @Test
    @DisplayName("空文件与不支持扩展名在业务执行前拒绝")
    void execute_rejectsInvalidInput()
    {
        ServiceException empty = assertThrows(ServiceException.class,
                () -> handler.execute(new FakeContext(null, "grades.xlsx", null)));
        assertEquals("导入文件内容为空", empty.getMessage());

        ServiceException extension = assertThrows(ServiceException.class,
                () -> handler.execute(new FakeContext(new byte[] {1}, "grades.csv", null)));
        assertEquals("仅支持 xls/xlsx 格式的成绩导入文件", extension.getMessage());
    }

    @Test
    @DisplayName("只有表头的 Excel 不提交空批次")
    void execute_rejectsWorkbookWithoutRows() throws Exception
    {
        FakeContext context = new FakeContext(workbook(true), "grades.xlsx", null);
        ServiceException error = assertThrows(ServiceException.class, () -> handler.execute(context));
        assertEquals("Excel 中没有可导入的成绩数据", error.getMessage());
    }

    private byte[] workbook(boolean headerOnly) throws Exception
    {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
                ByteArrayOutputStream out = new ByteArrayOutputStream())
        {
            Sheet sheet = workbook.createSheet("成绩数据");
            Row header = sheet.createRow(0);
            String[] names = {"学生ID", "课程ID", "学期ID", "考试类型", "平时成绩", "考试成绩", "总成绩"};
            for (int i = 0; i < names.length; i++)
            {
                header.createCell(i).setCellValue(names[i]);
            }
            if (!headerOnly)
            {
                Row row = sheet.createRow(1);
                Object[] values = {101L, 201L, 1L, "0", 80.0, 90.0, 87.0};
                for (int i = 0; i < values.length; i++)
                {
                    if (values[i] instanceof Number number)
                    {
                        row.createCell(i).setCellValue(number.doubleValue());
                    }
                    else
                    {
                        row.createCell(i).setCellValue(values[i].toString());
                    }
                }
            }
            workbook.write(out);
            return out.toByteArray();
        }
    }

    private static class FakeContext implements OfficeTaskContext
    {
        private final byte[] data;

        private final String fileName;

        private final String requestJson;

        private final List<String> progress = new ArrayList<>();

        private FakeContext(byte[] data, String fileName, String requestJson)
        {
            this.data = data;
            this.fileName = fileName;
            this.requestJson = requestJson;
        }

        @Override
        public Long getTaskId()
        {
            return 1L;
        }

        @Override
        public String getBizKey()
        {
            return AemGradeImportTaskHandler.BIZ_KEY;
        }

        @Override
        public String getInputFileName()
        {
            return fileName;
        }

        @Override
        public byte[] getInputData()
        {
            return data;
        }

        @Override
        public String requestJson()
        {
            return requestJson;
        }

        @Override
        public void updateProgress(int processed, int total)
        {
            progress.add(processed + "/" + total);
        }
    }
}
