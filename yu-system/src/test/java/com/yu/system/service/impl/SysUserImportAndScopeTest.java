package com.yu.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.common.constant.CacheConstants;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.redis.RedisCache;
import com.yu.common.exception.ServiceException;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.common.utils.spring.SpringUtils;
import com.yu.brm.facade.BrmCollaborationFacade;
import com.yu.system.mapper.SysPostMapper;
import com.yu.system.mapper.SysRoleMapper;
import com.yu.system.mapper.SysUserMapper;
import com.yu.system.mapper.SysUserPostMapper;
import com.yu.system.mapper.SysUserRoleMapper;
import com.yu.system.service.impl.DataChangeAuditServiceImpl;
import com.yu.system.service.impl.SysConfigServiceImpl;
import com.yu.system.service.impl.SysDeptServiceImpl;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

/**
 * 系统用户服务中含静态依赖路径的契约测试（G5 覆盖率爬坡 · V6.22）。
 *
 * <p>{@code checkUserDataScope}、{@code deleteUserByIds}、{@code importUser} 三个方法内部走
 * {@link SecurityUtils}（管理员判定/密码加密）与 {@link SpringUtils#getAopProxy(Object)}（自调用
 * 数据权限切面）。这里用 try-with-resources 的 {@link MockedStatic} 做最小范围静态打桩，
 * 不启动 Spring 容器、不依赖真实安全上下文，与 {@code SysRoleServiceImplTest} 既有做法一致。</p>
 *
 * <p>断言重点：管理员短路、越权明确报错、批量删除的级联与逐用户清缓存、Excel 导入的
 * 空入参拒绝/重复账号拒绝/失败汇总抛业务异常，以及导入新增时初始密码来自 sys_config 并经加密落库。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SysUserImportAndScopeTest
{
    @Mock
    private SysUserMapper userMapper;

    @Mock
    private SysRoleMapper roleMapper;

    @Mock
    private SysPostMapper postMapper;

    @Mock
    private SysUserRoleMapper userRoleMapper;

    @Mock
    private SysUserPostMapper userPostMapper;

    @Mock
    private SysConfigServiceImpl configService;

    @Mock
    private SysDeptServiceImpl deptService;

    @Mock
    private Validator validator;

    @Mock
    private RedisCache redisCache;

    @Mock
    private BrmCollaborationFacade brmTeacherService;

    @Mock
    private DataChangeAuditServiceImpl dataChangeAuditService;

    @InjectMocks
    private SysUserServiceImpl userService;

    private SysUser importUser(String userName)
    {
        SysUser u = new SysUser();
        u.setUserName(userName);
        u.setDeptId(10L);
        return u;
    }

    // ===== checkUserDataScope =====

    @Test
    @DisplayName("数据权限：当前登录人为管理员直接放行，不查库")
    void checkUserDataScope_adminShortCircuits()
    {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::isAdmin).thenReturn(true);

            userService.checkUserDataScope(99L);

            verify(userMapper, never()).selectUserList(any());
        }
    }

    @Test
    @DisplayName("数据权限：非管理员且切面返回空列表，明确报无权限")
    void checkUserDataScope_nonAdminEmptyThrows()
    {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class);
                MockedStatic<SpringUtils> spring = mockStatic(SpringUtils.class))
        {
            security.when(SecurityUtils::isAdmin).thenReturn(false);
            spring.when(() -> SpringUtils.getAopProxy(userService)).thenReturn(userService);
            when(userMapper.selectUserList(any())).thenReturn(Collections.emptyList());

            ServiceException ex = assertThrows(ServiceException.class,
                    () -> userService.checkUserDataScope(99L));
            assertTrue(ex.getMessage().contains("没有权限"));
        }
    }

    @Test
    @DisplayName("数据权限：非管理员但切面查到该用户数据，放行不报错")
    void checkUserDataScope_nonAdminVisiblePasses()
    {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class);
                MockedStatic<SpringUtils> spring = mockStatic(SpringUtils.class))
        {
            security.when(SecurityUtils::isAdmin).thenReturn(false);
            spring.when(() -> SpringUtils.getAopProxy(userService)).thenReturn(userService);
            when(userMapper.selectUserList(any()))
                    .thenReturn(Collections.singletonList(new SysUser()));

            userService.checkUserDataScope(99L);
        }
    }

    // ===== deleteUserByIds =====

    @Test
    @DisplayName("批量删除：逐用户过权限后级联清关联表，并按每个用户清缓存")
    void deleteUserByIds_cascadeAndClearCachePerUser()
    {
        SysUser first = new SysUser();
        first.setUserId(31L);
        first.setUserCategory("student");
        SysUser second = new SysUser();
        second.setUserId(32L);
        second.setUserCategory("teacher");
        second.setIdentityId(77L);
        when(userMapper.selectUserById(31L)).thenReturn(first);
        when(userMapper.selectUserById(32L)).thenReturn(second);
        when(userMapper.deleteUserByIds(any())).thenReturn(2);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class);
                MockedStatic<SpringUtils> spring = mockStatic(SpringUtils.class))
        {
            security.when(SecurityUtils::isAdmin).thenReturn(false);
            spring.when(() -> SpringUtils.getAopProxy(userService)).thenReturn(userService);
            when(userMapper.selectUserList(any())).thenReturn(Collections.singletonList(first));

            Long[] ids = { 31L, 32L };
            int rows = userService.deleteUserByIds(ids);

            assertEquals(2, rows);
            // 第二个是教师，必须先删教师档案
            verify(brmTeacherService).deleteBrmTeacherByTeacherId(77L);
            verify(userRoleMapper).deleteUserRole(ids);
            verify(userPostMapper).deleteUserPost(ids);
            verify(userMapper).deleteUserByIds(ids);
            verify(redisCache).deleteObject(CacheConstants.SYS_USER_ID_KEY + 31L);
            verify(redisCache).deleteObject(CacheConstants.SYS_USER_ID_KEY + 32L);
        }
    }

    @Test
    @DisplayName("批量删除：命中超级管理员（id=1）时在前置检查处拒绝，不执行任何删除")
    void deleteUserByIds_rejectsAdminUpfront()
    {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            // checkUserAllowed 内的 SysUser(1).isAdmin() → SecurityUtils.isAdmin(1L)
            security.when(() -> SecurityUtils.isAdmin(1L)).thenReturn(true);

            assertThrows(ServiceException.class, () -> userService.deleteUserByIds(new Long[] { 1L }));
            verify(userMapper, never()).deleteUserByIds(any());
            verify(userRoleMapper, never()).deleteUserRole(any());
        }
    }

    @Test
    @DisplayName("批量删除影响 0 行：不清缓存、不打删除日志路径")
    void deleteUserByIds_zeroRowsNoCacheClear()
    {
        SysUser u = new SysUser();
        u.setUserId(41L);
        u.setUserCategory("student");
        when(userMapper.selectUserById(41L)).thenReturn(u);
        when(userMapper.deleteUserByIds(any())).thenReturn(0);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class);
                MockedStatic<SpringUtils> spring = mockStatic(SpringUtils.class))
        {
            security.when(SecurityUtils::isAdmin).thenReturn(false);
            spring.when(() -> SpringUtils.getAopProxy(userService)).thenReturn(userService);
            when(userMapper.selectUserList(any())).thenReturn(Collections.singletonList(u));

            assertEquals(0, userService.deleteUserByIds(new Long[] { 41L }));
            verify(redisCache, never()).deleteObject(anyString());
        }
    }

    // ===== importUser =====

    @Test
    @DisplayName("导入：null 或空列表直接拒绝，不查库")
    void importUser_emptyRejected()
    {
        ServiceException e1 = assertThrows(ServiceException.class,
                () -> userService.importUser(null, true, "admin"));
        assertTrue(e1.getMessage().contains("不能为空"));

        ServiceException e2 = assertThrows(ServiceException.class,
                () -> userService.importUser(Collections.emptyList(), true, "admin"));
        assertTrue(e2.getMessage().contains("不能为空"));
        verify(userMapper, never()).insertUser(any());
    }

    @Test
    @DisplayName("导入：账号已存在且不允许更新时计入失败，最终汇总抛业务异常")
    void importUser_duplicateWithoutUpdateSupportFails()
    {
        SysUser incoming = importUser("dup01");
        when(userMapper.selectUserByUserName("dup01")).thenReturn(new SysUser());

        ServiceException ex = assertThrows(ServiceException.class,
                () -> userService.importUser(Collections.singletonList(incoming), false, "admin"));
        assertTrue(ex.getMessage().contains("导入失败"));
        assertTrue(ex.getMessage().contains("dup01"));
        verify(userMapper, never()).insertUser(any());
        verify(userMapper, never()).updateUser(any());
    }

    @Test
    @DisplayName("导入新增：初始密码取 sys_config 并加密后落库，createBy 记操作人")
    void importUser_newEncryptsConfiguredInitPassword()
    {
        SysUser incoming = importUser("new01");
        when(userMapper.selectUserByUserName("new01")).thenReturn(null);
        when(configService.selectConfigByKey("sys.user.initPassword")).thenReturn("Init@123");
        when(validator.validate(any())).thenReturn(Collections.<ConstraintViolation<Object>>emptySet());
        when(userMapper.insertUser(any())).thenReturn(1);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(() -> SecurityUtils.encryptPassword("Init@123")).thenReturn("ENC-PWD");

            String result = userService.importUser(Collections.singletonList(incoming), false, "admin");

            assertTrue(result.contains("全部导入成功"));
            ArgumentCaptor<SysUser> captor = ArgumentCaptor.forClass(SysUser.class);
            verify(userMapper).insertUser(captor.capture());
            SysUser persisted = captor.getValue();
            assertEquals("ENC-PWD", persisted.getPassword());
            assertEquals("admin", persisted.getCreateBy());
        }
    }

    @Test
    @DisplayName("导入更新：已存在账号且允许更新时走 update，回填主键/部门并清缓存")
    void importUser_existingWithUpdateSupportUpdates()
    {
        SysUser existing = new SysUser();
        existing.setUserId(77L);
        existing.setUserName("upd01");
        existing.setDeptId(99L);
        SysUser incoming = importUser("upd01");
        when(userMapper.selectUserByUserName("upd01")).thenReturn(existing);
        when(validator.validate(any())).thenReturn(Collections.<ConstraintViolation<Object>>emptySet());
        when(userMapper.updateUser(any())).thenReturn(1);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class);
                MockedStatic<SpringUtils> spring = mockStatic(SpringUtils.class))
        {
            security.when(SecurityUtils::isAdmin).thenReturn(false);
            spring.when(() -> SpringUtils.getAopProxy(userService)).thenReturn(userService);
            when(userMapper.selectUserList(any())).thenReturn(Collections.singletonList(existing));

            String result = userService.importUser(Collections.singletonList(incoming), true, "admin");

            assertTrue(result.contains("全部导入成功"));
            ArgumentCaptor<SysUser> captor = ArgumentCaptor.forClass(SysUser.class);
            verify(userMapper).updateUser(captor.capture());
            SysUser persisted = captor.getValue();
            assertEquals(77L, persisted.getUserId());
            assertEquals(99L, persisted.getDeptId());
            assertEquals("admin", persisted.getUpdateBy());
            verify(redisCache).deleteObject(CacheConstants.SYS_USER_ID_KEY + 77L);
            verify(redisCache).deleteObject(CacheConstants.SYS_USER_NAME_KEY + "upd01");
        }
    }

    @Test
    @DisplayName("导入：单条处理抛异常被逐行捕获并计入失败，不中断整批，最终统一抛业务异常")
    void importUser_rowFailureCollectedNotAborting()
    {
        SysUser bad = importUser("boom");
        // 既不存在（走新增），但部门数据权限检查直接抛异常
        when(userMapper.selectUserByUserName("boom")).thenReturn(null);
        when(configService.selectConfigByKey("sys.user.initPassword")).thenReturn("Init@123");
        org.mockito.Mockito.doThrow(new ServiceException("部门越权"))
                .when(deptService).checkDeptDataScope(10L);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(() -> SecurityUtils.encryptPassword(anyString())).thenReturn("ENC");

            ServiceException ex = assertThrows(ServiceException.class,
                    () -> userService.importUser(Collections.singletonList(bad), false, "admin"));
            assertTrue(ex.getMessage().contains("部门越权"));
            verify(userMapper, never()).insertUser(any());
        }
    }

    @Test
    @DisplayName("导入：多条混合（一条成功一条重复拒绝）时整体判失败并汇总两条信息")
    void importUser_mixedSuccessAndFailure()
    {
        SysUser ok = importUser("ok01");
        SysUser dup = importUser("dup02");
        when(userMapper.selectUserByUserName("ok01")).thenReturn(null);
        when(userMapper.selectUserByUserName("dup02")).thenReturn(new SysUser());
        when(configService.selectConfigByKey("sys.user.initPassword")).thenReturn("Init@123");
        when(validator.validate(any())).thenReturn(Collections.<ConstraintViolation<Object>>emptySet());
        when(userMapper.insertUser(any())).thenReturn(1);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(() -> SecurityUtils.encryptPassword(anyString())).thenReturn("ENC");

            ServiceException ex = assertThrows(ServiceException.class,
                    () -> userService.importUser(List.of(ok, dup), false, "admin"));
            assertTrue(ex.getMessage().contains("dup02"));
            verify(userMapper).insertUser(any());
        }
    }
}
