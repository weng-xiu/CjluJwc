package com.yu.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.common.constant.CacheConstants;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.redis.RedisCache;
import com.yu.common.exception.ServiceException;
import com.yu.system.domain.SysStudent;
import com.yu.system.mapper.SysStudentMapper;
import com.yu.system.mapper.SysUserMapper;

/**
 * 学籍状态服务契约测试：持久化 code 解析、状态机与账号状态同步。
 */
@ExtendWith(MockitoExtension.class)
class SysStudentStatusChangeTest
{
    @Mock
    private SysStudentMapper studentMapper;

    @Mock
    private SysUserMapper userMapper;

    @Mock
    private RedisCache redisCache;

    @InjectMocks
    private SysStudentServiceImpl service;

    @Test
    @DisplayName("在读按 code 变更为休学并同步账号状态")
    void changesLowercaseStatusCodeAndSyncsAccount()
    {
        when(studentMapper.selectStudentById(1L)).thenReturn(student("enrolled"));
        when(studentMapper.updateStudent(any(SysStudent.class))).thenReturn(1);
        when(userMapper.selectUserById(8L)).thenReturn(null);

        assertEquals(1, service.changeStudentStatus(1L, "suspended", "休学"));

        ArgumentCaptor<SysStudent> studentCaptor = ArgumentCaptor.forClass(SysStudent.class);
        verify(studentMapper).updateStudent(studentCaptor.capture());
        assertEquals("suspended", studentCaptor.getValue().getStudentStatus());
        assertEquals("休学", studentCaptor.getValue().getRemark());

        ArgumentCaptor<SysUser> userCaptor = ArgumentCaptor.forClass(SysUser.class);
        verify(userMapper).updateUser(userCaptor.capture());
        assertEquals("suspended", userCaptor.getValue().getAccountStatus());
        verify(redisCache).deleteObject(CacheConstants.SYS_USER_ID_KEY + 8L);
    }

    @Test
    @DisplayName("数字旧状态码不能绕过服务层白名单")
    void rejectsLegacyNumericTarget()
    {
        when(studentMapper.selectStudentById(1L)).thenReturn(student("enrolled"));

        ServiceException error = assertThrows(ServiceException.class,
                () -> service.changeStudentStatus(1L, "2", null));

        assertTrue(error.getMessage().contains("白名单"));
        verify(studentMapper, never()).updateStudent(any(SysStudent.class));
        verify(userMapper, never()).updateUser(any(SysUser.class));
    }

    @Test
    @DisplayName("存量非法状态码在前置校验阶段失败且不写入")
    void rejectsInvalidStoredStatus()
    {
        when(studentMapper.selectStudentById(1L)).thenReturn(student("legacy"));

        ServiceException error = assertThrows(ServiceException.class,
                () -> service.changeStudentStatus(1L, "suspended", null));

        assertTrue(error.getMessage().contains("当前学籍状态无效"));
        verify(studentMapper, never()).updateStudent(any(SysStudent.class));
        verify(userMapper, never()).updateUser(any(SysUser.class));
    }

    @Test
    @DisplayName("终态不允许非法状态流转")
    void rejectsIllegalTransition()
    {
        when(studentMapper.selectStudentById(1L)).thenReturn(student("graduated"));

        ServiceException error = assertThrows(ServiceException.class,
                () -> service.changeStudentStatus(1L, "suspended", null));

        assertTrue(error.getMessage().contains("不允许"));
        verify(studentMapper, never()).updateStudent(any(SysStudent.class));
        verify(userMapper, never()).updateUser(any(SysUser.class));
    }

    private SysStudent student(String status)
    {
        SysStudent student = new SysStudent();
        student.setStudentId(1L);
        student.setUserId(8L);
        student.setStudentStatus(status);
        return student;
    }
}
