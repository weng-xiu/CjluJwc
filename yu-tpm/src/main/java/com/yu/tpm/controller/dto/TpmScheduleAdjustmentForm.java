package com.yu.tpm.controller.dto;

import java.io.Serializable;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 调停课申请表单，只声明客户端可写字段。
 *
 * <p>approveStatus/approveBy/approveTime/approveComment 是审批状态机与留痕，由
 * approve/reject/cancelByApplicant 回写 —— approveStatus 是「是否已审批」的唯一判据，
 * 客户端可写就能自行宣布「已通过」或跳过审批待办通知；
 * courseName/originalClassroomName/originalWeekDay/originalStartPeriod/originalEndPeriod/
 * newClassName 是联查装配的展示字段，createByExact 是门户本人过滤用的查询辅助属性，
 * 三者 insert/update 都不写；delFlag 由软删接口维护；审计四列与 params/searchValue 来自 BaseEntity。
 * originalDate/newDate 的 @JsonFormat(yyyy-MM-dd) 必须保留 —— 全局 date-format 是
 * yyyy-MM-dd HH:mm:ss，缺了它前端提交的纯日期无法反序列化。</p>
 */
public class TpmScheduleAdjustmentForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 调整ID（编辑时必传） */
    private Long adjustId;

    /** 排课ID */
    @NotNull(message = "排课ID不能为空")
    private Long scheduleId;

    /** 调整类型 */
    @NotBlank(message = "调整类型不能为空")
    @Size(min = 0, max = 20, message = "调整类型长度不能超过20个字符")
    private String adjustType;

    /** 原日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date originalDate;

    /** 新日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date newDate;

    /** 新教室ID */
    private Long newClassroomId;

    /** 新星期几 */
    private Integer newWeekDay;

    /** 新开始节次 */
    private Integer newStartPeriod;

    /** 新结束节次 */
    private Integer newEndPeriod;

    /** 申请原因 */
    @NotBlank(message = "申请原因不能为空")
    @Size(min = 0, max = 500, message = "申请原因长度不能超过500个字符")
    private String reason;

    /** 申请人 */
    private String applicant;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getAdjustId() { return adjustId; }
    public void setAdjustId(Long adjustId) { this.adjustId = adjustId; }

    public Long getScheduleId() { return scheduleId; }
    public void setScheduleId(Long scheduleId) { this.scheduleId = scheduleId; }

    public String getAdjustType() { return adjustType; }
    public void setAdjustType(String adjustType) { this.adjustType = adjustType; }

    public Date getOriginalDate() { return originalDate; }
    public void setOriginalDate(Date originalDate) { this.originalDate = originalDate; }

    public Date getNewDate() { return newDate; }
    public void setNewDate(Date newDate) { this.newDate = newDate; }

    public Long getNewClassroomId() { return newClassroomId; }
    public void setNewClassroomId(Long newClassroomId) { this.newClassroomId = newClassroomId; }

    public Integer getNewWeekDay() { return newWeekDay; }
    public void setNewWeekDay(Integer newWeekDay) { this.newWeekDay = newWeekDay; }

    public Integer getNewStartPeriod() { return newStartPeriod; }
    public void setNewStartPeriod(Integer newStartPeriod) { this.newStartPeriod = newStartPeriod; }

    public Integer getNewEndPeriod() { return newEndPeriod; }
    public void setNewEndPeriod(Integer newEndPeriod) { this.newEndPeriod = newEndPeriod; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getApplicant() { return applicant; }
    public void setApplicant(String applicant) { this.applicant = applicant; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
