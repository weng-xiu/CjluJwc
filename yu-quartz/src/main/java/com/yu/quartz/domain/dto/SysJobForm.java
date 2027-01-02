package com.yu.quartz.domain.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 定时任务新增/修改表单，只声明客户端可写字段。
 *
 * <p>取代原先直接绑定 {@code SysJob} 实体：审计四列与 remark 之外的实体字段（含 BaseEntity 的
 * params/searchValue/audit）不再可被客户端写入，nextValidTime 由 cron 实时推算、本就不是入参。
 * 长度上限取库表列宽：job_name/job_group 64、invoke_target 500、cron_expression 255、
 * misfire_policy/concurrent/status 各 1、remark 500。</p>
 *
 * <p>注意：这里只做「必填 + 长度」这类入参形状校验；cron 合法性、rmi/ldap(s)/http(s)、
 * 违规类与白名单六道业务守卫仍由控制器在转换后逐条判断（回 500 文案），语义未变。</p>
 */
public class SysJobForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 任务ID（修改时必传） */
    private Long jobId;

    /** 任务名称 */
    @NotBlank(message = "任务名称不能为空")
    @Size(max = 64, message = "任务名称长度不能超过64个字符")
    private String jobName;

    /** 任务组名 */
    @Size(max = 64, message = "任务组名长度不能超过64个字符")
    private String jobGroup;

    /** 调用目标字符串 */
    @NotBlank(message = "调用目标字符串不能为空")
    @Size(max = 500, message = "调用目标字符串长度不能超过500个字符")
    private String invokeTarget;

    /** cron 执行表达式 */
    @NotBlank(message = "Cron执行表达式不能为空")
    @Size(max = 255, message = "Cron执行表达式长度不能超过255个字符")
    private String cronExpression;

    /** cron 计划策略（0默认 1立即触发 2触发一次 3不触发） */
    @Size(max = 1, message = "计划策略长度不能超过1个字符")
    private String misfirePolicy;

    /** 是否并发执行（0允许 1禁止） */
    @Size(max = 1, message = "并发标记长度不能超过1个字符")
    private String concurrent;

    /** 任务状态（0正常 1暂停） */
    @Size(max = 1, message = "状态长度不能超过1个字符")
    private String status;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过500个字符")
    private String remark;

    public Long getJobId() { return jobId; }
    public void setJobId(Long jobId) { this.jobId = jobId; }

    public String getJobName() { return jobName; }
    public void setJobName(String jobName) { this.jobName = jobName; }

    public String getJobGroup() { return jobGroup; }
    public void setJobGroup(String jobGroup) { this.jobGroup = jobGroup; }

    public String getInvokeTarget() { return invokeTarget; }
    public void setInvokeTarget(String invokeTarget) { this.invokeTarget = invokeTarget; }

    public String getCronExpression() { return cronExpression; }
    public void setCronExpression(String cronExpression) { this.cronExpression = cronExpression; }

    public String getMisfirePolicy() { return misfirePolicy; }
    public void setMisfirePolicy(String misfirePolicy) { this.misfirePolicy = misfirePolicy; }

    public String getConcurrent() { return concurrent; }
    public void setConcurrent(String concurrent) { this.concurrent = concurrent; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
