package com.yu.portal.controller.dto;

import java.io.Serializable;
import java.util.Date;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 调停课申请表单，只声明客户端可写字段。
 *
 * <p>审批结果（approveStatus/approveBy/approveTime/approveComment）由服务端
 * approve/reject/cancelByApplicant 按状态机回写 —— approveStatus 是「是否已审批」的唯一判据，
 * 客户端可写就能自行宣布「已通过」；申请人 applicant 与归属判据 createBy 由控制器按登录教师写入
 * （列表/撤销的越权过滤都依赖 createBy），故以上字段不进表单；审计四列与 delFlag 同理；
 * createByExact 只是列表精确过滤用的查询辅助属性。</p>
 */
public class PortalAdjustmentForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 排课ID */
    @NotNull(message = "排课ID不能为空")
    private Long scheduleId;

    /** 调整类型（1调课 2停课 3补课） */
    @NotBlank(message = "调整类型不能为空")
    @Size(min = 0, max = 20, message = "调整类型长度不能超过20个字符")
    private String adjustType;

    /** 原日期 */
    private Date originalDate;

    /** 新日期 */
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

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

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

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
