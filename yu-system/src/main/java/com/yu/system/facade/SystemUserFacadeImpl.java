package com.yu.system.facade;

import com.yu.common.core.domain.entity.SysDept;
import com.yu.common.core.domain.entity.SysRole;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.TreeSelect;
import com.yu.system.domain.SysPost;
import com.yu.system.domain.SysStudent;
import com.yu.system.domain.SysUserMfa;
import com.yu.system.domain.SysUserRole;
import com.yu.system.service.impl.AccountSyncServiceImpl;
import com.yu.system.service.impl.SysDeptServiceImpl;
import com.yu.system.service.impl.SysPostServiceImpl;
import com.yu.system.service.impl.SysRoleServiceImpl;
import com.yu.system.service.impl.SysStudentServiceImpl;
import com.yu.system.service.impl.SysUserMfaServiceImpl;
import com.yu.system.service.impl.SysUserServiceImpl;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 系统域用户与组织门面（A-2）实现：只做委托，不含业务逻辑。
 *
 * @author cjlu
 */
@Component
public class SystemUserFacadeImpl implements SystemUserFacade
{
    @Autowired
    private SysUserServiceImpl sysUserServiceImpl;

    @Autowired
    private SysDeptServiceImpl sysDeptServiceImpl;

    @Autowired
    private SysRoleServiceImpl sysRoleServiceImpl;

    @Autowired
    private SysPostServiceImpl sysPostServiceImpl;

    @Autowired
    private SysStudentServiceImpl sysStudentServiceImpl;

    @Autowired
    private SysUserMfaServiceImpl sysUserMfaServiceImpl;

    @Autowired
    private AccountSyncServiceImpl accountSyncServiceImpl;

    @Override
    public boolean checkEmailUnique(SysUser user)
    {
        return sysUserServiceImpl.checkEmailUnique(user);
    }

    @Override
    public boolean checkPhoneUnique(SysUser user)
    {
        return sysUserServiceImpl.checkPhoneUnique(user);
    }

    @Override
    public int resetUserPwd(Long userId, String password)
    {
        return sysUserServiceImpl.resetUserPwd(userId, password);
    }

    @Override
    public SysUser selectUserById(Long userId)
    {
        return sysUserServiceImpl.selectUserById(userId);
    }

    @Override
    public SysUser selectUserByUserName(String userName)
    {
        return sysUserServiceImpl.selectUserByUserName(userName);
    }

    @Override
    public SysUser selectUserByPhonenumber(String phonenumber)
    {
        return sysUserServiceImpl.selectUserByPhonenumber(phonenumber);
    }

    @Override
    public String selectUserPostGroup(String userName)
    {
        return sysUserServiceImpl.selectUserPostGroup(userName);
    }

    @Override
    public String selectUserRoleGroup(String userName)
    {
        return sysUserServiceImpl.selectUserRoleGroup(userName);
    }

    @Override
    public boolean updateUserAvatar(Long userId, String avatar)
    {
        return sysUserServiceImpl.updateUserAvatar(userId, avatar);
    }

    @Override
    public int updateUserProfile(SysUser user)
    {
        return sysUserServiceImpl.updateUserProfile(user);
    }

    @Override
    public List<SysUser> selectAllocatedList(SysUser user)
    {
        return sysUserServiceImpl.selectAllocatedList(user);
    }

    @Override
    public List<SysUser> selectUnallocatedList(SysUser user)
    {
        return sysUserServiceImpl.selectUnallocatedList(user);
    }

    @Override
    public int changeLifecycleStatus(Long userId, String newStatus)
    {
        return sysUserServiceImpl.changeLifecycleStatus(userId, newStatus);
    }

    @Override
    public void checkUserAllowed(SysUser user)
    {
        sysUserServiceImpl.checkUserAllowed(user);
    }

    @Override
    public void checkUserDataScope(Long userId)
    {
        sysUserServiceImpl.checkUserDataScope(userId);
    }

    @Override
    public boolean checkUserNameUnique(SysUser user)
    {
        return sysUserServiceImpl.checkUserNameUnique(user);
    }

    @Override
    public int deleteUserByIds(Long[] userIds)
    {
        return sysUserServiceImpl.deleteUserByIds(userIds);
    }

