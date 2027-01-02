package com.yu.web.domain.dto;

import java.io.Serializable;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 角色新增/修改表单，只声明客户端可写字段。
 *
 * <p>取代原先直接绑定 {@code SysRole} 实体：审计四列与 searchValue/params 不再是入参入口；
 * delFlag、flag（用户是否具备该角色）、permissions（运行期装配的权限集合）也不再接受请求体写入，
 * 避免客户端顺带改掉删除标志或伪造权限缓存。校验规则与实体上的注解一致，
 * 角色名称/权限字符唯一性、admin 角色保护等业务校验仍由控制器与服务层执行，报文形状不变。</p>
 */
public class SysRoleForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 角色ID */
    private Long roleId;

    /** 角色名称 */
    @NotBlank(message = "角色名称不能为空")
    @Size(min = 0, max = 30, message = "角色名称长度不能超过30个字符")
    private String roleName;

    /** 角色权限 */
    @NotBlank(message = "权限字符不能为空")
    @Size(min = 0, max = 100, message = "权限字符长度不能超过100个字符")
    private String roleKey;

    /** 角色排序 */
    @NotNull(message = "显示顺序不能为空")
    private Integer roleSort;

    /** 数据范围（1：所有数据权限；2：自定义数据权限；3：本部门数据权限；4：本部门及以下数据权限；5：仅本人数据权限） */
    private String dataScope;

    /** 菜单树选择项是否关联显示 */
    private boolean menuCheckStrictly;

    /** 部门树选择项是否关联显示 */
    private boolean deptCheckStrictly;

    /** 角色状态（0正常 1停用） */
    private String status;

    /** 菜单组 */
    private Long[] menuIds;

    /** 部门组（数据权限） */
    private Long[] deptIds;

    /** 备注 */
    @Size(min = 0, max = 500, message = "备注长度不能超过500个字符")
    private String remark;

    public Long getRoleId() { return roleId; }
    public void setRoleId(Long roleId) { this.roleId = roleId; }

    public String getRoleName() { return roleName; }
    public void setRoleName(String roleName) { this.roleName = roleName; }

    public String getRoleKey() { return roleKey; }
    public void setRoleKey(String roleKey) { this.roleKey = roleKey; }

    public Integer getRoleSort() { return roleSort; }
    public void setRoleSort(Integer roleSort) { this.roleSort = roleSort; }

    public String getDataScope() { return dataScope; }
    public void setDataScope(String dataScope) { this.dataScope = dataScope; }

    public boolean isMenuCheckStrictly() { return menuCheckStrictly; }
    public void setMenuCheckStrictly(boolean menuCheckStrictly) { this.menuCheckStrictly = menuCheckStrictly; }

    public boolean isDeptCheckStrictly() { return deptCheckStrictly; }
    public void setDeptCheckStrictly(boolean deptCheckStrictly) { this.deptCheckStrictly = deptCheckStrictly; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Long[] getMenuIds() { return menuIds; }
    public void setMenuIds(Long[] menuIds) { this.menuIds = menuIds; }

    public Long[] getDeptIds() { return deptIds; }
    public void setDeptIds(Long[] deptIds) { this.deptIds = deptIds; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
