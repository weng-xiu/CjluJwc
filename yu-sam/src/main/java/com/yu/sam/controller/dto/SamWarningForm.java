package com.yu.sam.controller.dto;

import java.io.Serializable;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 学籍预警表单，只声明客户端可写字段。
 *
 * <p>审计列（createBy/createTime/updateBy/updateTime）由服务端赋值；
 * 解除日期/解除说明（resolveDate/resolveRemark）由帮扶完结流程
 * SamWarningAssistServiceImpl.finish 与 isResolved 成对写入，预警页无对应输入项
 * （编辑时由详情回填、动态 update 不会覆盖库内值），故剥离以免客户端伪造解除时间。
 * 是否解除（isResolved）保留：预警页有单选输入项，add/edit 路径服务端不覆盖。</p>
 */
public class SamWarningForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 预警ID（编辑时必传） */
    private Long warningId;

    /** 学生ID */
    @NotNull(message = "学生ID不能为空")
    private Long studentId;

    /** 学期ID */
    private Long semesterId;

    /** 预警类型（0成绩预警 1学分预警 2出勤预警 3综合预警） */
    @NotBlank(message = "预警类型不能为空")
    @Size(min = 0, max = 1, message = "预警类型长度不能超过1个字符")
    private String warningType;

    /** 预警级别（0一般 1严重 2高危） */
    private String warningLevel;

    /** 预警原因 */
    @Size(min = 0, max = 500, message = "预警原因长度不能超过500个字符")
    private String warningReason;

    /** 预警日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date warningDate;

    /** 是否解除（0否 1是） */
    private String isResolved;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getWarningId() { return warningId; }
    public void setWarningId(Long warningId) { this.warningId = warningId; }

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public Long getSemesterId() { return semesterId; }
    public void setSemesterId(Long semesterId) { this.semesterId = semesterId; }

    public String getWarningType() { return warningType; }
    public void setWarningType(String warningType) { this.warningType = warningType; }

    public String getWarningLevel() { return warningLevel; }
    public void setWarningLevel(String warningLevel) { this.warningLevel = warningLevel; }

    public String getWarningReason() { return warningReason; }
    public void setWarningReason(String warningReason) { this.warningReason = warningReason; }

    public Date getWarningDate() { return warningDate; }
    public void setWarningDate(Date warningDate) { this.warningDate = warningDate; }

    public String getIsResolved() { return isResolved; }
    public void setIsResolved(String isResolved) { this.isResolved = isResolved; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
