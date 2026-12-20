package com.yu.brm.controller.dto;

import java.io.Serializable;
import java.util.Date;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 教师表单，只声明客户端可写字段。
 *
 * <p>刻意排除：createBy/createTime/updateBy/updateTime/params/searchValue 来自 BaseEntity，
 * 由服务端审计与数据权限填充，params 是数据权限容器（BrmTeacherMapper.xml 里有
 * ${params.dataScope}），可写即等于可篡改查询条件。
 * 教师姓名/电话/邮箱的 @Sensitive 是响应脱敏注解，不属入参约束，故不搬。</p>
 *
 * <p>positionList/qualificationList 使用本类的嵌套 Form（PositionItem/QualificationItem），
 * 由控制器逐项映射成子表实体：insertBrmTeacher/updateBrmTeacher 会先删后批插
 * brm_teacher_position / brm_teacher_qualification，若直接接收子表实体，客户端就能顺带改写
 * 子行的 teacherId（归属）与审计列；子行 teacherId 实际由 Service 用父表 teacherId 覆盖，
 * 故嵌套 Form 不含该字段。</p>
 */
public class BrmTeacherForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 教师ID（编辑时必传） */
    private Long teacherId;

    /** 教师工号 */
    @NotBlank(message = "教师工号不能为空")
    @Size(min = 0, max = 50, message = "教师工号长度不能超过50个字符")
    private String teacherCode;

    /** 教师姓名 */
    @NotBlank(message = "教师姓名不能为空")
    @Size(min = 0, max = 50, message = "教师姓名长度不能超过50个字符")
    private String teacherName;

    /** 关联系统用户ID */
    private Long userId;

    /** 所属院系ID */
    @NotNull(message = "所属院系不能为空")
    private Long deptId;

    /** 性别 */
    private String gender;

    /** 联系电话 */
    @Size(min = 0, max = 20, message = "联系电话长度不能超过20个字符")
    private String phone;

    /** 邮箱 */
    @Size(min = 0, max = 100, message = "邮箱长度不能超过100个字符")
    private String email;

    /** 职称 */
    private String title;

    /** 学历 */
    private String education;

    /** 状态 */
    private String status;

    /** 备注 */
    private String remark;

    /** 任职信息 */
    private List<PositionItem> positionList;

    /** 授课资格信息 */
    private List<QualificationItem> qualificationList;

    public Long getTeacherId() { return teacherId; }
    public void setTeacherId(Long teacherId) { this.teacherId = teacherId; }

    public String getTeacherCode() { return teacherCode; }
    public void setTeacherCode(String teacherCode) { this.teacherCode = teacherCode; }

    public String getTeacherName() { return teacherName; }
    public void setTeacherName(String teacherName) { this.teacherName = teacherName; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public Long getDeptId() { return deptId; }
    public void setDeptId(Long deptId) { this.deptId = deptId; }

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getEducation() { return education; }
    public void setEducation(String education) { this.education = education; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public List<PositionItem> getPositionList() { return positionList; }
    public void setPositionList(List<PositionItem> positionList) { this.positionList = positionList; }

    public List<QualificationItem> getQualificationList() { return qualificationList; }
    public void setQualificationList(List<QualificationItem> qualificationList) { this.qualificationList = qualificationList; }

    /**
     * 任职行：只保留客户端录入的字段。
     * teacherId 由 Service 用父表教师ID覆盖，审计列与 params 不进本类。
     */
    public static class PositionItem implements Serializable
    {
        private static final long serialVersionUID = 1L;

        /** 任职记录ID（编辑时回传） */
        private Long posId;

        /** 任职院系ID */
        @NotNull(message = "任职院系不能为空")
        private Long deptId;

        /** 任职岗位 */
        @NotBlank(message = "任职岗位不能为空")
        @Size(min = 0, max = 100, message = "任职岗位长度不能超过100个字符")
        private String positionTitle;

        /** 任职开始日期 */
        @JsonFormat(pattern = "yyyy-MM-dd")
        private Date startDate;

        /** 任职结束日期 */
        @JsonFormat(pattern = "yyyy-MM-dd")
        private Date endDate;

        /** 是否在任（0否 1是） */
        private String isCurrent;

        /** 备注 */
        private String remark;

        public Long getPosId() { return posId; }
        public void setPosId(Long posId) { this.posId = posId; }

        public Long getDeptId() { return deptId; }
        public void setDeptId(Long deptId) { this.deptId = deptId; }

        public String getPositionTitle() { return positionTitle; }
        public void setPositionTitle(String positionTitle) { this.positionTitle = positionTitle; }

        public Date getStartDate() { return startDate; }
        public void setStartDate(Date startDate) { this.startDate = startDate; }

        public Date getEndDate() { return endDate; }
        public void setEndDate(Date endDate) { this.endDate = endDate; }

        public String getIsCurrent() { return isCurrent; }
        public void setIsCurrent(String isCurrent) { this.isCurrent = isCurrent; }

        public String getRemark() { return remark; }
        public void setRemark(String remark) { this.remark = remark; }
    }

    /**
     * 授课资格行：只保留客户端录入的字段。
     * teacherId 由 Service 用父表教师ID覆盖，审计列与 params 不进本类。
     */
    public static class QualificationItem implements Serializable
    {
        private static final long serialVersionUID = 1L;

        /** 资格记录ID（编辑时回传） */
        private Long qualId;

        /** 可授课程类别 */
        @NotBlank(message = "可授课程类别不能为空")
        @Size(min = 0, max = 100, message = "可授课程类别长度不能超过100个字符")
        private String courseCategory;

        /** 发证机构 */
        private String certifyAuthority;

        /** 取得日期 */
        @JsonFormat(pattern = "yyyy-MM-dd")
        private Date qualifyDate;

        /** 有效期至 */
        @JsonFormat(pattern = "yyyy-MM-dd")
        private Date expireDate;

        /** 状态（0正常 1停用） */
        private String status;

        /** 备注 */
        private String remark;

        public Long getQualId() { return qualId; }
        public void setQualId(Long qualId) { this.qualId = qualId; }

        public String getCourseCategory() { return courseCategory; }
        public void setCourseCategory(String courseCategory) { this.courseCategory = courseCategory; }

        public String getCertifyAuthority() { return certifyAuthority; }
        public void setCertifyAuthority(String certifyAuthority) { this.certifyAuthority = certifyAuthority; }

        public Date getQualifyDate() { return qualifyDate; }
        public void setQualifyDate(Date qualifyDate) { this.qualifyDate = qualifyDate; }

        public Date getExpireDate() { return expireDate; }
        public void setExpireDate(Date expireDate) { this.expireDate = expireDate; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public String getRemark() { return remark; }
        public void setRemark(String remark) { this.remark = remark; }
    }
}
