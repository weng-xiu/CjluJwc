package com.yu.system.service.impl;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.yu.brm.domain.BrmTeacher;
import com.yu.brm.facade.BrmCollaborationFacade;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.redis.RedisCache;
import com.yu.common.utils.text.StringUtils;
import com.yu.common.utils.bean.FieldChange;
import com.yu.common.utils.bean.FieldDiffUtils;
import com.yu.system.mapper.SysUserMapper;
import com.yu.system.mapper.SysUserPostMapper;
import com.yu.system.mapper.SysUserRoleMapper;
import com.yu.system.service.impl.DataChangeAuditServiceImpl;

/**
 * 用户新增/修改/删除编排：角色岗位关联、教师档案同步与字段级留痕
 * （A-9：从 {@link SysUserServiceImpl} 拆出）。
 *
 * @author yu
 */
final class SysUserWriteSupport
{
    private static final Logger log = LoggerFactory.getLogger(SysUserWriteSupport.class);

    /** 教师用户类别标识 */
    private static final String CATEGORY_TEACHER = "teacher";

    /** 用户留痕跟踪字段：仅比对这些业务列，忽略密码/头像/技术字段 */
    private static final Set<String> USER_TRACKED_FIELDS = new HashSet<>(Arrays.asList(
            "nickName", "phonenumber", "email", "sex", "status", "deptId", "userCategory", "teacherCode"));

    /** 用户敏感字段：命中者旧/新值掩码后再落库，防止明文手机号/邮箱进入审计流水 */
    private static final Set<String> USER_SENSITIVE_FIELDS = new HashSet<>(Arrays.asList("phonenumber", "email"));

    /** 用户变更流水的实体类型标识（与表名一致，供审计查询归类） */
    private static final String USER_ENTITY_TYPE = "sys_user";

    private SysUserWriteSupport()
    {
    }

    /** 新增用户：主表 → 岗位/角色关联 → 教师档案同步并回写 identity_id */
    static int insertUser(SysUserMapper userMapper, SysUserRoleMapper userRoleMapper,
            SysUserPostMapper userPostMapper, BrmCollaborationFacade brmTeacherService, SysUser user)
    {
        int rows = userMapper.insertUser(user);
        // 新增用户岗位关联
        SysUserRelationSupport.insertUserPost(userPostMapper, user);
        // 新增用户与角色管理
        SysUserRelationSupport.insertUserRole(userRoleMapper, user);
        // 同步教师信息
        if (isTeacher(user) && StringUtils.isNotEmpty(user.getTeacherCode()))
        {
            BrmTeacher teacher = SysUserLifecycleSupport.buildBrmTeacherFromSysUser(user);
            brmTeacherService.insertBrmTeacher(teacher);
            // 回写 identity_id
            SysUser identityUpdate = new SysUser();
            identityUpdate.setUserId(user.getUserId());
            identityUpdate.setIdentityId(teacher.getTeacherId());
            userMapper.updateUser(identityUpdate);
        }
        log.info("[用户管理] 新增用户 - userId={}, userName={}", user.getUserId(), user.getUserName());
        return rows;
    }

