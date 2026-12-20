package com.yu.brm.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 院系表单，只声明客户端可写字段。
 *
 * <p>刻意排除：ancestors 由 insertBrmDepartment/updateBrmDepartment 依据 parentId 查父级后
 * 重新计算，客户端可写即等于可伪造树形路径；delFlag 为服务端删除标志；
 * parentName/children 为树形展示与装配字段；
 * createBy/createTime/updateBy/updateTime/params/searchValue 来自 BaseEntity，
 * 由服务端审计与数据权限填充，params 是数据权限容器，可写即等于可篡改查询条件。</p>
 */
public class BrmDepartmentForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 院系ID（编辑时必传） */
    private Long deptId;

    /** 上级院系ID */
    private Long parentId;

    /** 院系编码 */
    @NotBlank(message = "院系编码不能为空")
    @Size(min = 0, max = 50, message = "院系编码长度不能超过50个字符")
    private String deptCode;

    /** 院系名称 */
    @NotBlank(message = "院系名称不能为空")
    @Size(min = 0, max = 100, message = "院系名称长度不能超过100个字符")
    private String deptName;

    /** 负责人 */
    private String leader;

    /** 联系电话 */
    @Size(min = 0, max = 20, message = "联系电话长度不能超过20个字符")
    private String phone;

    /** 邮箱 */
    @Size(min = 0, max = 100, message = "邮箱长度不能超过100个字符")
    private String email;

    /** 显示顺序 */
    private Integer orderNum;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getDeptId() { return deptId; }
    public void setDeptId(Long deptId) { this.deptId = deptId; }

    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }

    public String getDeptCode() { return deptCode; }
    public void setDeptCode(String deptCode) { this.deptCode = deptCode; }

    public String getDeptName() { return deptName; }
    public void setDeptName(String deptName) { this.deptName = deptName; }

    public String getLeader() { return leader; }
    public void setLeader(String leader) { this.leader = leader; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public Integer getOrderNum() { return orderNum; }
    public void setOrderNum(Integer orderNum) { this.orderNum = orderNum; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
