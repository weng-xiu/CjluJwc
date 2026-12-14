package com.yu.sam.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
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
import com.yu.common.exception.ServiceException;
import com.yu.common.office.OfficeTaskContext;
import com.yu.common.office.OfficeTaskResult;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.sam.domain.SamStudent;
import com.yu.sam.domain.SamStudentImportResult;
import com.yu.sam.service.impl.SamStudentServiceImpl;
import com.yu.sam.service.SamStudentImportProgressListener;

/**
 * 学籍异步导入处理器测试：复用 Excel 解析和同步 importStudent 事务口径。
 */
@ExtendWith(MockitoExtension.class)
class SamStudentImportTaskHandlerTest
{
    @Mock
    private SamStudentServiceImpl samStudentService;

    @InjectMocks
    private SamStudentImportTaskHandler handler;

    @Test
    @DisplayName("解析 Excel 后透传 operator 与更新开关，并返回结构化统计")
    void execute_importsParsedRowsAndReturnsSummary() throws Exception
    {
        SamStudentImportTaskHandler.Request request = new SamStudentImportTaskHandler.Request();
        request.setUpdateSupport(true);
        FakeContext context = new FakeContext(workbook(false), "students.xlsx", JSON.toJSONString(request));
        SamStudentImportResult result = new SamStudentImportResult();
        result.setTotal(1);
        result.setInserted(1);
        when(samStudentService.importStudent(anyList(), eq("tester"), eq(true),
                any(SamStudentImportProgressListener.class))).thenReturn(result);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            OfficeTaskResult taskResult = handler.execute(context);
            JSONObject payload = JSON.parseObject(taskResult.getResultJson());
            assertEquals(1, payload.getIntValue("total"));
            assertEquals(1, payload.getIntValue("inserted"));
            assertEquals(0, payload.getIntValue("updated"));
            assertEquals(0, payload.getIntValue("failed"));
            assertEquals("导入完成：新增 1 条，更新 0 条，失败 0 条。", payload.getString("message"));
            assertEquals(1, taskResult.getTotalCount());
            assertEquals(1, taskResult.getProcessedCount());
        }

        ArgumentCaptor<List<SamStudent>> students = ArgumentCaptor.forClass(List.class);
        verify(samStudentService).importStudent(students.capture(), eq("tester"), eq(true),
                any(SamStudentImportProgressListener.class));
        assertEquals(1, students.getValue().size());
        assertEquals("20210001", students.getValue().get(0).getStudentNo());
        assertEquals(List.of("0/1", "1/1"), context.progress);
    }

    @Test
    @DisplayName("存在失败行时终态仍保持已处理总数，不回退进度")
    void execute_keepsProcessedCountWhenRowsFail() throws Exception
    {
        FakeContext context = new FakeContext(workbook(false), "students.xlsx", null);
        SamStudentImportResult result = new SamStudentImportResult();
        result.setTotal(1);
        result.addFailure("第 1 行：学号已存在");
        when(samStudentService.importStudent(anyList(), eq("tester"), eq(false),
                any(SamStudentImportProgressListener.class))).thenAnswer(invocation ->
                {
                    SamStudentImportProgressListener listener = invocation.getArgument(3);
                    listener.onProgress(1, 1);
                    return result;
                });

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            OfficeTaskResult taskResult = handler.execute(context);
            JSONObject payload = JSON.parseObject(taskResult.getResultJson());
            assertEquals(0, payload.getIntValue("inserted"));
            assertEquals(0, payload.getIntValue("updated"));
            assertEquals(1, payload.getIntValue("failed"));
            assertEquals("导入完成：新增 0 条，更新 0 条，失败 1 条。第 1 行：学号已存在",
                    payload.getString("message"));
            assertEquals(1, taskResult.getTotalCount());
            assertEquals(1, taskResult.getProcessedCount());
        }

        assertEquals(List.of("0/1", "1/1", "1/1"), context.progress);
    }

    @Test
    @DisplayName("空文件与不支持扩展名在业务执行前拒绝")
    void execute_rejectsInvalidInput()
    {
        ServiceException empty = assertThrows(ServiceException.class,
                () -> handler.execute(new FakeContext(null, "students.xlsx", null)));
        assertEquals("导入文件内容为空", empty.getMessage());

        ServiceException extension = assertThrows(ServiceException.class,
                () -> handler.execute(new FakeContext(new byte[] {1}, "students.csv", null)));
        assertEquals("仅支持 xls/xlsx 格式的学籍导入文件", extension.getMessage());
    }

    @Test
    @DisplayName("只有表头的 Excel 不提交空批次")
    void execute_rejectsWorkbookWithoutRows() throws Exception
    {
        FakeContext context = new FakeContext(workbook(true), "students.xlsx", null);
        ServiceException error = assertThrows(ServiceException.class, () -> handler.execute(context));
        assertEquals("Excel 中没有可导入的学籍数据", error.getMessage());
    }

    private byte[] workbook(boolean headerOnly) throws Exception
    {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
                ByteArrayOutputStream out = new ByteArrayOutputStream())
        {
            Sheet sheet = workbook.createSheet("学籍数据");
            Row header = sheet.createRow(0);
            String[] names = {"学号", "姓名", "专业ID", "院系ID", "班级ID"};
            for (int i = 0; i < names.length; i++)
            {
                header.createCell(i).setCellValue(names[i]);
            }
            if (!headerOnly)
            {
                Row row = sheet.createRow(1);
                Object[] values = {"20210001", "赵六", 11L, 12L, 13L};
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
            return SamStudentImportTaskHandler.BIZ_KEY;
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
