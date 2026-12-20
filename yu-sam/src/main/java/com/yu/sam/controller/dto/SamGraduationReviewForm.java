package com.yu.sam.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotNull;

/**
 * 毕业资格审核表单，只声明客户端可写字段。
 *
 * <p>审核结论与留痕（isCreditQualified/isCourseQualified/isEnglishQualified/isPeQualified、
 * reviewStatus、reviewDate、reviewer、reviewOpinion）由 autoReview/autoReviewBySnapshot/
 * batchAutoReview 按审核口径统一改写，客户端可写即等于可伪造毕业资格判定，故一律剥离；
 * 保留的两项学分是审核依据数据。</p>
 */
public class SamGraduationReviewForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 审核ID（编辑时必传） */
    private Long reviewId;

    /** 学生ID */
    @NotNull(message = "学生ID不能为空")
    private Long studentId;

    /** 已获总学分 */
    private Double totalCreditsEarned;

    /** 要求学分 */
    private Double requiredCredits;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getReviewId() { return reviewId; }
    public void setReviewId(Long reviewId) { this.reviewId = reviewId; }

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public Double getTotalCreditsEarned() { return totalCreditsEarned; }
    public void setTotalCreditsEarned(Double totalCreditsEarned) { this.totalCreditsEarned = totalCreditsEarned; }

    public Double getRequiredCredits() { return requiredCredits; }
    public void setRequiredCredits(Double requiredCredits) { this.requiredCredits = requiredCredits; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
