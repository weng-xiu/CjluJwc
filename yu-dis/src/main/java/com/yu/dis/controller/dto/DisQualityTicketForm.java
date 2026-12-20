package com.yu.dis.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 质量异常工单表单，只声明客户端可写字段。
 *
 * <p>delFlag 是软删标志，由 insertDisQualityTicket 默认置 '0'、deleteDisQualityTicketByTicketIds
 * 置 '2'，客户端可写即等于可造出「隐藏工单」或绕过 del_flag='0' 的列表过滤；
 * resolvedTime 是处置状态机回填量（status=2 时由 updateDisQualityTicket 补当前时间）；
 * createBy/updateBy 由控制器按登录态写入（工单创建人与处置留痕）；
 * 其余审计列与 params 来自 BaseEntity。以上字段刻意不出现在本表单。</p>
 */
public class DisQualityTicketForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 工单ID（编辑时必传） */
    private Long ticketId;

    /** 关联同步任务ID（可空=人工登记） */
    private Long taskId;

    /** 任务名称（快照） */
    @Size(min = 0, max = 100, message = "任务名称长度不能超过100个字符")
    private String taskName;

    /** 异常类型（0失败率超标 1连续失败 2长时间未同步 3其他） */
    @NotBlank(message = "异常类型不能为空")
    private String anomalyType;

    /** 严重程度（0低 1中 2高） */
    private String severity;

    /** 异常描述 */
    @Size(min = 0, max = 500, message = "异常描述长度不能超过500个字符")
    private String anomalyDetail;

    /** 生成时失败率（百分比） */
    private Double failRate;

    /** 处置状态（0待处理 1处理中 2已解决 3已关闭） */
    private String status;

    /** 处置责任人 */
    @Size(min = 0, max = 64, message = "处置责任人长度不能超过64个字符")
    private String assignee;

    /** 处置结论 */
    @Size(min = 0, max = 500, message = "处置结论长度不能超过500个字符")
    private String resolution;

    /** 备注 */
    private String remark;

    public Long getTicketId() { return ticketId; }
    public void setTicketId(Long ticketId) { this.ticketId = ticketId; }

    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }

    public String getTaskName() { return taskName; }
    public void setTaskName(String taskName) { this.taskName = taskName; }

    public String getAnomalyType() { return anomalyType; }
    public void setAnomalyType(String anomalyType) { this.anomalyType = anomalyType; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public String getAnomalyDetail() { return anomalyDetail; }
    public void setAnomalyDetail(String anomalyDetail) { this.anomalyDetail = anomalyDetail; }

    public Double getFailRate() { return failRate; }
    public void setFailRate(Double failRate) { this.failRate = failRate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getAssignee() { return assignee; }
    public void setAssignee(String assignee) { this.assignee = assignee; }

    public String getResolution() { return resolution; }
    public void setResolution(String resolution) { this.resolution = resolution; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
