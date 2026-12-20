package com.yu.sam.controller.dto;

import java.io.Serializable;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 学生干预台账表单，只声明客户端可写字段。
 *
 * <p>审计列（createBy/createTime/updateBy/updateTime）由服务端赋值；delFlag 是软删标记
 * （deleteInterventionByIds 置 2），客户端可写即等于可伪造删除态，故剥离；
 * 效果指标（baselineGpa/effectGpa/baselinePassRate/effectPassRate/gpaDelta/passRateDelta）
 * 与学期名称、学号姓名均为 enrichEffect/联查现算的非表字段，回传也落不了库。
 * 状态（0进行中 1已完成 2已关闭）是业务列：台账页有选择项、服务端不覆盖，故保留。</p>
 */
public class SamStudentInterventionForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 干预记录ID（编辑时必传） */
    private Long interventionId;

    /** 学生ID */
    @NotNull(message = "学生ID不能为空")
    private Long studentId;

    /** 预警类型（0学业预警 1成绩预警 2出勤预警 3其他） */
    private String warningType;

    /** 干预类型（0学业辅导 1心理疏导 2家校联系 3课程重修 4学习计划 5其他） */
    @NotBlank(message = "干预类型不能为空")
    private String interventionType;

    /** 干预措施 */
    @NotBlank(message = "干预措施不能为空")
    @Size(min = 0, max = 500, message = "干预措施长度不能超过500个字符")
    private String measure;

    /** 帮扶人 */
    private String helperName;

    /** 基线学期ID（干预前） */
    private Long baselineSemesterId;

    /** 效果考察学期ID */
    private Long effectSemesterId;

    /** 干预开始日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date startDate;

    /** 干预结束日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date endDate;

    /** 状态（0进行中 1已完成 2已关闭） */
    private String status;

    /** 效果结论（定性描述） */
    private String effectNote;

    /** 备注 */
    private String remark;

    public Long getInterventionId() { return interventionId; }
    public void setInterventionId(Long interventionId) { this.interventionId = interventionId; }

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public String getWarningType() { return warningType; }
    public void setWarningType(String warningType) { this.warningType = warningType; }

    public String getInterventionType() { return interventionType; }
    public void setInterventionType(String interventionType) { this.interventionType = interventionType; }

    public String getMeasure() { return measure; }
    public void setMeasure(String measure) { this.measure = measure; }

    public String getHelperName() { return helperName; }
    public void setHelperName(String helperName) { this.helperName = helperName; }

    public Long getBaselineSemesterId() { return baselineSemesterId; }
    public void setBaselineSemesterId(Long baselineSemesterId) { this.baselineSemesterId = baselineSemesterId; }

    public Long getEffectSemesterId() { return effectSemesterId; }
    public void setEffectSemesterId(Long effectSemesterId) { this.effectSemesterId = effectSemesterId; }

    public Date getStartDate() { return startDate; }
    public void setStartDate(Date startDate) { this.startDate = startDate; }

    public Date getEndDate() { return endDate; }
    public void setEndDate(Date endDate) { this.endDate = endDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getEffectNote() { return effectNote; }
    public void setEffectNote(String effectNote) { this.effectNote = effectNote; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
