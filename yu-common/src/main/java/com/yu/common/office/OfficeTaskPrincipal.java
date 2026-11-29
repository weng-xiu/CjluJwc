package com.yu.common.office;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.yu.common.core.domain.entity.SysRole;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;

/**
 * 异步任务的最小身份与数据权限快照。
 *
 * <p>只保留恢复业务执行所需的字段，不保存密码、token、邮箱、手机号等敏感信息。
 * 角色权限在提交时固化，避免任务排队期间用户角色变化导致执行口径漂移。</p>
 */
public class OfficeTaskPrincipal
{
    private Long userId;

    private Long deptId;

    private String userName;

    private String status;

    private String delFlag;

    private String userCategory;

    private Long identityId;

    private String teacherCode;

    private Set<String> permissions = Collections.emptySet();

    private List<RoleSnapshot> roles = Collections.emptyList();

    /** 从当前登录用户捕获快照，不复制登录会话信息。 */
    public static OfficeTaskPrincipal capture(LoginUser loginUser)
    {
        if (loginUser == null || loginUser.getUser() == null)
        {
            throw new IllegalArgumentException("异步任务必须由已登录用户提交");
        }
        SysUser user = loginUser.getUser();
        OfficeTaskPrincipal principal = new OfficeTaskPrincipal();
        principal.setUserId(loginUser.getUserId());
        principal.setDeptId(loginUser.getDeptId());
        principal.setUserName(user.getUserName());
        principal.setStatus(user.getStatus());
        principal.setDelFlag(user.getDelFlag());
        principal.setUserCategory(user.getUserCategory());
        principal.setIdentityId(user.getIdentityId());
        principal.setTeacherCode(user.getTeacherCode());
        principal.setPermissions(loginUser.getPermissions() == null
                ? Collections.emptySet() : new LinkedHashSet<>(loginUser.getPermissions()));
        if (user.getRoles() != null)
        {
            List<RoleSnapshot> snapshots = new ArrayList<>(user.getRoles().size());
            for (SysRole role : user.getRoles())
            {
                if (role != null)
                {
                    snapshots.add(RoleSnapshot.capture(role));
                }
            }
            principal.setRoles(snapshots);
        }
        return principal;
    }

    /** 还原为异步线程可用的登录主体，不包含任何会话凭据。 */
    public LoginUser toLoginUser()
    {
        SysUser user = new SysUser();
        user.setUserId(userId);
        user.setDeptId(deptId);
        user.setUserName(userName);
        user.setStatus(status);
        user.setDelFlag(delFlag);
        user.setUserCategory(userCategory);
        user.setIdentityId(identityId);
        user.setTeacherCode(teacherCode);
        List<SysRole> restoredRoles = new ArrayList<>();
        if (roles != null)
        {
            for (RoleSnapshot snapshot : roles)
            {
                if (snapshot != null)
                {
                    restoredRoles.add(snapshot.toRole());
                }
            }
        }
        user.setRoles(restoredRoles);
        Set<String> restoredPermissions = permissions == null
                ? Collections.emptySet() : new LinkedHashSet<>(permissions);
        return new LoginUser(userId, deptId, user, restoredPermissions);
    }

    public Long getUserId()
    {
        return userId;
    }

    public void setUserId(Long userId)
    {
        this.userId = userId;
    }

    public Long getDeptId()
    {
        return deptId;
    }

    public void setDeptId(Long deptId)
    {
        this.deptId = deptId;
    }

    public String getUserName()
    {
        return userName;
    }

    public void setUserName(String userName)
    {
        this.userName = userName;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public String getDelFlag()
    {
        return delFlag;
    }

    public void setDelFlag(String delFlag)
    {
        this.delFlag = delFlag;
    }

    public String getUserCategory()
    {
        return userCategory;
    }

    public void setUserCategory(String userCategory)
    {
        this.userCategory = userCategory;
    }

    public Long getIdentityId()
    {
        return identityId;
    }

    public void setIdentityId(Long identityId)
    {
        this.identityId = identityId;
    }

    public String getTeacherCode()
    {
        return teacherCode;
    }

    public void setTeacherCode(String teacherCode)
    {
        this.teacherCode = teacherCode;
    }

    public Set<String> getPermissions()
    {
        return permissions;
    }

    public void setPermissions(Set<String> permissions)
    {
        this.permissions = permissions;
    }

    public List<RoleSnapshot> getRoles()
    {
        return roles;
    }

    public void setRoles(List<RoleSnapshot> roles)
    {
        this.roles = roles;
    }

    /** 角色最小快照：数据范围与权限字符是 DataScopeAspect 的必要输入。 */
    public static class RoleSnapshot
    {
        private Long roleId;

        private String roleKey;

        private String dataScope;

        private String status;

        private Long[] deptIds;

        private Set<String> permissions = Collections.emptySet();

        public static RoleSnapshot capture(SysRole role)
        {
            RoleSnapshot snapshot = new RoleSnapshot();
            snapshot.setRoleId(role.getRoleId());
            snapshot.setRoleKey(role.getRoleKey());
            snapshot.setDataScope(role.getDataScope());
            snapshot.setStatus(role.getStatus());
            snapshot.setDeptIds(role.getDeptIds() == null ? null : role.getDeptIds().clone());
            snapshot.setPermissions(role.getPermissions() == null
                    ? Collections.emptySet() : new LinkedHashSet<>(role.getPermissions()));
            return snapshot;
        }

        public SysRole toRole()
        {
            SysRole role = new SysRole();
            role.setRoleId(roleId);
            role.setRoleKey(roleKey);
            role.setDataScope(dataScope);
            role.setStatus(status);
            role.setDeptIds(deptIds == null ? null : deptIds.clone());
            role.setPermissions(permissions == null
                    ? Collections.emptySet() : new LinkedHashSet<>(permissions));
            return role;
        }

        public Long getRoleId()
        {
            return roleId;
        }

        public void setRoleId(Long roleId)
        {
            this.roleId = roleId;
        }

        public String getRoleKey()
        {
            return roleKey;
        }

        public void setRoleKey(String roleKey)
        {
            this.roleKey = roleKey;
        }

        public String getDataScope()
        {
            return dataScope;
        }

        public void setDataScope(String dataScope)
        {
            this.dataScope = dataScope;
        }

        public String getStatus()
        {
            return status;
        }

        public void setStatus(String status)
        {
            this.status = status;
        }

        public Long[] getDeptIds()
        {
            return deptIds;
        }

        public void setDeptIds(Long[] deptIds)
        {
            this.deptIds = deptIds;
        }

        public Set<String> getPermissions()
        {
            return permissions;
        }

        public void setPermissions(Set<String> permissions)
        {
            this.permissions = permissions;
        }
    }
}
