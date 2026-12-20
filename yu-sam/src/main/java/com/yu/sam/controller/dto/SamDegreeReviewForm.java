package com.yu.sam.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotNull;

/**
 * 学位资格审核表单，只声明客户端可写字段。
 *
 * <p>审核结论「由谁在什么时候给出什么结论」全部由状态机改写：autoReview/batchAutoReview 会写入
 * isGpaQualified/isDegreeCourseQualified/isThesisQualified、reviewStatus、reviewDate、reviewer
 * 与 reviewOpinion 汇总。这些字段客户端可写即等于可自行宣布「学位资格合格」，故一律剥离；
 * 剩余字段是审核依据（学生、绩点、学位类型/门类）与记录维护信息。</p>
 */
public class SamDegreeReviewForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 审核ID（编辑时必传） */
    private Long reviewId;

    /** 学生ID */
    @NotNull(message = "学生ID不能为空")
    private Long studentId;

    /** 毕业审核ID */
    private Long graduationReviewId;

    /** 平均绩点 */
    private Double gpa;

    /** 学位类型 */
    private String degreeType;

    /** 学位学科门类 */
    private String degreeField;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getReviewId() { return reviewId; }
    public void setReviewId(Long reviewId) { this.reviewId = reviewId; }

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public Long getGraduationReviewId() { return graduationReviewId; }
    public void setGraduationReviewId(Long graduationReviewId) { this.graduationReviewId = graduationReviewId; }

    public Double getGpa() { return gpa; }
    public void setGpa(Double gpa) { this.gpa = gpa; }

    public String getDegreeType() { return degreeType; }
    public void setDegreeType(String degreeType) { this.degreeType = degreeType; }

    public String getDegreeField() { return degreeField; }
    public void setDegreeField(String degreeField) { this.degreeField = degreeField; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
