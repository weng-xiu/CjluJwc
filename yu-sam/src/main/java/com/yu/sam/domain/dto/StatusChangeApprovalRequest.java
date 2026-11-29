package com.yu.sam.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 学籍异动审批请求，避免任意 Map 字段进入审批链路。
 */
public class StatusChangeApprovalRequest
{
    @NotBlank(message = "流程任务ID不能为空")
    @Size(max = 64, message = "流程任务ID长度不能超过64个字符")
    private String taskId;

    @Size(max = 500, message = "审批意见长度不能超过500个字符")
    private String comment;

    public String getTaskId() { return taskId; }
    public void setTaskId(String taskId) { this.taskId = taskId; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
}
