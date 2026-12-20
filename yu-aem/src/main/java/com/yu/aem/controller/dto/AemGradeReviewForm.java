package com.yu.aem.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 成绩复核审批表单，只声明客户端可写字段。
 *
 * <p>审批留痕与流程字段（approveStatus/approveBy/approveTime/approveOpinion/procInstId、
 * deptApproveBy/deptApproveTime/deptOpinion、aaApproveBy/aaApproveTime/aaOpinion）
 * 全部由 insertAemGradeReview 的默认待审逻辑、approveReview/approveReviewByFlow/cancelByApplicant
 * 与 Flowable 提交链路改写，客户端可传即等于可伪造审批结论，故一律剥离；
 * createBy 由服务端兜底当前登录用户（结果通知与撤销判断依赖它）；
 * 审计列与 params 来自 BaseEntity。以上字段刻意不出现在本表单。</p>
 */
public class AemGradeReviewForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 复核ID（编辑时必传） */
    private Long reviewId;

    /** 成绩ID */
    @NotNull(message = "成绩ID不能为空")
    private Long gradeId;

    /** 学生ID */
    @NotNull(message = "学生ID不能为空")
    private Long studentId;

    /** 课程ID */
    @NotNull(message = "课程ID不能为空")
    private Long courseId;

    /** 原成绩 */
    private Double originalScore;

    /** 新成绩 */
    private Double newScore;

    /** 复核原因 */
    @NotBlank(message = "复核原因不能为空")
    @Size(min = 0, max = 500, message = "复核原因长度不能超过500个字符")
    private String reviewReason;

    /** 复核类型（0成绩修改 1成绩复核） */
    private String reviewType;

    /** 状态 */
    private String status;

    /** 备注 */
    private String remark;

    public Long getReviewId() { return reviewId; }
    public void setReviewId(Long reviewId) { this.reviewId = reviewId; }

    public Long getGradeId() { return gradeId; }
    public void setGradeId(Long gradeId) { this.gradeId = gradeId; }

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }

    public Double getOriginalScore() { return originalScore; }
    public void setOriginalScore(Double originalScore) { this.originalScore = originalScore; }

    public Double getNewScore() { return newScore; }
    public void setNewScore(Double newScore) { this.newScore = newScore; }

    public String getReviewReason() { return reviewReason; }
    public void setReviewReason(String reviewReason) { this.reviewReason = reviewReason; }

    public String getReviewType() { return reviewType; }
    public void setReviewType(String reviewType) { this.reviewType = reviewType; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
