package com.yu.brm.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 班级表单，只声明客户端可写字段。
 *
 * <p>刻意排除：majorName/deptName 为 brm_major/brm_department 联表查询时装配的展示字段，
 * insertBrmClass/updateBrmClass 不写它们；
 * createBy/createTime/updateBy/updateTime/params/searchValue 来自 BaseEntity，
 * 由服务端审计与数据权限填充，params 是数据权限容器（BrmClassMapper.xml 里有
 * ${params.dataScope}），可写即等于可篡改查询条件。</p>
 */
public class BrmClassForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 班级ID（编辑时必传） */
    private Long classId;

    /** 班级编码 */
    @NotBlank(message = "班级编码不能为空")
    @Size(min = 0, max = 50, message = "班级编码长度不能超过50个字符")
    private String classCode;

    /** 班级名称 */
    @NotBlank(message = "班级名称不能为空")
    @Size(min = 0, max = 100, message = "班级名称长度不能超过100个字符")
    private String className;

    /** 所属专业ID */
    @NotNull(message = "所属专业不能为空")
    private Long majorId;

    /** 年级 */
    private String grade;

    /** 学生人数 */
    private Integer studentCount;

    /** 状态 */
    private String status;

    /** 备注 */
    private String remark;

    public Long getClassId() { return classId; }
    public void setClassId(Long classId) { this.classId = classId; }

    public String getClassCode() { return classCode; }
    public void setClassCode(String classCode) { this.classCode = classCode; }

    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }

    public Long getMajorId() { return majorId; }
    public void setMajorId(Long majorId) { this.majorId = majorId; }

    public String getGrade() { return grade; }
    public void setGrade(String grade) { this.grade = grade; }

    public Integer getStudentCount() { return studentCount; }
    public void setStudentCount(Integer studentCount) { this.studentCount = studentCount; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
