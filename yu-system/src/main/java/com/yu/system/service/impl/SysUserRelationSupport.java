package com.yu.system.service.impl;

import java.util.ArrayList;
import java.util.List;

import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.utils.text.StringUtils;
import com.yu.system.domain.SysUserPost;
import com.yu.system.domain.SysUserRole;
import com.yu.system.mapper.SysUserPostMapper;
import com.yu.system.mapper.SysUserRoleMapper;

/**
 * 用户角色/岗位关联维护（A-9：从 {@link SysUserServiceImpl} 拆出）。
 *
 * @author yu
 */
final class SysUserRelationSupport
{
    private SysUserRelationSupport()
    {
    }

    static void insertUserAuth(SysUserRoleMapper userRoleMapper, Long userId, Long[] roleIds)
    {
        userRoleMapper.deleteUserRoleByUserId(userId);
        insertUserRole(userRoleMapper, userId, roleIds);
    }

    static void insertUserRole(SysUserRoleMapper userRoleMapper, SysUser user)
    {
        insertUserRole(userRoleMapper, user.getUserId(), user.getRoleIds());
    }

    static void insertUserPost(SysUserPostMapper userPostMapper, SysUser user)
    {
        Long[] posts = user.getPostIds();
        if (StringUtils.isNotEmpty(posts))
        {
            List<SysUserPost> list = new ArrayList<SysUserPost>(posts.length);
            for (Long postId : posts)
            {
                SysUserPost up = new SysUserPost();
                up.setUserId(user.getUserId());
                up.setPostId(postId);
                list.add(up);
            }
            userPostMapper.batchUserPost(list);
        }
    }

    static void insertUserRole(SysUserRoleMapper userRoleMapper, Long userId, Long[] roleIds)
    {
        if (StringUtils.isNotEmpty(roleIds))
        {
            List<SysUserRole> list = new ArrayList<SysUserRole>(roleIds.length);
            for (Long roleId : roleIds)
            {
                SysUserRole ur = new SysUserRole();
                ur.setUserId(userId);
                ur.setRoleId(roleId);
                list.add(ur);
            }
            userRoleMapper.batchUserRole(list);
        }
    }
}
