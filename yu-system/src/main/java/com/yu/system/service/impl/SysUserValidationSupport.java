package com.yu.system.service.impl;

import java.util.List;

import com.yu.common.constant.UserConstants;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.exception.ServiceException;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.common.utils.text.StringUtils;
import com.yu.system.mapper.SysUserMapper;

/**
 * 用户唯一性与权限校验（A-9：从 {@link SysUserServiceImpl} 拆出）。
 *
 * @author yu
 */
final class SysUserValidationSupport
{
    private SysUserValidationSupport()
    {
    }

    static boolean checkUserNameUnique(SysUserMapper userMapper, SysUser user)
    {
        Long userId = StringUtils.isNull(user.getUserId()) ? -1L : user.getUserId();
        SysUser info = userMapper.checkUserNameUnique(user.getUserName());
        return isUnique(info, userId) ? UserConstants.UNIQUE : UserConstants.NOT_UNIQUE;
    }

    static boolean checkPhoneUnique(SysUserMapper userMapper, SysUser user)
    {
        Long userId = StringUtils.isNull(user.getUserId()) ? -1L : user.getUserId();
        SysUser info = userMapper.checkPhoneUnique(user.getPhonenumber());
        return isUnique(info, userId) ? UserConstants.UNIQUE : UserConstants.NOT_UNIQUE;
    }

    static boolean checkEmailUnique(SysUserMapper userMapper, SysUser user)
    {
        Long userId = StringUtils.isNull(user.getUserId()) ? -1L : user.getUserId();
        SysUser info = userMapper.checkEmailUnique(user.getEmail());
        return isUnique(info, userId) ? UserConstants.UNIQUE : UserConstants.NOT_UNIQUE;
    }

    private static boolean isUnique(SysUser existUser, Long currentUserId)
    {
        Long existUserId = StringUtils.isNull(existUser) ? -1L : existUser.getUserId();
        return StringUtils.isNull(existUser) || existUserId.equals(currentUserId);
    }

    static void checkUserAllowed(SysUser user)
    {
        if (StringUtils.isNotNull(user.getUserId()) && user.isAdmin())
        {
            throw new ServiceException("不允许操作超级管理员用户");
        }
    }

    static void checkUserDataScope(SysUserServiceImpl service, Long userId)
    {
        if (!SecurityUtils.isAdmin())
        {
            SysUser user = new SysUser();
            user.setUserId(userId);
            List<SysUser> users = service.selectUserList(user);
            if (StringUtils.isEmpty(users))
            {
                throw new ServiceException("没有权限访问用户数据！");
            }
        }
    }
}
