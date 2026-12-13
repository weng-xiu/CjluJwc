package com.yu.aem.domain;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.yu.common.annotation.Excel;
import com.yu.common.core.domain.base.BaseEntity;

import java.util.List;

/**
 * 成绩记录对象 aem_grade_record
 * 
 * @author ruoyi
 * @date 2026-05-11
 */
public class AemGradeRecord extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 成绩ID */
    private Long gradeId;

    /** 学生ID */
    @Excel(name = "学生ID")
    private Long studentId;

    /** 课程ID */
    @Excel(name = "课程ID")
    private Long courseId;

    /** 学期ID */
    @Excel(name = "学期ID")
    private Long semesterId;

    /** 考试类型（0正考 1补考 2重修） */
    @Excel(name = "考试类型", readConverterExp = "0=正考,1=补考,2=重修")
    private String examType;

    /** 平时成绩 */
    @Excel(name = "平时成绩")
    private Double regularScore;

    /** 考试成绩 */
    @Excel(name = "考试成绩")
    private Double examScore;

    /** 总成绩 */
    @Excel(name = "总成绩")
    private Double totalScore;

    /** 绩点 */
    @Excel(name = "绩点")
    private Double gradePoint;

    /** 等级 */
    @Excel(name = "等级", readConverterExp = "A=优秀,B=良好,C=中等,D=及格,F=不及格")
    private String gradeLevel;

    /** 是否通过（0否 1是） */
    @Excel(name = "是否通过", readConverterExp = "0=否,1=是")
    private String isPass;

    /** 是否已复核（0未复核 1已复核） */
    @Excel(name = "是否已复核", readConverterExp = "0=未复核,1=已复核")
    private String isReviewed;

    /** 状态 */
    @Excel(name = "状态", readConverterExp = "0=正常,1=停用")
    private String status;

    /** A5：提交状态（0未提交 1已提交待审 2已锁定 3已驳回可改） */
    @Excel(name = "提交状态", readConverterExp = "0=未提交,1=已提交待审,2=已锁定,3=已驳回")
    private String submitStatus;

    /** A5：提交人 */
    private String submitBy;

    /** A5：提交时间 */
    @com.fasterxml.jackson.annotation.JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private java.util.Date submitTime;

    /** A5：锁定（审核通过）时间 */
    @com.fasterxml.jackson.annotation.JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private java.util.Date lockTime;

    /** 课程学分（非持久化，JOIN tpm_course_library 取得，用于GPA加权计算） */
    private transient Double credit;

    /** 课程名称（非持久化，JOIN tpm_course_library 取得，供门户移动端展示） */
    private transient String courseName;

    /** 学期名称（非持久化，JOIN brm_semester 取得，供门户移动端分组展示） */
    private transient String semesterName;

    /** 课程编码（非持久化，JOIN tpm_course_library 取得，供门户成绩查询/成绩录入列表展示） */
    private transient String courseCode;

    /** 学号（非持久化，JOIN sam_student 取得，供教师端成绩录入列表与录入矩阵展示） */
    private transient String studentNo;

    /** 学生姓名（非持久化，JOIN sam_student 取得，供教师端成绩录入列表与录入矩阵展示） */
    private transient String studentName;

    /** 子表：成绩复核记录 */
    private List<AemGradeReview> reviews;

    public List<AemGradeReview> getReviews() { return reviews; }
    public void setReviews(List<AemGradeReview> reviews) { this.reviews = reviews; }

    public Double getCredit() { return credit; }
    public void setCredit(Double credit) { this.credit = credit; }

    public String getCourseName() { return courseName; }
    public void setCourseName(String courseName) { this.courseName = courseName; }

    public String getSemesterName() { return semesterName; }
    public void setSemesterName(String semesterName) { this.semesterName = semesterName; }

    public String getCourseCode() { return courseCode; }
    public void setCourseCode(String courseCode) { this.courseCode = courseCode; }

    public String getStudentNo() { return studentNo; }
    public void setStudentNo(String studentNo) { this.studentNo = studentNo; }

    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }

    public Long getGradeId() { return gradeId; }
    public void setGradeId(Long gradeId) { this.gradeId = gradeId; }

    @NotNull(message = "学生ID不能为空")
    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    @NotNull(message = "课程ID不能为空")
    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }

    @NotNull(message = "学期ID不能为空")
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

    public String getIsReviewed() { return isReviewed; }
    public void setIsReviewed(String isReviewed) { this.isReviewed = isReviewed; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getSubmitStatus() { return submitStatus; }
    public void setSubmitStatus(String submitStatus) { this.submitStatus = submitStatus; }

    public String getSubmitBy() { return submitBy; }
    public void setSubmitBy(String submitBy) { this.submitBy = submitBy; }

    public java.util.Date getSubmitTime() { return submitTime; }
    public void setSubmitTime(java.util.Date submitTime) { this.submitTime = submitTime; }

    public java.util.Date getLockTime() { return lockTime; }
    public void setLockTime(java.util.Date lockTime) { this.lockTime = lockTime; }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("gradeId", getGradeId())
            .append("studentId", getStudentId())
            .append("courseId", getCourseId())
            .append("semesterId", getSemesterId())
            .append("examType", getExamType())
            .append("regularScore", getRegularScore())
            .append("examScore", getExamScore())
            .append("totalScore", getTotalScore())
            .append("gradePoint", getGradePoint())
            .append("gradeLevel", getGradeLevel())
            .append("isPass", getIsPass())
            .append("isReviewed", getIsReviewed())
            .append("status", getStatus())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("remark", getRemark())
            .toString();
    }
}
