package com.yu.brm.controller.dto;

import java.io.Serializable;
import java.util.List;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import com.yu.brm.domain.BrmTeacherPosition;
import com.yu.brm.domain.BrmTeacherQualification;

/**
 * 教师表单，只声明客户端可写字段。
 *
 * <p>刻意排除：createBy/createTime/updateBy/updateTime/params/searchValue 来自 BaseEntity，
 * 由服务端审计与数据权限填充，params 是数据权限容器（BrmTeacherMapper.xml 里有
 * ${params.dataScope}），可写即等于可篡改查询条件。
 * 教师姓名/电话/邮箱的 @Sensitive 是响应脱敏注解，不属入参约束，故不搬。</p>
 *
 * <p>positionList/qualificationList 保留子表实体类型：insertBrmTeacher/updateBrmTeacher 会先删后批插
 * brm_teacher_position / brm_teacher_qualification，子行内容由教师表单随附提交，
 * 换成 Form 类型会让 BeanUtils.copyProperties 因类型不兼容静默丢字段、子表落库结果改变。</p>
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
    private List<BrmTeacherPosition> positionList;

    /** 授课资格信息 */
    private List<BrmTeacherQualification> qualificationList;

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

    public List<BrmTeacherPosition> getPositionList() { return positionList; }
    public void setPositionList(List<BrmTeacherPosition> positionList) { this.positionList = positionList; }

    public List<BrmTeacherQualification> getQualificationList() { return qualificationList; }
    public void setQualificationList(List<BrmTeacherQualification> qualificationList) { this.qualificationList = qualificationList; }
}
