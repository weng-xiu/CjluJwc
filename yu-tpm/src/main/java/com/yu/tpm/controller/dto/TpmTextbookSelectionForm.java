package com.yu.tpm.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 课程教材选用表单，状态与审批留痕字段只由流程端点维护。
 */
public class TpmTextbookSelectionForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 选用记录ID（编辑时必传） */
    private Long selectionId;

    /** 学期ID */
    @NotNull(message = "学期不能为空")
    private Long semesterId;

    /** 开课计划ID（可选） */
    private Long offeringId;

    /** 课程ID */
    @NotNull(message = "课程不能为空")
    private Long courseId;

    /** 教材ID */
    @NotNull(message = "教材不能为空")
    private Long textbookId;

    /** 选用类型（1主选 2备选） */
    private String selectType;

    /** 选用理由 */
    @Size(max = 500, message = "选用理由长度不能超过500个字符")
    private String applyReason;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过500个字符")
    private String remark;

    public Long getSelectionId() { return selectionId; }
    public void setSelectionId(Long selectionId) { this.selectionId = selectionId; }
    public Long getSemesterId() { return semesterId; }
    public void setSemesterId(Long semesterId) { this.semesterId = semesterId; }
    public Long getOfferingId() { return offeringId; }
    public void setOfferingId(Long offeringId) { this.offeringId = offeringId; }
    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }
    public Long getTextbookId() { return textbookId; }
    public void setTextbookId(Long textbookId) { this.textbookId = textbookId; }
    public String getSelectType() { return selectType; }
    public void setSelectType(String selectType) { this.selectType = selectType; }
    public String getApplyReason() { return applyReason; }
    public void setApplyReason(String applyReason) { this.applyReason = applyReason; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
