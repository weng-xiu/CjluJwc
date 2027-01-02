package com.yu.web.domain.dto;

import java.io.Serializable;
import java.util.Date;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.yu.common.xss.Xss;

/**
 * 用户新增/修改表单，只声明客户端可写字段。
 *
 * <p>取代原先直接绑定 {@code SysUser} 实体：审计四列与 searchValue/params 不再是入参入口；
 * delFlag（删除标志）、loginIp/loginDate/pwdUpdateDate（登录与改密痕迹）、roles/dept（装配对象）
 * 也不再接受请求体写入——原先客户端可随新增/修改请求体把 delFlag 改成 2 或伪造登录痕迹。
 * 账号是否超管、唯一性、数据范围、教师工号等业务校验仍由控制器与服务层执行，
 * 密码仍由控制器加密后落库，报文形状不变。</p>
 */
public class SysUserForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 用户ID */
    private Long userId;

    /** 部门ID */
    private Long deptId;

    /** 用户账号 */
    @Xss(message = "用户账号不能包含脚本字符")
    @NotBlank(message = "用户账号不能为空")
    @Size(min = 0, max = 30, message = "用户账号长度不能超过30个字符")
    private String userName;

    /** 用户昵称 */
    @Xss(message = "用户昵称不能包含脚本字符")
    @Size(min = 0, max = 30, message = "用户昵称长度不能超过30个字符")
    private String nickName;

    /** 用户邮箱 */
    @Email(message = "邮箱格式不正确")
    @Size(min = 0, max = 50, message = "邮箱长度不能超过50个字符")
    private String email;

    /** 手机号码 */
    @Size(min = 0, max = 11, message = "手机号码长度不能超过11个字符")
    private String phonenumber;

    /** 用户性别 */
    private String sex;

    /** 用户头像 */
    private String avatar;

    /** 密码（新增时由控制器加密后落库） */
    private String password;

    /** 账号状态（0正常 1停用） */
    private String status;

    /** 角色组 */
    private Long[] roleIds;

    /** 岗位组 */
    private Long[] postIds;

    /** 角色ID */
    private Long roleId;

    /** 用户类别(student/teacher/admin/secretary) */
    private String userCategory;

    /** 关联业务身份ID */
    private Long identityId;

    /** 生命周期状态 */
    private String accountStatus;

    /** 入学/入职日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date enrollmentDate;

    /** 毕业/离职日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date graduationDate;

    /** 教师工号（关联brm_teacher） */
    private String teacherCode;

    /** 职称（关联brm_teacher） */
    private String title;

    /** 学历（关联brm_teacher） */
    private String education;

    /** 备注 */
    @Size(min = 0, max = 500, message = "备注长度不能超过500个字符")
    private String remark;

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public Long getDeptId() { return deptId; }
    public void setDeptId(Long deptId) { this.deptId = deptId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getNickName() { return nickName; }
    public void setNickName(String nickName) { this.nickName = nickName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhonenumber() { return phonenumber; }
    public void setPhonenumber(String phonenumber) { this.phonenumber = phonenumber; }

    public String getSex() { return sex; }
    public void setSex(String sex) { this.sex = sex; }

    public String getAvatar() { return avatar; }
    public void setAvatar(String avatar) { this.avatar = avatar; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Long[] getRoleIds() { return roleIds; }
    public void setRoleIds(Long[] roleIds) { this.roleIds = roleIds; }

    public Long[] getPostIds() { return postIds; }
    public void setPostIds(Long[] postIds) { this.postIds = postIds; }

    public Long getRoleId() { return roleId; }
    public void setRoleId(Long roleId) { this.roleId = roleId; }

    public String getUserCategory() { return userCategory; }
    public void setUserCategory(String userCategory) { this.userCategory = userCategory; }

    public Long getIdentityId() { return identityId; }
    public void setIdentityId(Long identityId) { this.identityId = identityId; }

    public String getAccountStatus() { return accountStatus; }
    public void setAccountStatus(String accountStatus) { this.accountStatus = accountStatus; }

    public Date getEnrollmentDate() { return enrollmentDate; }
    public void setEnrollmentDate(Date enrollmentDate) { this.enrollmentDate = enrollmentDate; }

    public Date getGraduationDate() { return graduationDate; }
    public void setGraduationDate(Date graduationDate) { this.graduationDate = graduationDate; }

    public String getTeacherCode() { return teacherCode; }
    public void setTeacherCode(String teacherCode) { this.teacherCode = teacherCode; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getEducation() { return education; }
    public void setEducation(String education) { this.education = education; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
