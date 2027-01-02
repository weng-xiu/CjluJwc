package com.yu.web.domain.dto;

import java.io.Serializable;

import jakarta.validation.constraints.Size;

/**
 * 学生新增/修改表单，只声明客户端可写字段。
 *
 * <p>取代原先直接绑定 {@code SysStudent} 实体：审计四列与 searchValue/params 不再是入参入口；
 * userName/nickName/className/majorName/deptName 是查询展示用的非持久化字段，
 * 不参与写库，也不再接受请求体写入。实体本身没有校验注解，这里只对备注补长度上限，
 * 其余业务校验（学号唯一）仍在服务层，报文形状不变。</p>
 */
public class SysStudentForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 学生ID */
    private Long studentId;

    /** 关联用户ID */
    private Long userId;

    /** 学号 */
    private String studentCode;

    /** 班级ID */
    private Long classId;

    /** 专业ID */
    private Long majorId;

    /** 院系ID */
    private Long deptId;

    /** 年级 */
    private String grade;

    /** 入学年份 */
    private Integer enrollmentYear;

    /** 学历层次(undergraduate/master/doctor) */
    private String educationLevel;

    /** 学籍状态 */
    private String studentStatus;

    /** 备注 */
    @Size(min = 0, max = 500, message = "备注长度不能超过500个字符")
    private String remark;

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getStudentCode() { return studentCode; }
    public void setStudentCode(String studentCode) { this.studentCode = studentCode; }

    public Long getClassId() { return classId; }
    public void setClassId(Long classId) { this.classId = classId; }

    public Long getMajorId() { return majorId; }
    public void setMajorId(Long majorId) { this.majorId = majorId; }

    public Long getDeptId() { return deptId; }
    public void setDeptId(Long deptId) { this.deptId = deptId; }

    public String getGrade() { return grade; }
    public void setGrade(String grade) { this.grade = grade; }

    public Integer getEnrollmentYear() { return enrollmentYear; }
    public void setEnrollmentYear(Integer enrollmentYear) { this.enrollmentYear = enrollmentYear; }

    public String getEducationLevel() { return educationLevel; }
    public void setEducationLevel(String educationLevel) { this.educationLevel = educationLevel; }

    public String getStudentStatus() { return studentStatus; }
    public void setStudentStatus(String studentStatus) { this.studentStatus = studentStatus; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
