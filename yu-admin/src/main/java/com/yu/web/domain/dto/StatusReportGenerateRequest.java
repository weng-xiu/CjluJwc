package com.yu.web.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 状态数据上报批次生成请求。
 *
 * <p>服务端只会读取上报类型、年度与统计范围院系，批次名称/行数/状态均由服务层生成，
 * 故请求体不暴露 {@code StatusReportBatch} 实体，避免客户端顺带写入审计字段与批次状态。</p>
 */
public class StatusReportGenerateRequest
{
    /** 上报类型（01学生 02课程 03成绩 04教师） */
    @NotBlank(message = "请选择上报类型")
    @Size(max = 10, message = "上报类型不合法")
    private String reportType;

    /** 上报年度 */
    @NotBlank(message = "请填写上报年度")
    @Size(max = 10, message = "上报年度不合法")
    private String reportYear;

    /** 统计范围院系ID（空或 0 表示全校） */
    private Long scopeDeptId;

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

    public Long getScopeDeptId()
    {
        return scopeDeptId;
    }

    public void setScopeDeptId(Long scopeDeptId)
    {
        this.scopeDeptId = scopeDeptId;
    }
}
