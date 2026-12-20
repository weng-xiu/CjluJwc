package com.yu.tpm.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 课程库表单，只声明客户端可写字段。
 *
 * <p>delFlag 由软删接口 deleteTpmCourseLibraryByCourseIds 维护、planName 是联表展示字段，
 * insert/update 都不写；审计四列与 params/searchValue 来自 BaseEntity，由服务端审计与数据权限填充。
 * 校验注解与实体 getter 上的完全一致（courseCode/courseName 必填），@Excel 不搬。</p>
 */
public class TpmCourseLibraryForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 课程ID（编辑时必传） */
    private Long courseId;

    /** 课程编码 */
    @NotBlank(message = "课程编码不能为空")
    @Size(min = 0, max = 50, message = "课程编码长度不能超过50个字符")
    private String courseCode;

    /** 课程名称 */
    @NotBlank(message = "课程名称不能为空")
    @Size(min = 0, max = 200, message = "课程名称长度不能超过200个字符")
    private String courseName;

    /** 英文名称 */
    private String courseNameEn;

    /** 学分 */
    private Double credit;

    /** 理论学时 */
    private Integer theoryHours;

    /** 实践学时 */
    private Integer practiceHours;

    /** 总学时 */
    private Integer totalHours;

    /** 课程类型 */
    private String courseType;

    /** 课程类别 */
    private String courseCategory;

    /** 考核方式 */
    private String assessmentMethod;

    /** 建议修读学期 */
    private Integer semesterOrder;

    /** 所属方案ID */
    private Long planId;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }

    public String getCourseCode() { return courseCode; }
    public void setCourseCode(String courseCode) { this.courseCode = courseCode; }

    public String getCourseName() { return courseName; }
    public void setCourseName(String courseName) { this.courseName = courseName; }

    public String getCourseNameEn() { return courseNameEn; }
    public void setCourseNameEn(String courseNameEn) { this.courseNameEn = courseNameEn; }

    public Double getCredit() { return credit; }
    public void setCredit(Double credit) { this.credit = credit; }

    public Integer getTheoryHours() { return theoryHours; }
    public void setTheoryHours(Integer theoryHours) { this.theoryHours = theoryHours; }

    public Integer getPracticeHours() { return practiceHours; }
    public void setPracticeHours(Integer practiceHours) { this.practiceHours = practiceHours; }

    public Integer getTotalHours() { return totalHours; }
    public void setTotalHours(Integer totalHours) { this.totalHours = totalHours; }

    public String getCourseType() { return courseType; }
    public void setCourseType(String courseType) { this.courseType = courseType; }

    public String getCourseCategory() { return courseCategory; }
    public void setCourseCategory(String courseCategory) { this.courseCategory = courseCategory; }

    public String getAssessmentMethod() { return assessmentMethod; }
    public void setAssessmentMethod(String assessmentMethod) { this.assessmentMethod = assessmentMethod; }

    public Integer getSemesterOrder() { return semesterOrder; }
    public void setSemesterOrder(Integer semesterOrder) { this.semesterOrder = semesterOrder; }

    public Long getPlanId() { return planId; }
    public void setPlanId(Long planId) { this.planId = planId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
