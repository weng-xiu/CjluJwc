package com.yu.web.task;

import java.util.LinkedHashMap;
import java.util.Map;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.alibaba.fastjson2.JSON;
import com.yu.common.exception.ServiceException;
import com.yu.common.office.OfficeTaskContext;
import com.yu.common.office.OfficeTaskHandler;
import com.yu.common.office.OfficeTaskResult;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.common.utils.text.StringUtils;
import com.yu.web.domain.StatusReportExportResult;
import com.yu.web.service.impl.StatusReportServiceImpl;

/**
 * 报盘异步导出处理器，复用同步导出的数据查询、Excel 生成与批次留痕逻辑。
 */
@Component
public class StatusReportExportTaskHandler implements OfficeTaskHandler
{
    public static final String TYPE = "system-status-report-export";

    @Autowired
    private StatusReportServiceImpl statusReportService;

    @Override
    public String type()
    {
        return TYPE;
    }

    @Override
    public OfficeTaskResult execute(OfficeTaskContext context) throws Exception
    {
        Request request = context.request(Request.class);
        if (request == null)
        {
            throw new ServiceException("报盘导出参数缺失");
        }
        StatusReportExportResult file = statusReportService.exportExcelBytes(
                request.getReportType(), request.getReportYear(), request.getDeptId(),
                request.getBatchId(), SecurityUtils.getUsername());

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("batchId", file.getBatchId());
        payload.put("reportType", file.getReportType());
        payload.put("reportYear", file.getReportYear());
        payload.put("rowCount", file.getRowCount());
        payload.put("message", "报盘导出完成，共 " + file.getRowCount() + " 行");
        return OfficeTaskResult.file(JSON.toJSONString(payload), file.getData(),
                file.getFileName(), file.getRowCount());
    }

    /** 同一用户对同一导出范围只允许一个活动任务。 */
    public static String bizKey(Request request)
    {
        if (request == null)
        {
            return "direct:missing";
        }
        if (request.getBatchId() != null)
        {
            return "batch:" + request.getBatchId();
        }
        String key = "direct:" + StringUtils.defaultString(request.getReportType()) + ":"
                + StringUtils.trimToEmpty(request.getReportYear()) + ":"
                + (request.getDeptId() == null ? 0L : request.getDeptId());
        return StringUtils.abbreviate(key, 100);
    }

    /** 提交时固化的异步请求参数，不接收客户端任意任务类型。 */
    public static class Request
    {
        @Positive(message = "批次 ID 必须为正数")
        private Long batchId;

        @Size(max = 32, message = "上报类型长度不能超过 32")
        private String reportType;

        @Size(max = 32, message = "上报年度长度不能超过 32")
        private String reportYear;

        @PositiveOrZero(message = "院系 ID 不能为负数")
        private Long deptId;

        public Long getBatchId()
        {
            return batchId;
        }

        public void setBatchId(Long batchId)
        {
            this.batchId = batchId;
        }

        public String getReportType()
        {
            return reportType;
        }

        public void setReportType(String reportType)
        {
            this.reportType = reportType;
        }

        public String getReportYear()
        {
            return reportYear;
        }

        public void setReportYear(String reportYear)
        {
            this.reportYear = reportYear;
        }

        public Long getDeptId()
        {
            return deptId;
        }

        public void setDeptId(Long deptId)
        {
            this.deptId = deptId;
        }
    }
}
