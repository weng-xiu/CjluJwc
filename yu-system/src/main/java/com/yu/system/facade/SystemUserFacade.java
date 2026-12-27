package com.yu.system.facade;

import com.yu.common.core.domain.entity.SysDept;
import com.yu.common.core.domain.entity.SysRole;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.TreeSelect;
import com.yu.system.domain.SysPost;
import com.yu.system.domain.SysStudent;
import com.yu.system.domain.SysUserMfa;
import com.yu.system.domain.SysUserRole;
import java.util.List;
import java.util.Map;

/**
 * 系统域用户与组织门面（A-2）。
 *
 * <p>管理端只通过本门面使用用户、部门、角色、岗位、学生、MFA 与账号同步能力，不再直接依赖 system 服务实现。</p>
 *
 * @author cjlu
 */
public interface SystemUserFacade
{
    /** 委托 {@code SysUserServiceImpl#checkEmailUnique}。 */
    boolean checkEmailUnique(SysUser user);

    /** 委托 {@code SysUserServiceImpl#checkPhoneUnique}。 */
    boolean checkPhoneUnique(SysUser user);

    /** 委托 {@code SysUserServiceImpl#resetUserPwd}。 */
    int resetUserPwd(Long userId, String password);

    /** 委托 {@code SysUserServiceImpl#selectUserById}。 */
    SysUser selectUserById(Long userId);

    /** 委托 {@code SysUserServiceImpl#selectUserByUserName}。 */
    SysUser selectUserByUserName(String userName);

    /** 委托 {@code SysUserServiceImpl#selectUserByPhonenumber}。 */
    SysUser selectUserByPhonenumber(String phonenumber);

    /** 委托 {@code SysUserServiceImpl#selectUserPostGroup}。 */
    String selectUserPostGroup(String userName);

    /** 委托 {@code SysUserServiceImpl#selectUserRoleGroup}。 */
    String selectUserRoleGroup(String userName);

    /** 委托 {@code SysUserServiceImpl#updateUserAvatar}。 */
    boolean updateUserAvatar(Long userId, String avatar);

    /** 委托 {@code SysUserServiceImpl#updateUserProfile}。 */
    int updateUserProfile(SysUser user);

    /** 委托 {@code SysUserServiceImpl#selectAllocatedList}。 */
    List<SysUser> selectAllocatedList(SysUser user);

    /** 委托 {@code SysUserServiceImpl#selectUnallocatedList}。 */
    List<SysUser> selectUnallocatedList(SysUser user);

    /** 委托 {@code SysUserServiceImpl#changeLifecycleStatus}。 */
    int changeLifecycleStatus(Long userId, String newStatus);

    /** 委托 {@code SysUserServiceImpl#checkUserAllowed}。 */
    void checkUserAllowed(SysUser user);

    /** 委托 {@code SysUserServiceImpl#checkUserDataScope}。 */
    void checkUserDataScope(Long userId);

    /** 委托 {@code SysUserServiceImpl#checkUserNameUnique}。 */
    boolean checkUserNameUnique(SysUser user);

    /** 委托 {@code SysUserServiceImpl#deleteUserByIds}。 */
    int deleteUserByIds(Long[] userIds);

    /** 委托 {@code SysUserServiceImpl#importUser}。 */
    String importUser(List<SysUser> userList, Boolean isUpdateSupport, String operName);

    /** 委托 {@code SysUserServiceImpl#insertUser}。 */
    int insertUser(SysUser user);

    /** 委托 {@code SysUserServiceImpl#insertUserAuth}。 */
    void insertUserAuth(Long userId, Long[] roleIds);

    /** 委托 {@code SysUserServiceImpl#resetPwd}。 */
    int resetPwd(SysUser user);

    /** 委托 {@code SysUserServiceImpl#selectUserList}。 */
    List<SysUser> selectUserList(SysUser user);

    /** 委托 {@code SysUserServiceImpl#updateUser}。 */
    int updateUser(SysUser user);

    /** 委托 {@code SysUserServiceImpl#updateUserStatus}。 */
    int updateUserStatus(SysUser user);

    /** 委托 {@code SysDeptServiceImpl#checkDeptDataScope}。 */
    void checkDeptDataScope(Long deptId);

    /** 委托 {@code SysDeptServiceImpl#checkDeptExistUser}。 */
    boolean checkDeptExistUser(Long deptId);

    /** 委托 {@code SysDeptServiceImpl#checkDeptNameUnique}。 */
    boolean checkDeptNameUnique(SysDept dept);

    /** 委托 {@code SysDeptServiceImpl#deleteDeptById}。 */
    int deleteDeptById(Long deptId);

    /** 委托 {@code SysDeptServiceImpl#hasChildByDeptId}。 */
    boolean hasChildByDeptId(Long deptId);

    /** 委托 {@code SysDeptServiceImpl#insertDept}。 */
    int insertDept(SysDept dept);

    /** 委托 {@code SysDeptServiceImpl#selectDeptById}。 */
    SysDept selectDeptById(Long deptId);

    /** 委托 {@code SysDeptServiceImpl#selectDeptList}。 */
    List<SysDept> selectDeptList(SysDept dept);

    /** 委托 {@code SysDeptServiceImpl#selectNormalChildrenDeptById}。 */
    int selectNormalChildrenDeptById(Long deptId);

    /** 委托 {@code SysDeptServiceImpl#updateDept}。 */
    int updateDept(SysDept dept);

    /** 委托 {@code SysDeptServiceImpl#updateDeptSort}。 */
    void updateDeptSort(String[] deptIds, String[] orderNums);

