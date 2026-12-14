package com.yu.sam.task;

import java.io.ByteArrayInputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSON;
import com.yu.common.exception.ServiceException;
import com.yu.common.office.OfficeTaskContext;
import com.yu.common.office.OfficeTaskHandler;
import com.yu.common.office.OfficeTaskResult;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.common.utils.poi.ExcelUtil;
import com.yu.sam.domain.SamStudent;
import com.yu.sam.domain.SamStudentImportResult;
import com.yu.sam.service.impl.SamStudentServiceImpl;

/**
 * 学籍异步导入处理器，复用同步导入的 Excel 解析、逐行校验与事务实现。
 */
@Component
public class SamStudentImportTaskHandler implements OfficeTaskHandler
{
    public static final String TYPE = "sam-student-import";

    public static final String BIZ_KEY = "student-import";

    @Autowired
    private SamStudentServiceImpl samStudentService;

    @Override
    public String type()
    {
        return TYPE;
    }

    @Override
    public OfficeTaskResult execute(OfficeTaskContext context) throws Exception
    {
        byte[] data = context.getInputData();
        if (data == null || data.length == 0)
        {
            throw new ServiceException("导入文件内容为空");
        }
        String fileName = context.getInputFileName();
        if (fileName != null)
        {
            String normalized = fileName.toLowerCase(Locale.ROOT);
            if (!normalized.endsWith(".xls") && !normalized.endsWith(".xlsx"))
            {
                throw new ServiceException("仅支持 xls/xlsx 格式的学籍导入文件");
            }
        }

        ExcelUtil<SamStudent> util = new ExcelUtil<>(SamStudent.class);
        List<SamStudent> students;
        try (ByteArrayInputStream input = new ByteArrayInputStream(data))
        {
            students = util.importExcel(input);
        }
        if (students == null || students.isEmpty())
        {
            throw new ServiceException("Excel 中没有可导入的学籍数据");
        }

        int total = students.size();
        context.updateProgress(0, total);
        Request request = context.request(Request.class);
        SamStudentImportResult result = samStudentService.importStudent(
                students, SecurityUtils.getUsername(), request != null && request.isUpdateSupport(),
                context::updateProgress);
        context.updateProgress(total, total);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("total", total);
        payload.put("inserted", result.getInserted());
        payload.put("updated", result.getUpdated());
        payload.put("failed", result.getFailed());
        payload.put("failureMessages", result.getFailureMessages());
        payload.put("message", result.summaryMessage());
        return OfficeTaskResult.message(JSON.toJSONString(payload), total, total);
    }

    /** 提交时固化的异步请求参数。 */
    public static class Request
    {
        private boolean updateSupport;

        public boolean isUpdateSupport()
        {
            return updateSupport;
        }

        public void setUpdateSupport(boolean updateSupport)
        {
            this.updateSupport = updateSupport;
        }
    }
}
