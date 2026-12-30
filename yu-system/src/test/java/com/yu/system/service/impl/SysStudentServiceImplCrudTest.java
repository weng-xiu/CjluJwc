package com.yu.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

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
 * 学生信息服务 CRUD、唯一性校验、批量删除联动与状态变更边界测试。
 */
@ExtendWith(MockitoExtension.class)
class SysStudentServiceImplCrudTest
{
    @Mock
    private SysStudentMapper studentMapper;

    @Mock
    private SysUserMapper userMapper;

    @Mock
    private RedisCache redisCache;

    @InjectMocks
    private SysStudentServiceImpl service;

    private static SysStudent student(Long id, Long userId, String code, String status)
    {
        SysStudent s = new SysStudent();
        s.setStudentId(id);
        s.setUserId(userId);
        s.setStudentCode(code);
        s.setStudentStatus(status);
        return s;
    }

    @Test
    @DisplayName("查询方法：按列表/ID/用户ID/学号均透传 Mapper")
    void selectMethodsDelegate()
    {
        SysStudent s = student(1L, 2L, "2026001", "enrolled");
        when(studentMapper.selectStudentList(s)).thenReturn(List.of(s));
        when(studentMapper.selectStudentById(1L)).thenReturn(s);
        when(studentMapper.selectStudentByUserId(2L)).thenReturn(s);
        when(studentMapper.selectStudentByCode("2026001")).thenReturn(s);

        assertEquals(1, service.selectStudentList(s).size());
        assertSame(s, service.selectStudentById(1L));
        assertSame(s, service.selectStudentByUserId(2L));
        assertSame(s, service.selectStudentByCode("2026001"));
    }

    @Test
    @DisplayName("checkStudentCodeUnique：新增/修改自身/冲突/无记录四种分支")
    void checkCodeUniqueBranches()
    {
        when(studentMapper.checkStudentCodeUnique("A")).thenReturn(null);
        assertTrue(service.checkStudentCodeUnique(student(null, null, "A", null)));

        when(studentMapper.checkStudentCodeUnique("B")).thenReturn(student(10L, null, "B", null));
        assertFalse(service.checkStudentCodeUnique(student(null, null, "B", null)));
        assertTrue(service.checkStudentCodeUnique(student(10L, null, "B", null)), "自身占用学号视为唯一");
        assertFalse(service.checkStudentCodeUnique(student(11L, null, "B", null)));
    }

    @Test
    @DisplayName("insertStudent：学号冲突抛业务异常，唯一则落库并返回行数")
    void insertStudent()
    {
        when(studentMapper.checkStudentCodeUnique("DUP")).thenReturn(student(99L, null, "DUP", null));
        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.insertStudent(student(null, null, "DUP", null)));
        assertTrue(ex.getMessage().contains("学号已存在"));

