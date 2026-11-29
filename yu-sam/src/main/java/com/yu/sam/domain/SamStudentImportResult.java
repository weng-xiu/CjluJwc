package com.yu.sam.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * 学籍 Excel 导入结果，供同步回显与异步任务共同使用。
 */
public class SamStudentImportResult
{
    private int total;

    private int inserted;

    private int updated;

    private int failed;

    private final List<String> failureMessages = new ArrayList<>();

    /** 成功写入或更新的行数；异步任务 processedCount 使用已处理总数 total。 */
    public int successCount()
    {
        return inserted + updated;
    }

    /** 失败明细最多展示前十条，避免结果字段无限增长。 */
    public void addFailure(String message)
    {
        failed++;
        if (failureMessages.size() < 10)
        {
            failureMessages.add(message);
        }
    }

    public String summaryMessage()
    {
        StringBuilder message = new StringBuilder("导入完成：新增 ")
                .append(inserted).append(" 条，更新 ").append(updated)
                .append(" 条，失败 ").append(failed).append(" 条。");
        if (!failureMessages.isEmpty())
        {
            message.append(String.join("；", failureMessages));
        }
        return message.toString();
    }

    public int getTotal()
    {
        return total;
    }

    public void setTotal(int total)
    {
        this.total = total;
    }

    public int getInserted()
    {
        return inserted;
    }

    public void setInserted(int inserted)
    {
        this.inserted = inserted;
    }

    public int getUpdated()
    {
        return updated;
    }

    public void setUpdated(int updated)
    {
        this.updated = updated;
    }

    public int getFailed()
    {
        return failed;
    }

    public void setFailed(int failed)
    {
        this.failed = failed;
    }

    public List<String> getFailureMessages()
    {
        return failureMessages;
    }
}