    @Override
    public String importUser(List<SysUser> userList, Boolean isUpdateSupport, String operName)
    {
        return sysUserServiceImpl.importUser(userList, isUpdateSupport, operName);
    }

    @Override
    public int insertUser(SysUser user)
    {
        return sysUserServiceImpl.insertUser(user);
    }

    @Override
    public void insertUserAuth(Long userId, Long[] roleIds)
    {
        sysUserServiceImpl.insertUserAuth(userId, roleIds);
    }

    @Override
    public int resetPwd(SysUser user)
    {
        return sysUserServiceImpl.resetPwd(user);
    }

    @Override
    public List<SysUser> selectUserList(SysUser user)
    {
        return sysUserServiceImpl.selectUserList(user);
    }

    @Override
    public int updateUser(SysUser user)
    {
        return sysUserServiceImpl.updateUser(user);
    }

    @Override
    public int updateUserStatus(SysUser user)
    {
        return sysUserServiceImpl.updateUserStatus(user);
    }

    @Override
    public void checkDeptDataScope(Long deptId)
    {
        sysDeptServiceImpl.checkDeptDataScope(deptId);
    }

    @Override
    public boolean checkDeptExistUser(Long deptId)
    {
        return sysDeptServiceImpl.checkDeptExistUser(deptId);
    }

    @Override
    public boolean checkDeptNameUnique(SysDept dept)
    {
        return sysDeptServiceImpl.checkDeptNameUnique(dept);
    }

    @Override
    public int deleteDeptById(Long deptId)
    {
        return sysDeptServiceImpl.deleteDeptById(deptId);
    }

    @Override
    public boolean hasChildByDeptId(Long deptId)
    {
        return sysDeptServiceImpl.hasChildByDeptId(deptId);
    }

    @Override
    public int insertDept(SysDept dept)
    {
        return sysDeptServiceImpl.insertDept(dept);
    }

    @Override
    public SysDept selectDeptById(Long deptId)
    {
        return sysDeptServiceImpl.selectDeptById(deptId);
    }

    @Override
    public List<SysDept> selectDeptList(SysDept dept)
    {
        return sysDeptServiceImpl.selectDeptList(dept);
    }

    @Override
    public int selectNormalChildrenDeptById(Long deptId)
    {
        return sysDeptServiceImpl.selectNormalChildrenDeptById(deptId);
    }

    @Override
    public int updateDept(SysDept dept)
    {
        return sysDeptServiceImpl.updateDept(dept);
    }

    @Override
    public void updateDeptSort(String[] deptIds, String[] orderNums)
    {
        sysDeptServiceImpl.updateDeptSort(deptIds, orderNums);
    }

    @Override
    public List<Long> selectDeptListByRoleId(Long roleId)
    {
        return sysDeptServiceImpl.selectDeptListByRoleId(roleId);
    }

    @Override
    public List<TreeSelect> selectDeptTreeList(SysDept dept)
    {
        return sysDeptServiceImpl.selectDeptTreeList(dept);
    }

    @Override
    public int authDataScope(SysRole role)
    {
        return sysRoleServiceImpl.authDataScope(role);
    }

    @Override
    public void checkRoleAllowed(SysRole role)
    {
        sysRoleServiceImpl.checkRoleAllowed(role);
    }

    @Override
    public void checkRoleDataScope(Long... roleIds)
    {
        sysRoleServiceImpl.checkRoleDataScope(roleIds);
    }

    @Override
    public boolean checkRoleKeyUnique(SysRole role)
    {
        return sysRoleServiceImpl.checkRoleKeyUnique(role);
    }

    @Override
    public boolean checkRoleNameUnique(SysRole role)
    {
        return sysRoleServiceImpl.checkRoleNameUnique(role);
    }

    @Override
    public int deleteAuthUser(SysUserRole userRole)
    {
        return sysRoleServiceImpl.deleteAuthUser(userRole);
    }

    @Override
    public int deleteAuthUsers(Long roleId, Long[] userIds)
    {
        return sysRoleServiceImpl.deleteAuthUsers(roleId, userIds);
    }

    @Override
    public int deleteRoleByIds(Long[] roleIds)
    {
        return sysRoleServiceImpl.deleteRoleByIds(roleIds);
    }