    /** 委托 {@code SysDeptServiceImpl#selectDeptListByRoleId}。 */
    List<Long> selectDeptListByRoleId(Long roleId);

    /** 委托 {@code SysDeptServiceImpl#selectDeptTreeList}。 */
    List<TreeSelect> selectDeptTreeList(SysDept dept);

    /** 委托 {@code SysRoleServiceImpl#authDataScope}。 */
    int authDataScope(SysRole role);

    /** 委托 {@code SysRoleServiceImpl#checkRoleAllowed}。 */
    void checkRoleAllowed(SysRole role);

    /** 委托 {@code SysRoleServiceImpl#checkRoleDataScope}。 */
    void checkRoleDataScope(Long... roleIds);

    /** 委托 {@code SysRoleServiceImpl#checkRoleKeyUnique}。 */
    boolean checkRoleKeyUnique(SysRole role);

    /** 委托 {@code SysRoleServiceImpl#checkRoleNameUnique}。 */
    boolean checkRoleNameUnique(SysRole role);

    /** 委托 {@code SysRoleServiceImpl#deleteAuthUser}。 */
    int deleteAuthUser(SysUserRole userRole);

    /** 委托 {@code SysRoleServiceImpl#deleteAuthUsers}。 */
    int deleteAuthUsers(Long roleId, Long[] userIds);

    /** 委托 {@code SysRoleServiceImpl#deleteRoleByIds}。 */
    int deleteRoleByIds(Long[] roleIds);

    /** 委托 {@code SysRoleServiceImpl#insertAuthUsers}。 */
    int insertAuthUsers(Long roleId, Long[] userIds);

    /** 委托 {@code SysRoleServiceImpl#insertRole}。 */
    int insertRole(SysRole role);

    /** 委托 {@code SysRoleServiceImpl#selectRoleAll}。 */
    List<SysRole> selectRoleAll();

    /** 委托 {@code SysRoleServiceImpl#selectRoleById}。 */
    SysRole selectRoleById(Long roleId);

    /** 委托 {@code SysRoleServiceImpl#selectRoleList}。 */
    List<SysRole> selectRoleList(SysRole role);

    /** 委托 {@code SysRoleServiceImpl#updateRole}。 */
    int updateRole(SysRole role);

    /** 委托 {@code SysRoleServiceImpl#updateRoleStatus}。 */
    int updateRoleStatus(SysRole role);

    /** 委托 {@code SysRoleServiceImpl#selectRolesByUserId}。 */
    List<SysRole> selectRolesByUserId(Long userId);

    /** 委托 {@code SysPostServiceImpl#checkPostCodeUnique}。 */
    boolean checkPostCodeUnique(SysPost post);

    /** 委托 {@code SysPostServiceImpl#checkPostNameUnique}。 */
    boolean checkPostNameUnique(SysPost post);

    /** 委托 {@code SysPostServiceImpl#deletePostByIds}。 */
    int deletePostByIds(Long[] postIds);

    /** 委托 {@code SysPostServiceImpl#insertPost}。 */
    int insertPost(SysPost post);

    /** 委托 {@code SysPostServiceImpl#selectPostAll}。 */
    List<SysPost> selectPostAll();

    /** 委托 {@code SysPostServiceImpl#selectPostById}。 */
    SysPost selectPostById(Long postId);

    /** 委托 {@code SysPostServiceImpl#selectPostList}。 */
    List<SysPost> selectPostList(SysPost post);

    /** 委托 {@code SysPostServiceImpl#updatePost}。 */
    int updatePost(SysPost post);

    /** 委托 {@code SysPostServiceImpl#selectPostListByUserId}。 */
    List<Long> selectPostListByUserId(Long userId);

    /** 委托 {@code SysStudentServiceImpl#changeStudentStatus}。 */
    int changeStudentStatus(Long studentId, String newStatus, String remark);

    /** 委托 {@code SysStudentServiceImpl#checkStudentCodeUnique}。 */
    boolean checkStudentCodeUnique(SysStudent student);

    /** 委托 {@code SysStudentServiceImpl#deleteStudentByIds}。 */
    int deleteStudentByIds(Long[] studentIds);

    /** 委托 {@code SysStudentServiceImpl#insertStudent}。 */
    int insertStudent(SysStudent student);

    /** 委托 {@code SysStudentServiceImpl#selectStudentById}。 */
    SysStudent selectStudentById(Long studentId);

    /** 委托 {@code SysStudentServiceImpl#selectStudentList}。 */
    List<SysStudent> selectStudentList(SysStudent student);

    /** 委托 {@code SysStudentServiceImpl#updateStudent}。 */
    int updateStudent(SysStudent student);

    /** 委托 {@code SysUserMfaServiceImpl#confirmBind}。 */
    boolean confirmBind(Long userId, String code);

    /** 委托 {@code SysUserMfaServiceImpl#getByUserId}。 */
    SysUserMfa getByUserId(Long userId);

    /** 委托 {@code SysUserMfaServiceImpl#startBind}。 */
    String startBind(Long userId);

    /** 委托 {@code SysUserMfaServiceImpl#unbind}。 */
    boolean unbind(Long userId, String code);

    /** 委托 {@code AccountSyncServiceImpl#syncStudentAccounts}。 */
    Map<String, Integer> syncStudentAccounts(Long classId);

    /** 委托 {@code AccountSyncServiceImpl#syncTeacherAccounts}。 */
    Map<String, Integer> syncTeacherAccounts(Long deptId);
}
