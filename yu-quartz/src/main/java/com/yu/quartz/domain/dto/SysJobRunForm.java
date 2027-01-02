package com.yu.quartz.domain.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 定时任务「立即执行一次」表单。
 *
 * <p>只消费 jobId 与 jobGroup：前者定位任务、后者参与拼 {@code JobKey(jobId, jobGroup)}，
 * 二者原本都从 {@code SysJob} 实体里取。jobId 必填；jobGroup 不加必填——历史调用方若省略，
 * 现状是查不到 JobKey 而回「任务不存在或已过期」，此处保持该降级语义不变。</p>
 */
public class SysJobRunForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 任务ID */
    @NotNull(message = "任务ID不能为空")
    private Long jobId;

    /** 任务组名 */
    @Size(max = 64, message = "任务组名长度不能超过64个字符")
    private String jobGroup;

    public Long getJobId() { return jobId; }
    public void setJobId(Long jobId) { this.jobId = jobId; }

    public String getJobGroup() { return jobGroup; }
    public void setJobGroup(String jobGroup) { this.jobGroup = jobGroup; }
}
