package com.yu.common.office;

/**
 * 异步 Office 处理器结果。
 */
public class OfficeTaskResult
{
    public static final String EXCEL_CONTENT_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final String resultJson;

    private final byte[] resultData;

    private final String resultFileName;

    private final String contentType;

    private final int totalCount;

    private final int processedCount;

    private OfficeTaskResult(String resultJson, byte[] resultData, String resultFileName,
            String contentType, int totalCount, int processedCount)
    {
        this.resultJson = resultJson;
        this.resultData = resultData;
        this.resultFileName = resultFileName;
        this.contentType = contentType;
        this.totalCount = totalCount;
        this.processedCount = processedCount;
    }

    /** 消息结果：processed 表示已尝试/处理行数，成功、失败或跳过明细放 resultJson。 */
    public static OfficeTaskResult message(String resultJson, int processed, int total)
    {
        return new OfficeTaskResult(resultJson, null, null, null, total, processed);
    }

    /** 导出成功：结果文件以 BLOB 持久化，跨实例下载。 */
    public static OfficeTaskResult file(String resultJson, byte[] data, String fileName, int rowCount)
    {
        return new OfficeTaskResult(resultJson, data, fileName, EXCEL_CONTENT_TYPE, rowCount, rowCount);
    }

    public String getResultJson()
    {
        return resultJson;
    }

    public byte[] getResultData()
    {
        return resultData;
    }

    public String getResultFileName()
    {
        return resultFileName;
    }

    public String getContentType()
    {
        return contentType;
    }

    public int getTotalCount()
    {
        return totalCount;
    }

    public int getProcessedCount()
    {
        return processedCount;
    }
}