        when(studentMapper.checkStudentCodeUnique("NEW")).thenReturn(null);
        when(studentMapper.insertStudent(any(SysStudent.class))).thenReturn(1);
        SysStudent fresh = student(null, null, "NEW", null);
        assertEquals(1, service.insertStudent(fresh));
        verify(studentMapper).insertStudent(fresh);
    }

    @Test
    @DisplayName("updateStudent：学号冲突拒绝；成功更新清缓存（用户存在/不存在/无行数）")
    void updateStudentBranches()
    {
        when(studentMapper.checkStudentCodeUnique("DUP")).thenReturn(student(1L, null, "DUP", null));
        assertThrows(ServiceException.class,
                () -> service.updateStudent(student(2L, 3L, "DUP", null)));

        when(studentMapper.checkStudentCodeUnique("OK")).thenReturn(null);
        when(studentMapper.updateStudent(any(SysStudent.class))).thenReturn(1);
        SysUser user = new SysUser();
        user.setUserId(3L);
        user.setUserName("stu3");
        when(userMapper.selectUserById(3L)).thenReturn(user);
        assertEquals(1, service.updateStudent(student(2L, 3L, "OK", "enrolled")));
        verify(redisCache).deleteObject(CacheConstants.SYS_USER_ID_KEY + 3L);
        verify(redisCache).deleteObject(CacheConstants.SYS_USER_NAME_KEY + "stu3");

        when(studentMapper.updateStudent(any(SysStudent.class))).thenReturn(0);
        assertEquals(0, service.updateStudent(student(2L, 4L, "OK", "enrolled")));
        verify(userMapper, never()).selectUserById(4L);
    }

    @Test
    @DisplayName("deleteStudentByIds：同步清空关联用户字段并清缓存，空用户/空记录安全跳过")
    void deleteStudentByIdsUnlinksUser()
    {
        when(studentMapper.deleteStudentByIds(any())).thenReturn(2);
        SysStudent linked = student(1L, 8L, "A", "enrolled");
        SysStudent noUser = student(2L, null, "B", "enrolled");
        when(studentMapper.selectStudentById(1L)).thenReturn(linked);
        when(studentMapper.selectStudentById(2L)).thenReturn(noUser);
        SysUser user = new SysUser();
        user.setUserId(8L);
        user.setUserName("u8");
        when(userMapper.selectUserById(8L)).thenReturn(user);

        assertEquals(2, service.deleteStudentByIds(new Long[] { 1L, 2L }));

        ArgumentCaptor<SysUser> captor = ArgumentCaptor.forClass(SysUser.class);
        verify(userMapper).updateUser(captor.capture());
        assertEquals(8L, captor.getValue().getUserId());
        org.junit.jupiter.api.Assertions.assertNull(captor.getValue().getIdentityId());
        org.junit.jupiter.api.Assertions.assertNull(captor.getValue().getUserCategory());
        verify(redisCache).deleteObject(CacheConstants.SYS_USER_ID_KEY + 8L);
        verify(redisCache).deleteObject(CacheConstants.SYS_USER_NAME_KEY + "u8");

        when(studentMapper.deleteStudentByIds(any())).thenReturn(0);
        assertEquals(0, service.deleteStudentByIds(new Long[] { 3L }));
        verify(studentMapper, never()).selectStudentById(3L);
    }

    @Test
    @DisplayName("changeStudentStatus：学生不存在/无效当前状态/无效目标状态/非法流转/成功/无更新行")
    void changeStatusBranches()
    {
        when(studentMapper.selectStudentById(404L)).thenReturn(null);
        assertTrue(assertThrows(ServiceException.class,
                () -> service.changeStudentStatus(404L, "enrolled", "r")).getMessage().contains("学生不存在"));

        when(studentMapper.selectStudentById(1L)).thenReturn(student(1L, 5L, "A", "BAD"));
        assertTrue(assertThrows(ServiceException.class,
                () -> service.changeStudentStatus(1L, "enrolled", "r")).getMessage().contains("当前学籍状态无效"));

        when(studentMapper.selectStudentById(1L)).thenReturn(student(1L, 5L, "A", "enrolled"));
        assertTrue(assertThrows(ServiceException.class,
                () -> service.changeStudentStatus(1L, "BAD", "r")).getMessage().contains("白名单"));

        assertTrue(assertThrows(ServiceException.class,
                () -> service.changeStudentStatus(1L, "pending_enrollment", "r")).getMessage().contains("不允许"));

        when(studentMapper.updateStudent(any(SysStudent.class))).thenReturn(2);
        SysUser user = new SysUser();
        user.setUserId(5L);
        user.setUserName("u5");
        when(userMapper.selectUserById(5L)).thenReturn(user);
        assertEquals(2, service.changeStudentStatus(1L, "suspended", "休学"));
        ArgumentCaptor<SysUser> userCaptor = ArgumentCaptor.forClass(SysUser.class);
        verify(userMapper).updateUser(userCaptor.capture());
        assertEquals("suspended", userCaptor.getValue().getAccountStatus());
        verify(redisCache).deleteObject(CacheConstants.SYS_USER_ID_KEY + 5L);

        when(studentMapper.selectStudentById(2L)).thenReturn(student(2L, null, "B", "enrolled"));
        when(studentMapper.updateStudent(any(SysStudent.class))).thenReturn(0);
        assertEquals(0, service.changeStudentStatus(2L, "suspended", "r"));
        verify(redisCache, never()).deleteObject(CacheConstants.SYS_USER_ID_KEY + 0L);
    }

    @Test
    @DisplayName("changeStudentStatus：无关联用户时仅更新学生状态；关联用户但无用户名时只清ID缓存")
    void changeStatusCacheBranches()
    {
        when(studentMapper.selectStudentById(1L)).thenReturn(student(1L, null, "A", "enrolled"));
        when(studentMapper.updateStudent(any(SysStudent.class))).thenReturn(1);
        assertEquals(1, service.changeStudentStatus(1L, "suspended", "r"));
        verify(userMapper, never()).updateUser(any(SysUser.class));

        when(studentMapper.selectStudentById(2L)).thenReturn(student(2L, 9L, "B", "enrolled"));
        when(studentMapper.updateStudent(any(SysStudent.class))).thenReturn(1);
        SysUser noName = new SysUser();
        noName.setUserId(9L);
        when(userMapper.selectUserById(9L)).thenReturn(noName);
        assertEquals(1, service.changeStudentStatus(2L, "withdrawn", "退学"));
        verify(redisCache).deleteObject(CacheConstants.SYS_USER_ID_KEY + 9L);
        verify(redisCache, never()).deleteObject(org.mockito.ArgumentMatchers.startsWith(CacheConstants.SYS_USER_NAME_KEY));
    }
}
