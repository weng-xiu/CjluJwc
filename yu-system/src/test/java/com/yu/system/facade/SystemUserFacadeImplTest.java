package com.yu.system.facade;

import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.system.service.impl.SysUserServiceImpl;
import com.yu.system.service.impl.SysDeptServiceImpl;
import com.yu.system.service.impl.SysRoleServiceImpl;
import com.yu.system.service.impl.SysPostServiceImpl;
import com.yu.system.service.impl.SysStudentServiceImpl;
import com.yu.system.service.impl.SysUserMfaServiceImpl;
import com.yu.system.service.impl.AccountSyncServiceImpl;

/**
 * 系统域用户与组织门面（A-2）：只验证逐方法原样委托。
 *
 * @author cjlu
 */
@ExtendWith(MockitoExtension.class)
class SystemUserFacadeImplTest
{
    @Mock
    private SysUserServiceImpl sysUserServiceImpl;

    @Mock
    private SysDeptServiceImpl sysDeptServiceImpl;

    @Mock
    private SysRoleServiceImpl sysRoleServiceImpl;

    @Mock
    private SysPostServiceImpl sysPostServiceImpl;

    @Mock
    private SysStudentServiceImpl sysStudentServiceImpl;

    @Mock
    private SysUserMfaServiceImpl sysUserMfaServiceImpl;

    @Mock
    private AccountSyncServiceImpl accountSyncServiceImpl;

    @InjectMocks
    private SystemUserFacadeImpl facade;

    @Test
    @DisplayName("SysUserServiceImpl 方法原样委托")
    void delegates_SysUserServiceImpl()
    {
        facade.checkEmailUnique(null);
        verify(sysUserServiceImpl).checkEmailUnique(null);

        facade.checkPhoneUnique(null);
        verify(sysUserServiceImpl).checkPhoneUnique(null);

        facade.resetUserPwd(0L, null);
        verify(sysUserServiceImpl).resetUserPwd(0L, null);

        facade.selectUserById(0L);
        verify(sysUserServiceImpl).selectUserById(0L);

        facade.selectUserByUserName(null);
        verify(sysUserServiceImpl).selectUserByUserName(null);
        facade.selectUserByPhonenumber("13800138000");
        verify(sysUserServiceImpl).selectUserByPhonenumber("13800138000");

        facade.selectUserPostGroup(null);
        verify(sysUserServiceImpl).selectUserPostGroup(null);

        facade.selectUserRoleGroup(null);
        verify(sysUserServiceImpl).selectUserRoleGroup(null);

        facade.updateUserAvatar(0L, null);
        verify(sysUserServiceImpl).updateUserAvatar(0L, null);

        facade.updateUserProfile(null);
        verify(sysUserServiceImpl).updateUserProfile(null);

        facade.selectAllocatedList(null);
        verify(sysUserServiceImpl).selectAllocatedList(null);

        facade.selectUnallocatedList(null);
        verify(sysUserServiceImpl).selectUnallocatedList(null);

        facade.changeLifecycleStatus(0L, null);
        verify(sysUserServiceImpl).changeLifecycleStatus(0L, null);

        facade.checkUserAllowed(null);
        verify(sysUserServiceImpl).checkUserAllowed(null);

        facade.checkUserDataScope(0L);
        verify(sysUserServiceImpl).checkUserDataScope(0L);

        facade.checkUserNameUnique(null);
        verify(sysUserServiceImpl).checkUserNameUnique(null);

        facade.deleteUserByIds((Long[]) null);
        verify(sysUserServiceImpl).deleteUserByIds((Long[]) null);

        facade.importUser(null, false, null);
        verify(sysUserServiceImpl).importUser(null, false, null);

        facade.insertUser(null);
        verify(sysUserServiceImpl).insertUser(null);

        facade.insertUserAuth(0L, (Long[]) null);
        verify(sysUserServiceImpl).insertUserAuth(0L, (Long[]) null);

        facade.resetPwd(null);
        verify(sysUserServiceImpl).resetPwd(null);

        facade.selectUserList(null);
        verify(sysUserServiceImpl).selectUserList(null);

        facade.updateUser(null);
        verify(sysUserServiceImpl).updateUser(null);

        facade.updateUserStatus(null);
        verify(sysUserServiceImpl).updateUserStatus(null);
    }

    @Test
    @DisplayName("SysDeptServiceImpl 方法原样委托")
    void delegates_SysDeptServiceImpl()
    {
        facade.checkDeptDataScope(0L);
        verify(sysDeptServiceImpl).checkDeptDataScope(0L);

        facade.checkDeptExistUser(0L);
        verify(sysDeptServiceImpl).checkDeptExistUser(0L);

        facade.checkDeptNameUnique(null);
        verify(sysDeptServiceImpl).checkDeptNameUnique(null);

        facade.deleteDeptById(0L);
        verify(sysDeptServiceImpl).deleteDeptById(0L);

        facade.hasChildByDeptId(0L);
        verify(sysDeptServiceImpl).hasChildByDeptId(0L);

        facade.insertDept(null);
        verify(sysDeptServiceImpl).insertDept(null);

        facade.selectDeptById(0L);
        verify(sysDeptServiceImpl).selectDeptById(0L);

        facade.selectDeptList(null);
        verify(sysDeptServiceImpl).selectDeptList(null);

        facade.selectNormalChildrenDeptById(0L);
        verify(sysDeptServiceImpl).selectNormalChildrenDeptById(0L);

        facade.updateDept(null);
        verify(sysDeptServiceImpl).updateDept(null);

        facade.updateDeptSort((String[]) null, (String[]) null);
        verify(sysDeptServiceImpl).updateDeptSort((String[]) null, (String[]) null);

        facade.selectDeptListByRoleId(0L);
        verify(sysDeptServiceImpl).selectDeptListByRoleId(0L);

        facade.selectDeptTreeList(null);
        verify(sysDeptServiceImpl).selectDeptTreeList(null);
    }

