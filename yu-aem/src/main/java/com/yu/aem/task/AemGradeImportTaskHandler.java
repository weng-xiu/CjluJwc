package com.yu.aem.task;

import java.io.ByteArrayInputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSON;
import com.yu.aem.domain.AemGradeImportResult;
import com.yu.aem.domain.AemGradeRecord;
import com.yu.aem.service.impl.AemGradeRecordServiceImpl;
import com.yu.common.exception.ServiceException;
import com.yu.common.office.OfficeTaskContext;
import com.yu.common.office.OfficeTaskHandler;
import com.yu.common.office.OfficeTaskResult;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.common.utils.poi.ExcelUtil;

/**
 * 成绩 Excel 异步导入处理器（E3 首个垂直切片）。
 *
 * <p>复用同步导入的 Excel 解析与 importGrade 事务实现，不另建一套算分/定稿行规则。
 * 身份由 OfficeTaskRunner 从提交快照恢复，operator 仍取当前登录用户名。</p>
 */
@Component
public class AemGradeImportTaskHandler implements OfficeTaskHandler
{
    public static final String TYPE = "aem-grade-import";

    public static final String BIZ_KEY = "grade-record-import";

    @Autowired
    private AemGradeRecordServiceImpl aemGradeRecordService;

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
                throw new ServiceException("仅支持 xls/xlsx 格式的成绩导入文件");
            }
        }

        ExcelUtil<AemGradeRecord> util = new ExcelUtil<>(AemGradeRecord.class);
        List<AemGradeRecord> records;
        try (ByteArrayInputStream input = new ByteArrayInputStream(data))
        {
            records = util.importExcel(input);
        }
        if (records == null || records.isEmpty())
        {
            throw new ServiceException("Excel 中没有可导入的成绩数据");
        }

        int total = records.size();
        context.updateProgress(0, total);
        Request request = context.request(Request.class);
        AemGradeImportResult result = aemGradeRecordService.importGrade(
                records, SecurityUtils.getUsername(), request == null ? null : request.getAlgorithmCode());
        context.updateProgress(total, total);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("processed", result.getProcessed());
        payload.put("skipped", result.getSkipped());
        payload.put("affectedRows", result.getAffectedRows());
        payload.put("skippedRows", result.getSkippedRows().stream().limit(10).toList());
        payload.put("message", result.summaryMessage());
        return OfficeTaskResult.message(JSON.toJSONString(payload), total, total);
    }

    /** 提交时固化的异步请求参数，不接收客户端任意任务类型。 */
    public static class Request
    {
        private String algorithmCode;

        public String getAlgorithmCode()
        {
            return algorithmCode;
        }

        public void setAlgorithmCode(String algorithmCode)
        {
            this.algorithmCode = algorithmCode;
        }
    }
}
