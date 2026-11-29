package com.yu.system.service.impl;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.yu.common.constant.CacheConstants;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.redis.RedisCache;
import com.yu.common.exception.ServiceException;
import com.yu.system.mapper.SysUserMapper;

@ExtendWith(MockitoExtension.class)
class SysUserLifecycleStatusTest
{
    @Mock
    private SysUserMapper userMapper;

    @Mock
    private RedisCache redisCache;

    @InjectMocks
    private SysUserServiceImpl service;

    private SysUser cachedUser(String category)
    {
        SysUser user = new SysUser();
        user.setUserId(5L);
        user.setUserName("tester");
        user.setUserCategory(category);
        when(redisCache.getCacheObject(CacheConstants.SYS_USER_ID_KEY + 5L)).thenReturn(user);
        return user;
    }

    @Test
    void studentAcceptsOnlyStudentStatusCodes()
    {
        cachedUser("student");
        when(userMapper.updateUser(any(SysUser.class))).thenReturn(1);

        Assertions.assertEquals(1, service.changeLifecycleStatus(5L, "suspended"));

        ServiceException error = Assertions.assertThrows(ServiceException.class,
                () -> service.changeLifecycleStatus(5L, "active"));
        Assertions.assertTrue(error.getMessage().contains("不允许变更"));
        verify(userMapper, times(1)).updateUser(any(SysUser.class));
    }

    @Test
    void teacherAcceptsTeacherStatusCodes()
    {
        cachedUser("teacher");
        when(userMapper.updateUser(any(SysUser.class))).thenReturn(1);

        Assertions.assertEquals(1, service.changeLifecycleStatus(5L, "resigned"));
        verify(userMapper).updateUser(any(SysUser.class));
    }

    @Test
    void administratorRejectsStudentOnlyStatus()
    {
        cachedUser("admin");

        ServiceException error = Assertions.assertThrows(ServiceException.class,
                () -> service.changeLifecycleStatus(5L, "enrolled"));
        Assertions.assertTrue(error.getMessage().contains("不允许变更"));
        verify(userMapper, never()).updateUser(any(SysUser.class));
    }

    @Test
    void missingUserIsRejectedBeforeWrite()
    {
        when(redisCache.getCacheObject(CacheConstants.SYS_USER_ID_KEY + 5L)).thenReturn(null);
        when(userMapper.selectUserById(5L)).thenReturn(null);

        Assertions.assertThrows(ServiceException.class,
                () -> service.changeLifecycleStatus(5L, "active"));
        verify(userMapper, never()).updateUser(any(SysUser.class));
    }
}
