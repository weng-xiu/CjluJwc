package com.yu.common.office;

import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;

/**
 * 异步 Office 任务。
 *
 * <p>任务元数据、导入输入与导出结果均持久化到 MySQL，任一应用实例都可查询；
 * 敏感上下文与大字节列不直接序列化给前端。</p>
 *
 * <p>状态机：'0' 待执行 → '1' 执行中 → '2' 成功 / '3' 失败。</p>
 */
public class OfficeTask
{
    public static final String STATUS_PENDING = "0";

    public static final String STATUS_RUNNING = "1";

    public static final String STATUS_SUCCEEDED = "2";

    public static final String STATUS_FAILED = "3";

    private Long taskId;

    /** 处理器类型，由服务端固定注册，不接受客户端任意指定。 */
    private String taskType;

    /** 同一用户 + 类型 + 业务键同时只允许一个未完成任务。 */
    private String bizKey;

    private Long ownerUserId;

    private String ownerUsername;

    /** 仅保存恢复数据权限所需的用户快照，不含 token、密码、邮箱和手机号。 */
    @JsonIgnore
    private String principalJson;

    @JsonIgnore
    private String requestJson;

    @JsonIgnore
    private String inputFileName;

    @JsonIgnore
    private byte[] inputData;

    private String taskStatus;

    private Integer totalCount;

    private Integer processedCount;

    /** 导入结果或导出摘要，由处理器生成。 */
    private String resultJson;

    @JsonIgnore
    private byte[] resultData;

    private String resultFileName;

    private String contentType;

    private String errorMsg;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date startTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date endTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date expireTime;

    public Long getTaskId()
    {
        return taskId;
    }

    public void setTaskId(Long taskId)
    {
        this.taskId = taskId;
    }

    public String getTaskType()
    {
        return taskType;
    }

    public void setTaskType(String taskType)
    {
        this.taskType = taskType;
    }

    public String getBizKey()
    {
        return bizKey;
    }

    public void setBizKey(String bizKey)
    {
        this.bizKey = bizKey;
    }

    public Long getOwnerUserId()
    {
        return ownerUserId;
    }

    public void setOwnerUserId(Long ownerUserId)
    {
        this.ownerUserId = ownerUserId;
    }

    public String getOwnerUsername()
    {
        return ownerUsername;
    }

    public void setOwnerUsername(String ownerUsername)
    {
        this.ownerUsername = ownerUsername;
    }

    public String getPrincipalJson()
    {
        return principalJson;
    }

    public void setPrincipalJson(String principalJson)
    {
        this.principalJson = principalJson;
    }

    public String getRequestJson()
    {
        return requestJson;
    }

    public void setRequestJson(String requestJson)
    {
        this.requestJson = requestJson;
    }

    public String getInputFileName()
    {
        return inputFileName;
    }

    public void setInputFileName(String inputFileName)
    {
        this.inputFileName = inputFileName;
    }

    public byte[] getInputData()
    {
        return inputData;
    }

    public void setInputData(byte[] inputData)
    {
        this.inputData = inputData;
    }

    public String getTaskStatus()
    {
        return taskStatus;
    }

    public void setTaskStatus(String taskStatus)
    {
        this.taskStatus = taskStatus;
    }

    public Integer getTotalCount()
    {
        return totalCount;
    }

    public void setTotalCount(Integer totalCount)
    {
        this.totalCount = totalCount;
    }

    public Integer getProcessedCount()
    {
        return processedCount;
    }

    public void setProcessedCount(Integer processedCount)
    {
        this.processedCount = processedCount;
    }

    public String getResultJson()
    {
        return resultJson;
    }

    public void setResultJson(String resultJson)
    {
        this.resultJson = resultJson;
    }

    public byte[] getResultData()
    {
        return resultData;
    }

    public void setResultData(byte[] resultData)
    {
        this.resultData = resultData;
    }

    public String getResultFileName()
    {
        return resultFileName;
    }

    public void setResultFileName(String resultFileName)
    {
        this.resultFileName = resultFileName;
    }

    public String getContentType()
    {
        return contentType;
    }

    public void setContentType(String contentType)
    {
        this.contentType = contentType;
    }

    public String getErrorMsg()
    {
        return errorMsg;
    }

    public void setErrorMsg(String errorMsg)
    {
        this.errorMsg = errorMsg;
    }

    public Date getCreateTime()
    {
        return createTime;
    }

    public void setCreateTime(Date createTime)
    {
        this.createTime = createTime;
    }

    public Date getStartTime()
    {
        return startTime;
    }

    public void setStartTime(Date startTime)
    {
        this.startTime = startTime;
    }

    public Date getEndTime()
    {
        return endTime;
    }

    public void setEndTime(Date endTime)
    {
        this.endTime = endTime;
    }

    public Date getExpireTime()
    {
        return expireTime;
    }

    public void setExpireTime(Date expireTime)
    {
        this.expireTime = expireTime;
    }

    /** 前端轮询直接展示的进度百分比。 */
    public int getProgressPercent()
    {
        if (STATUS_SUCCEEDED.equals(taskStatus))
        {
            return 100;
        }
        int total = totalCount == null ? 0 : totalCount;
        int processed = processedCount == null ? 0 : processedCount;
        if (total <= 0)
        {
            return 0;
        }
        if (processed >= total)
        {
            return 100;
        }
        return (int) (processed * 100L / total);
    }

    public boolean isTerminal()
    {
        return STATUS_SUCCEEDED.equals(taskStatus) || STATUS_FAILED.equals(taskStatus);
    }
}
