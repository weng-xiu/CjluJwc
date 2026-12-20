package com.yu.sam.controller.dto;

import java.io.Serializable;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 学生学籍表单，只声明客户端可写字段。
 *
 * <p>审计列（createBy/createTime/updateBy/updateTime）由服务端赋值；
 * deptName/majorName/className 是门户展示用联查字段、不映射 sam_student 列，
 * 回传也落不了库，故不声明。学籍状态（0在读…5保留学籍）是业务列：
 * 管理端表单有选择项，服务仅在 updateSamStudent 里把「已毕业」当作不可改守卫读它，
 * 不会覆盖客户端提交值，故保留。</p>
 */
public class SamStudentForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 学生ID（编辑时必传） */
    private Long studentId;

    /** 学号 */
    @NotBlank(message = "学号不能为空")
    @Size(min = 0, max = 50, message = "学号长度不能超过50个字符")
    private String studentNo;

    /** 姓名 */
    @NotBlank(message = "姓名不能为空")
    @Size(min = 0, max = 100, message = "姓名长度不能超过100个字符")
    private String studentName;

    /** 性别（0男 1女） */
    private String gender;

    /** 出生日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date birthDate;

    /** 身份证号 */
    private String idCard;

    /** 专业ID（关联brm_major） */
    @NotNull(message = "专业ID不能为空")
    private Long majorId;

    /** 关联系统用户ID（关联sys_user） */
    private Long userId;

    /** 院系ID（关联brm_department） */
    @NotNull(message = "院系ID不能为空")
    private Long deptId;

    /** 班级ID（关联brm_class） */
    @NotNull(message = "班级ID不能为空")
    private Long classId;

    /** 入学年份 */
    private String enrollmentYear;

    /** 学历层次 */
    private String educationLevel;

    /** 学籍状态（0在读 1休学 2退学 3毕业 4转出 5保留学籍） */
    private String studentStatus;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public String getStudentNo() { return studentNo; }
    public void setStudentNo(String studentNo) { this.studentNo = studentNo; }

    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public Date getBirthDate() { return birthDate; }
    public void setBirthDate(Date birthDate) { this.birthDate = birthDate; }

    public String getIdCard() { return idCard; }
    public void setIdCard(String idCard) { this.idCard = idCard; }

    public Long getMajorId() { return majorId; }
    public void setMajorId(Long majorId) { this.majorId = majorId; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public Long getDeptId() { return deptId; }
    public void setDeptId(Long deptId) { this.deptId = deptId; }

    public Long getClassId() { return classId; }
    public void setClassId(Long classId) { this.classId = classId; }

    public String getEnrollmentYear() { return enrollmentYear; }
    public void setEnrollmentYear(String enrollmentYear) { this.enrollmentYear = enrollmentYear; }

    public String getEducationLevel() { return educationLevel; }
    public void setEducationLevel(String educationLevel) { this.educationLevel = educationLevel; }

    public String getStudentStatus() { return studentStatus; }
    public void setStudentStatus(String studentStatus) { this.studentStatus = studentStatus; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
