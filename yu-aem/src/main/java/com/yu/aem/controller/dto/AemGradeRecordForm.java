package com.yu.aem.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotNull;

/**
 * 成绩记录表单，只声明客户端可写字段。
 *
 * <p>A5 提交/审核流程字段（submitStatus/submitBy/submitTime/lockTime）由服务端按
 * submitGrade/auditGrade/unlockGrade 改写；isReviewed 由复核流程回写，且是
 * updateAemGradeRecord 的「已复核不可修改」守卫判据，客户端伪造即可绕过守卫；
 * 审计列（createBy/createTime/updateBy/updateTime）由 BaseEntity 与服务端赋值。
 * 以上字段刻意不出现在本表单，故不会被请求体绑定进实体。</p>
 */
public class AemGradeRecordForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 成绩ID（编辑时必传） */
    private Long gradeId;

    /** 学生ID */
    @NotNull(message = "学生ID不能为空")
    private Long studentId;

    /** 课程ID */
    @NotNull(message = "课程ID不能为空")
    private Long courseId;

    /** 学期ID */
    @NotNull(message = "学期ID不能为空")
    private Long semesterId;

    /** 考试类型（0正考 1补考 2重修） */
    private String examType;

    /** 平时成绩 */
    private Double regularScore;

    /** 考试成绩 */
    private Double examScore;

    /** 总成绩 */
    private Double totalScore;

    /** 绩点 */
    private Double gradePoint;

    /** 等级 */
    private String gradeLevel;

    /** 是否通过（0否 1是） */
    private String isPass;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getGradeId() { return gradeId; }
    public void setGradeId(Long gradeId) { this.gradeId = gradeId; }

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }

    public Long getSemesterId() { return semesterId; }
    public void setSemesterId(Long semesterId) { this.semesterId = semesterId; }

    public String getExamType() { return examType; }
    public void setExamType(String examType) { this.examType = examType; }

    public Double getRegularScore() { return regularScore; }
    public void setRegularScore(Double regularScore) { this.regularScore = regularScore; }

    public Double getExamScore() { return examScore; }
    public void setExamScore(Double examScore) { this.examScore = examScore; }

    public Double getTotalScore() { return totalScore; }
    public void setTotalScore(Double totalScore) { this.totalScore = totalScore; }

    public Double getGradePoint() { return gradePoint; }
    public void setGradePoint(Double gradePoint) { this.gradePoint = gradePoint; }

    public String getGradeLevel() { return gradeLevel; }
    public void setGradeLevel(String gradeLevel) { this.gradeLevel = gradeLevel; }

    public String getIsPass() { return isPass; }
    public void setIsPass(String isPass) { this.isPass = isPass; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