    /** 修改用户：重建关联 → 教师档案同步/清理 → 主表更新 → 清缓存并写字段级留痕 */
    static int updateUser(SysUserMapper userMapper, SysUserRoleMapper userRoleMapper,
            SysUserPostMapper userPostMapper, BrmCollaborationFacade brmTeacherService, RedisCache redisCache,
            DataChangeAuditServiceImpl dataChangeAuditService, SysUser user)
    {
        Long userId = user.getUserId();
        // 删除用户与角色关联
        userRoleMapper.deleteUserRoleByUserId(userId);
        // 新增用户与角色管理
        SysUserRelationSupport.insertUserRole(userRoleMapper, user);
        // 删除用户与岗位关联
        userPostMapper.deleteUserPostByUserId(userId);
        // 新增用户与岗位管理
        SysUserRelationSupport.insertUserPost(userPostMapper, user);
        // 同步教师信息
        SysUser oldUser = userMapper.selectUserById(userId);
        if (isTeacher(user))
        {
            BrmTeacher teacher = SysUserLifecycleSupport.buildBrmTeacherFromSysUser(user);
            if (oldUser != null && oldUser.getIdentityId() != null)
            {
                teacher.setTeacherId(oldUser.getIdentityId());
                brmTeacherService.updateBrmTeacher(teacher);
            }
            else
            {
                brmTeacherService.insertBrmTeacher(teacher);
                user.setIdentityId(teacher.getTeacherId());
            }
        }
        else if (oldUser != null && oldUser.getIdentityId() != null)
        {
            brmTeacherService.deleteBrmTeacherByTeacherId(oldUser.getIdentityId());
            user.setIdentityId(null);
        }
        int rows = userMapper.updateUser(user);
        if (rows > 0)
        {
            SysUserLifecycleSupport.clearUserCache(redisCache, userId, user.getUserName());
            log.info("[用户管理] 修改用户 - userId={}, userName={}", user.getUserId(), user.getUserName());
            // K1 合规③：修改成功后，在同一事务内比对旧值并写字段级变更流水（手机号/邮箱等敏感字段脱敏）
            if (oldUser != null)
            {
                List<FieldChange> changes = FieldDiffUtils.diff(oldUser, user, USER_TRACKED_FIELDS,
                        USER_SENSITIVE_FIELDS);
                dataChangeAuditService.recordDiff(USER_ENTITY_TYPE, "系统用户", String.valueOf(userId), changes);
            }
        }
        return rows;
    }

    /** 删除单个用户：先清理教师档案，再删关联与主表 */
    static int deleteUserById(SysUserMapper userMapper, SysUserRoleMapper userRoleMapper,
            SysUserPostMapper userPostMapper, BrmCollaborationFacade brmTeacherService, Long userId)
    {
        deleteTeacherIfAny(brmTeacherService, userMapper.selectUserById(userId));
        // 删除用户与角色关联
        userRoleMapper.deleteUserRoleByUserId(userId);
        // 删除用户与岗位表
        userPostMapper.deleteUserPostByUserId(userId);
        return userMapper.deleteUserById(userId);
    }

    /** 批量删除用户：逐条鉴权与教师档案清理，再批量删关联与主表，最后清缓存 */
    static int deleteUserByIds(SysUserServiceImpl service, SysUserMapper userMapper, SysUserRoleMapper userRoleMapper,
            SysUserPostMapper userPostMapper, BrmCollaborationFacade brmTeacherService, RedisCache redisCache,
            Long[] userIds)
    {
        for (Long userId : userIds)
        {
            SysUserValidationSupport.checkUserAllowed(new SysUser(userId));
            SysUserValidationSupport.checkUserDataScope(service, userId);
            deleteTeacherIfAny(brmTeacherService, userMapper.selectUserById(userId));
        }
        // 删除用户与角色关联
        userRoleMapper.deleteUserRole(userIds);
        // 删除用户与岗位关联
        userPostMapper.deleteUserPost(userIds);
        int rows = userMapper.deleteUserByIds(userIds);
        if (rows > 0)
        {
            for (Long userId : userIds)
            {
                SysUserLifecycleSupport.clearUserCache(redisCache, userId, null);
            }
            log.info("[用户管理] 删除用户 - userIds={}", Arrays.toString(userIds));
        }
        return rows;
    }

    private static boolean isTeacher(SysUser user)
    {
        return CATEGORY_TEACHER.equals(user.getUserCategory());
    }

    private static void deleteTeacherIfAny(BrmCollaborationFacade brmTeacherService, SysUser user)
    {
        if (user != null && isTeacher(user) && user.getIdentityId() != null)
        {
            brmTeacherService.deleteBrmTeacherByTeacherId(user.getIdentityId());
        }
    }
}
