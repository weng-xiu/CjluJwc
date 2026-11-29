package com.yu.web.domain;

/**
 * 报盘导出结果，供同步下载与异步任务共用。
 */
public class StatusReportExportResult
{
    private final byte[] data;

    private final String fileName;

    private final int rowCount;

    private final String reportType;

    private final String reportYear;

    private final Long batchId;

    public StatusReportExportResult(byte[] data, String fileName, int rowCount,
            String reportType, String reportYear, Long batchId)
    {
        this.data = data;
        this.fileName = fileName;
        this.rowCount = rowCount;
        this.reportType = reportType;
        this.reportYear = reportYear;
        this.batchId = batchId;
    }

    public byte[] getData()
    {
        return data;
    }

    public String getFileName()
    {
        return fileName;
    }

    public int getRowCount()
    {
        return rowCount;
    }

    public String getReportType()
    {
        return reportType;
    }

    public String getReportYear()
    {
        return reportYear;
    }

    public Long getBatchId()
    {
        return batchId;
    }
}
