package com.yu.system.service.impl;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.yu.common.constant.CacheConstants;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.redis.RedisCache;
import com.yu.common.enums.StudentStatus;
import com.yu.common.enums.TeacherAccountStatus;
import com.yu.common.exception.ServiceException;
import com.yu.common.utils.text.StringUtils;
import com.yu.system.mapper.SysUserMapper;
import com.yu.brm.domain.BrmTeacher;

/**
 * 用户生命周期、缓存与教师档案映射（A-9：从 {@link SysUserServiceImpl} 拆出）。
 *
 * @author yu
 */
final class SysUserLifecycleSupport
{
    private static final Logger log = LoggerFactory.getLogger(SysUserLifecycleSupport.class);

    private SysUserLifecycleSupport()
    {
    }

    /** 从SysUser构建BrmTeacher对象 */
    static BrmTeacher buildBrmTeacherFromSysUser(SysUser user)
    {
        BrmTeacher teacher = new BrmTeacher();
        teacher.setUserId(user.getUserId());
        teacher.setTeacherCode(user.getTeacherCode());
        teacher.setTeacherName(user.getNickName());
        teacher.setDeptId(user.getDeptId());
        teacher.setGender(user.getSex());
        teacher.setPhone(user.getPhonenumber());
        teacher.setEmail(user.getEmail());
        teacher.setTitle(user.getTitle());
        teacher.setEducation(user.getEducation());
        teacher.setStatus(user.getStatus());
        teacher.setCreateBy(user.getCreateBy());
        teacher.setRemark(user.getRemark());
        return teacher;
    }

    /** 清除用户缓存 */
    static void clearUserCache(RedisCache redisCache, Long userId, String userName)
    {
        if (userId != null)
        {
            redisCache.deleteObject(CacheConstants.SYS_USER_ID_KEY + userId);
        }
        if (StringUtils.isNotEmpty(userName))
        {
            redisCache.deleteObject(CacheConstants.SYS_USER_NAME_KEY + userName);
        }
    }

    /** 变更用户生命周期状态 */
    static int changeLifecycleStatus(SysUserServiceImpl service, SysUserMapper userMapper, RedisCache redisCache,
            Long userId, String newStatus)
    {
        SysUser existing = service.selectUserById(userId);
        if (existing == null)
        {
            throw new ServiceException("用户不存在");
        }
        Set<String> allowedStatuses;
        String category = existing.getUserCategory();
        if ("student".equals(category))
        {
            allowedStatuses = Arrays.stream(StudentStatus.values()).map(StudentStatus::getCode)
                    .collect(Collectors.toSet());
        }
        else if ("teacher".equals(category))
        {
            allowedStatuses = Arrays.stream(TeacherAccountStatus.values()).map(TeacherAccountStatus::getCode)
                    .collect(Collectors.toSet());
        }
        else if ("admin".equals(category) || "secretary".equals(category))
        {
            allowedStatuses = Set.of(TeacherAccountStatus.ACTIVE.getCode(), TeacherAccountStatus.RESIGNED.getCode());
        }
        else
        {
            throw new ServiceException("不支持的用户类别：" + category);
        }
        if (!allowedStatuses.contains(newStatus))
        {
            throw new ServiceException("当前用户类别不允许变更为状态：" + newStatus);
        }
        SysUser user = new SysUser();
        user.setUserId(userId);
        user.setAccountStatus(newStatus);
        // 清除缓存
        clearUserCache(redisCache, userId, existing.getUserName());
        log.info("[用户管理] 变更生命周期状态 - userId={}, newStatus={}", userId, newStatus);
        return userMapper.updateUser(user);
    }
}