    @Test
    @DisplayName("SysRoleServiceImpl 方法原样委托")
    void delegates_SysRoleServiceImpl()
    {
        facade.authDataScope(null);
        verify(sysRoleServiceImpl).authDataScope(null);

        facade.checkRoleAllowed(null);
        verify(sysRoleServiceImpl).checkRoleAllowed(null);

        facade.checkRoleDataScope((Long[]) null);
        verify(sysRoleServiceImpl).checkRoleDataScope((Long[]) null);

        facade.checkRoleKeyUnique(null);
        verify(sysRoleServiceImpl).checkRoleKeyUnique(null);

        facade.checkRoleNameUnique(null);
        verify(sysRoleServiceImpl).checkRoleNameUnique(null);

        facade.deleteAuthUser(null);
        verify(sysRoleServiceImpl).deleteAuthUser(null);

        facade.deleteAuthUsers(0L, (Long[]) null);
        verify(sysRoleServiceImpl).deleteAuthUsers(0L, (Long[]) null);

        facade.deleteRoleByIds((Long[]) null);
        verify(sysRoleServiceImpl).deleteRoleByIds((Long[]) null);

        facade.insertAuthUsers(0L, (Long[]) null);
        verify(sysRoleServiceImpl).insertAuthUsers(0L, (Long[]) null);

        facade.insertRole(null);
        verify(sysRoleServiceImpl).insertRole(null);

        facade.selectRoleAll();
        verify(sysRoleServiceImpl).selectRoleAll();

        facade.selectRoleById(0L);
        verify(sysRoleServiceImpl).selectRoleById(0L);

        facade.selectRoleList(null);
        verify(sysRoleServiceImpl).selectRoleList(null);

        facade.updateRole(null);
        verify(sysRoleServiceImpl).updateRole(null);

        facade.updateRoleStatus(null);
        verify(sysRoleServiceImpl).updateRoleStatus(null);

        facade.selectRolesByUserId(0L);
        verify(sysRoleServiceImpl).selectRolesByUserId(0L);
    }

    @Test
    @DisplayName("SysPostServiceImpl 方法原样委托")
    void delegates_SysPostServiceImpl()
    {
        facade.checkPostCodeUnique(null);
        verify(sysPostServiceImpl).checkPostCodeUnique(null);

        facade.checkPostNameUnique(null);
        verify(sysPostServiceImpl).checkPostNameUnique(null);

        facade.deletePostByIds((Long[]) null);
        verify(sysPostServiceImpl).deletePostByIds((Long[]) null);

        facade.insertPost(null);
        verify(sysPostServiceImpl).insertPost(null);

        facade.selectPostAll();
        verify(sysPostServiceImpl).selectPostAll();

        facade.selectPostById(0L);
        verify(sysPostServiceImpl).selectPostById(0L);

        facade.selectPostList(null);
        verify(sysPostServiceImpl).selectPostList(null);

        facade.updatePost(null);
        verify(sysPostServiceImpl).updatePost(null);

        facade.selectPostListByUserId(0L);
        verify(sysPostServiceImpl).selectPostListByUserId(0L);
    }

    @Test
    @DisplayName("SysStudentServiceImpl 方法原样委托")
    void delegates_SysStudentServiceImpl()
    {
        facade.changeStudentStatus(0L, null, null);
        verify(sysStudentServiceImpl).changeStudentStatus(0L, null, null);

        facade.checkStudentCodeUnique(null);
        verify(sysStudentServiceImpl).checkStudentCodeUnique(null);

        facade.deleteStudentByIds((Long[]) null);
        verify(sysStudentServiceImpl).deleteStudentByIds((Long[]) null);

        facade.insertStudent(null);
        verify(sysStudentServiceImpl).insertStudent(null);

        facade.selectStudentById(0L);
        verify(sysStudentServiceImpl).selectStudentById(0L);

        facade.selectStudentList(null);
        verify(sysStudentServiceImpl).selectStudentList(null);

        facade.updateStudent(null);
        verify(sysStudentServiceImpl).updateStudent(null);
    }

    @Test
    @DisplayName("SysUserMfaServiceImpl 方法原样委托")
    void delegates_SysUserMfaServiceImpl()
    {
        facade.confirmBind(0L, null);
        verify(sysUserMfaServiceImpl).confirmBind(0L, null);

        facade.getByUserId(0L);
        verify(sysUserMfaServiceImpl).getByUserId(0L);

        facade.startBind(0L);
        verify(sysUserMfaServiceImpl).startBind(0L);

        facade.unbind(0L, null);
        verify(sysUserMfaServiceImpl).unbind(0L, null);
    }

    @Test
    @DisplayName("AccountSyncServiceImpl 方法原样委托")
    void delegates_AccountSyncServiceImpl()
    {
        facade.syncStudentAccounts(0L);
        verify(accountSyncServiceImpl).syncStudentAccounts(0L);

        facade.syncTeacherAccounts(0L);
        verify(accountSyncServiceImpl).syncTeacherAccounts(0L);
    }
}
