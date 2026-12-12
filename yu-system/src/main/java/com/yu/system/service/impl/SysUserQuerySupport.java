package com.yu.system.service.impl;

import java.util.concurrent.TimeUnit;

import com.yu.common.constant.CacheConstants;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.redis.RedisCache;
import com.yu.system.mapper.SysUserMapper;

/**
 * 用户查询缓存读穿（A-9：从 {@link SysUserServiceImpl} 拆出）。
 *
 * @author yu
 */
final class SysUserQuerySupport
{
    private SysUserQuerySupport()
    {
    }

    /** 按用户名查询，命中缓存直接返回，未命中回源并回填 */
    static SysUser selectByUserName(RedisCache redisCache, SysUserMapper userMapper, String userName)
    {
        String cacheKey = CacheConstants.SYS_USER_NAME_KEY + userName;
        SysUser user = redisCache.getCacheObject(cacheKey);
        if (user != null)
        {
            return user;
        }
        user = userMapper.selectUserByUserName(userName);
        if (user != null)
        {
            redisCache.setCacheObject(cacheKey, user, CacheConstants.SYS_USER_CACHE_EXPIRATION, TimeUnit.MINUTES);
        }
        return user;
    }

    /** 按用户ID查询，命中缓存直接返回，未命中回源并回填 */
    static SysUser selectById(RedisCache redisCache, SysUserMapper userMapper, Long userId)
    {
        String cacheKey = CacheConstants.SYS_USER_ID_KEY + userId;
        SysUser user = redisCache.getCacheObject(cacheKey);
        if (user != null)
        {
            return user;
        }
        user = userMapper.selectUserById(userId);
        if (user != null)
        {
            redisCache.setCacheObject(cacheKey, user, CacheConstants.SYS_USER_CACHE_EXPIRATION, TimeUnit.MINUTES);
        }
        return user;
    }
}
