package com.yu.quartz.domain.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 定时任务启停表单。
 *
 * <p>启停只消费 body 里的 jobId 与 status 两个字段；原实现直接绑 {@code SysJob} 实体，
 * 客户端可顺带传 jobName/invokeTarget/cronExpression 等（虽被服务端丢弃），
 * 且实体自身的校验注解在无 @Validated 时形同虚设。改为本表单后：
 * jobId 必填（否则 selectJobById(null) 直接 NPE）、status 必填且限 1 字符。</p>
 */
public class SysJobStatusForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 任务ID */
    @NotNull(message = "任务ID不能为空")
    private Long jobId;

    /** 任务状态（0正常 1暂停） */
    @NotBlank(message = "任务状态不能为空")
    @Size(max = 1, message = "状态长度不能超过1个字符")
    private String status;

    public Long getJobId() { return jobId; }
    public void setJobId(Long jobId) { this.jobId = jobId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