    @Override
    public int insertAuthUsers(Long roleId, Long[] userIds)
    {
        return sysRoleServiceImpl.insertAuthUsers(roleId, userIds);
    }

    @Override
    public int insertRole(SysRole role)
    {
        return sysRoleServiceImpl.insertRole(role);
    }

    @Override
    public List<SysRole> selectRoleAll()
    {
        return sysRoleServiceImpl.selectRoleAll();
    }

    @Override
    public SysRole selectRoleById(Long roleId)
    {
        return sysRoleServiceImpl.selectRoleById(roleId);
    }

    @Override
    public List<SysRole> selectRoleList(SysRole role)
    {
        return sysRoleServiceImpl.selectRoleList(role);
    }

    @Override
    public int updateRole(SysRole role)
    {
        return sysRoleServiceImpl.updateRole(role);
    }

    @Override
    public int updateRoleStatus(SysRole role)
    {
        return sysRoleServiceImpl.updateRoleStatus(role);
    }

    @Override
    public List<SysRole> selectRolesByUserId(Long userId)
    {
        return sysRoleServiceImpl.selectRolesByUserId(userId);
    }

    @Override
    public boolean checkPostCodeUnique(SysPost post)
    {
        return sysPostServiceImpl.checkPostCodeUnique(post);
    }

    @Override
    public boolean checkPostNameUnique(SysPost post)
    {
        return sysPostServiceImpl.checkPostNameUnique(post);
    }

    @Override
    public int deletePostByIds(Long[] postIds)
    {
        return sysPostServiceImpl.deletePostByIds(postIds);
    }

    @Override
    public int insertPost(SysPost post)
    {
        return sysPostServiceImpl.insertPost(post);
    }

    @Override
    public List<SysPost> selectPostAll()
    {
        return sysPostServiceImpl.selectPostAll();
    }

    @Override
    public SysPost selectPostById(Long postId)
    {
        return sysPostServiceImpl.selectPostById(postId);
    }

    @Override
    public List<SysPost> selectPostList(SysPost post)
    {
        return sysPostServiceImpl.selectPostList(post);
    }

    @Override
    public int updatePost(SysPost post)
    {
        return sysPostServiceImpl.updatePost(post);
    }

    @Override
    public List<Long> selectPostListByUserId(Long userId)
    {
        return sysPostServiceImpl.selectPostListByUserId(userId);
    }

    @Override
    public int changeStudentStatus(Long studentId, String newStatus, String remark)
    {
        return sysStudentServiceImpl.changeStudentStatus(studentId, newStatus, remark);
    }

    @Override
    public boolean checkStudentCodeUnique(SysStudent student)
    {
        return sysStudentServiceImpl.checkStudentCodeUnique(student);
    }

    @Override
    public int deleteStudentByIds(Long[] studentIds)
    {
        return sysStudentServiceImpl.deleteStudentByIds(studentIds);
    }

    @Override
    public int insertStudent(SysStudent student)
    {
        return sysStudentServiceImpl.insertStudent(student);
    }

    @Override
    public SysStudent selectStudentById(Long studentId)
    {
        return sysStudentServiceImpl.selectStudentById(studentId);
    }

    @Override
    public List<SysStudent> selectStudentList(SysStudent student)
    {
        return sysStudentServiceImpl.selectStudentList(student);
    }

    @Override
    public int updateStudent(SysStudent student)
    {
        return sysStudentServiceImpl.updateStudent(student);
    }

    @Override
    public boolean confirmBind(Long userId, String code)
    {
        return sysUserMfaServiceImpl.confirmBind(userId, code);
    }

    @Override
    public SysUserMfa getByUserId(Long userId)
    {
        return sysUserMfaServiceImpl.getByUserId(userId);
    }

    @Override
    public String startBind(Long userId)
    {
        return sysUserMfaServiceImpl.startBind(userId);
    }

    @Override
    public boolean unbind(Long userId, String code)
    {
        return sysUserMfaServiceImpl.unbind(userId, code);
    }

    @Override
    public Map<String, Integer> syncStudentAccounts(Long classId)
    {
        return accountSyncServiceImpl.syncStudentAccounts(classId);
    }

    @Override
    public Map<String, Integer> syncTeacherAccounts(Long deptId)
    {
        return accountSyncServiceImpl.syncTeacherAccounts(deptId);
    }
}
