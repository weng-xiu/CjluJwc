package com.yu.sam.controller.dto;

import java.io.Serializable;
import java.util.Date;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * OBE持续改进台账表单，只声明客户端可写字段。
 *
 * <p>delFlag 是软删除标志，毕业要求编号/名称（grCode/grName）是联查展示字段，均剥离。
 * status 与 effectAttainment/effectNote 保留：台账的「进行中→已完成→已验证」由管理端手工推进，
 * 改进后达成度与反馈说明就是这一步的录入内容。</p>
 */
public class SamObeImprovementForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 改进台账ID（编辑时必传） */
    private Long impId;

    /** 培养方案ID */
    @NotNull(message = "培养方案ID不能为空")
    private Long planId;

    /** 学期ID */
    private Long semesterId;

    /** 毕业要求ID */
    private Long grId;

    /** 指标点ID（可空=整条毕业要求） */
    private Long ipId;

    /** 发现周期 */
    private String sourceTerm;

    /** 发现时达成度 */
    private Double attainment;

    /** 发现时目标值 */
    private Double targetValue;

    /** 问题分析 */
    private String problemDesc;

    /** 改进措施 */
    @NotNull(message = "改进措施不能为空")
    @Size(min = 0, max = 500, message = "改进措施长度不能超过500个字符")
    private String measure;

    /** 责任人 */
    private String owner;

    /** 计划完成日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date dueDate;

    /** 状态（0进行中 1已完成 2已验证） */
    private String status;

    /** 效果反馈：改进后达成度 */
    private Double effectAttainment;

    /** 效果反馈说明 */
    private String effectNote;

    /** 备注 */
    private String remark;

    public Long getImpId() { return impId; }
    public void setImpId(Long impId) { this.impId = impId; }

    public Long getPlanId() { return planId; }
    public void setPlanId(Long planId) { this.planId = planId; }

    public Long getSemesterId() { return semesterId; }
    public void setSemesterId(Long semesterId) { this.semesterId = semesterId; }

    public Long getGrId() { return grId; }
    public void setGrId(Long grId) { this.grId = grId; }

    public Long getIpId() { return ipId; }
    public void setIpId(Long ipId) { this.ipId = ipId; }

    public String getSourceTerm() { return sourceTerm; }
    public void setSourceTerm(String sourceTerm) { this.sourceTerm = sourceTerm; }

    public Double getAttainment() { return attainment; }
    public void setAttainment(Double attainment) { this.attainment = attainment; }

    public Double getTargetValue() { return targetValue; }
    public void setTargetValue(Double targetValue) { this.targetValue = targetValue; }

    public String getProblemDesc() { return problemDesc; }
    public void setProblemDesc(String problemDesc) { this.problemDesc = problemDesc; }

    public String getMeasure() { return measure; }
    public void setMeasure(String measure) { this.measure = measure; }

    public String getOwner() { return owner; }
    public void setOwner(String owner) { this.owner = owner; }

    public Date getDueDate() { return dueDate; }
    public void setDueDate(Date dueDate) { this.dueDate = dueDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Double getEffectAttainment() { return effectAttainment; }
    public void setEffectAttainment(Double effectAttainment) { this.effectAttainment = effectAttainment; }

    public String getEffectNote() { return effectNote; }
    public void setEffectNote(String effectNote) { this.effectNote = effectNote; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
