package com.yu.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.common.constant.CacheConstants;
import com.yu.common.constant.UserConstants;
import com.yu.common.core.domain.entity.SysRole;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.redis.RedisCache;
import com.yu.common.exception.ServiceException;
import com.yu.common.utils.text.StringUtils;
import com.yu.brm.domain.BrmTeacher;
import com.yu.brm.facade.BrmCollaborationFacade;
import com.yu.system.domain.SysPost;
import com.yu.system.domain.SysUserPost;
import com.yu.system.domain.SysUserRole;
import com.yu.system.mapper.SysPostMapper;
import com.yu.system.mapper.SysRoleMapper;
import com.yu.system.mapper.SysUserMapper;
import com.yu.system.mapper.SysUserPostMapper;
import com.yu.system.mapper.SysUserRoleMapper;
import com.yu.system.service.impl.DataChangeAuditServiceImpl;
import com.yu.system.service.impl.SysConfigServiceImpl;
import com.yu.system.service.impl.SysDeptServiceImpl;

import jakarta.validation.Validator;

/**
 * 系统用户服务核心契约测试（G5 覆盖率爬坡 · V6.22）。
 *
 * <p>本类只覆盖<strong>无静态容器依赖</strong>的契约：缓存读穿/回填、唯一性判定、角色岗位分组、
 * 写操作的关联表联动、教师身份同步与删除清理。涉及 {@code SecurityUtils}/{@code SpringUtils}
 * 静态调用的 {@code checkUserDataScope}、{@code deleteUserByIds}、{@code importUser} 放到
 * {@link SysUserImportAndScopeTest}，避免在本类引入静态 mock。全部用例纯 Mockito，不启 Spring/Redis。</p>
 *
 * <p>断言重点是「缓存未命中才查库且命中后回填」「唯一性的自身更新豁免」「教师类用户写库时
 * brm_teacher 与 sys_user.identity_id 的双向一致性」这类静默劣化风险，而不是 getter/setter。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SysUserServiceImplTest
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

    private SysUser user(long userId, String userName)
    {
        SysUser u = new SysUser();
        u.setUserId(userId);
        u.setUserName(userName);
        return u;
    }

    private SysRole role(String name)
    {
        SysRole r = new SysRole();
        r.setRoleName(name);
        return r;
    }

    private SysPost post(String name)
    {
        SysPost p = new SysPost();
        p.setPostName(name);
        return p;
    }

    // ===== 缓存读穿 / 回填 =====

    @Test
    @DisplayName("按用户名查询：缓存命中直接返回，不查库不回填")
    void selectUserByUserName_cacheHit()
    {
        SysUser cached = user(1L, "teacher01");
        when(redisCache.getCacheObject(CacheConstants.SYS_USER_NAME_KEY + "teacher01")).thenReturn(cached);

        assertSame(cached, userService.selectUserByUserName("teacher01"));
        verify(userMapper, never()).selectUserByUserName(any());
        verify(redisCache, never()).setCacheObject(anyString(), any(), anyInt(), any());
    }

    @Test
    @DisplayName("按用户名查询：缓存未命中查库，命中后按过期分钟数回填")
    void selectUserByUserName_cacheMissLoadsAndBackfills()
    {
        SysUser db = user(2L, "student02");
        when(redisCache.getCacheObject(CacheConstants.SYS_USER_NAME_KEY + "student02")).thenReturn(null);
        when(userMapper.selectUserByUserName("student02")).thenReturn(db);

        assertSame(db, userService.selectUserByUserName("student02"));
        verify(redisCache).setCacheObject(eq(CacheConstants.SYS_USER_NAME_KEY + "student02"),
                eq(db), anyInt(), eq(TimeUnit.MINUTES));
    }

    @Test
    @DisplayName("按用户名查询：库中也不存在时不回填，返回 null")
    void selectUserByUserName_dbMissNoBackfill()
    {
        when(userMapper.selectUserByUserName("nobody")).thenReturn(null);

        assertNull(userService.selectUserByUserName("nobody"));
        verify(redisCache, never()).setCacheObject(anyString(), any(), anyInt(), any());
    }

    @Test
    @DisplayName("按ID查询：缓存命中不查库；未命中查库并回填ID键")
    void selectUserById_cacheHitAndMiss()
    {
        SysUser cached = user(9L, "cached");
        when(redisCache.getCacheObject(CacheConstants.SYS_USER_ID_KEY + 9L)).thenReturn(cached);
        assertSame(cached, userService.selectUserById(9L));
        verify(userMapper, never()).selectUserById(anyLong());

        SysUser db = user(10L, "loaded");
        when(redisCache.getCacheObject(CacheConstants.SYS_USER_ID_KEY + 10L)).thenReturn(null);
        when(userMapper.selectUserById(10L)).thenReturn(db);
        assertSame(db, userService.selectUserById(10L));
        verify(redisCache).setCacheObject(eq(CacheConstants.SYS_USER_ID_KEY + 10L), eq(db),
                anyInt(), eq(TimeUnit.MINUTES));
    }

    @Test
    @DisplayName("无缓存查询路径：直接透传 Mapper，完全不碰 Redis")
    void selectUserByUserNameWithoutCache_skipsRedis()
    {
        SysUser db = user(3L, "auth");
        when(userMapper.selectUserByUserName("auth")).thenReturn(db);

        assertSame(db, userService.selectUserByUserNameWithoutCache("auth"));
        verifyNoInteractions(redisCache);
    }

    @Test
    @DisplayName("分页/已分配/未分配列表：均原样透传 Mapper（DataScope 切面由 AOP 负责，单测只验委托）")
    void listQueries_delegateToMapper()
    {
        SysUser q = new SysUser();
        List<SysUser> normal = Collections.singletonList(user(1L, "a"));
        List<SysUser> allocated = Collections.singletonList(user(2L, "b"));
        List<SysUser> unallocated = Collections.singletonList(user(3L, "c"));
        when(userMapper.selectUserList(q)).thenReturn(normal);
        when(userMapper.selectAllocatedList(q)).thenReturn(allocated);
        when(userMapper.selectUnallocatedList(q)).thenReturn(unallocated);

        assertSame(normal, userService.selectUserList(q));
        assertSame(allocated, userService.selectAllocatedList(q));
        assertSame(unallocated, userService.selectUnallocatedList(q));
    }

    // ===== 角色 / 岗位分组 =====

    @Test
    @DisplayName("角色组：多角色名按逗号拼接，空集合返回空串")
    void selectUserRoleGroup_joinsOrEmpty()
    {
        when(roleMapper.selectRolesByUserName("u")).thenReturn(Arrays.asList(role("教务"), role("教师")));
        assertEquals("教务,教师", userService.selectUserRoleGroup("u"));

        when(roleMapper.selectRolesByUserName("empty")).thenReturn(Collections.emptyList());
        assertEquals(StringUtils.EMPTY, userService.selectUserRoleGroup("empty"));
    }

    @Test
    @DisplayName("岗位组：多岗位名按逗号拼接，空集合返回空串")
    void selectUserPostGroup_joinsOrEmpty()
    {
        when(postMapper.selectPostsByUserName("u")).thenReturn(Arrays.asList(post("辅导员"), post("授课")));
        assertEquals("辅导员,授课", userService.selectUserPostGroup("u"));

        when(postMapper.selectPostsByUserName("empty")).thenReturn(Collections.emptyList());
        assertEquals(StringUtils.EMPTY, userService.selectUserPostGroup("empty"));
    }

    // ===== 三类唯一性校验 =====

    @Test
    @DisplayName("用户名唯一：无既存、自身更新均判 UNIQUE；他人占用判 NOT_UNIQUE")
    void checkUserNameUnique_branches()
    {
        SysUser param = user(100L, "dup");
        when(userMapper.checkUserNameUnique("dup")).thenReturn(null);
        assertEquals(UserConstants.UNIQUE, userService.checkUserNameUnique(param));

        when(userMapper.checkUserNameUnique("dup")).thenReturn(user(100L, "dup"));
        assertEquals(UserConstants.UNIQUE, userService.checkUserNameUnique(param));

        when(userMapper.checkUserNameUnique("dup")).thenReturn(user(200L, "other"));
        assertEquals(UserConstants.NOT_UNIQUE, userService.checkUserNameUnique(param));
    }

    @Test
    @DisplayName("手机号唯一：新记录（userId 为空走 -1 哨兵）命中他人占用即不唯一")
    void checkPhoneUnique_newRecordConflict()
    {
        SysUser param = new SysUser();
        param.setPhonenumber("13800000001");
        when(userMapper.checkPhoneUnique("13800000001")).thenReturn(user(200L, "other"));
        assertFalse(userService.checkPhoneUnique(param));
    }

    @Test
    @DisplayName("邮箱唯一：无既存判 UNIQUE")
    void checkEmailUnique_noConflict()
    {
        SysUser param = user(5L, "u");
        param.setEmail("a@cjlu.edu.cn");
        when(userMapper.checkEmailUnique("a@cjlu.edu.cn")).thenReturn(null);
        assertTrue(userService.checkEmailUnique(param));
    }

    // ===== 操作保护 =====

    @Test
    @DisplayName("超级管理员（userId=1）禁止操作，普通用户放行")
    void checkUserAllowed_blocksAdminOnly()
    {
        assertThrows(ServiceException.class, () -> userService.checkUserAllowed(user(1L, "admin")));
        assertDoesNotThrow(() -> userService.checkUserAllowed(user(2L, "normal")));
    }

    @Test
    @DisplayName("userId 为空的保护检查直接放行，不抛 NPE")
    void checkUserAllowed_nullUserIdPasses()
    {
        assertDoesNotThrow(() -> userService.checkUserAllowed(new SysUser()));
    }

    // ===== 注册 / 状态 / 头像 / 登录信息 / 改资料 =====

    @Test
    @DisplayName("注册：插入成功返回 true，插入 0 行返回 false")
    void registerUser_reflectsRows()
    {
        when(userMapper.insertUser(any())).thenReturn(1, 0);
        assertTrue(userService.registerUser(new SysUser()));
        assertFalse(userService.registerUser(new SysUser()));
    }

    @Test
    @DisplayName("状态修改：正常/停用语义码放行，删除态或非法码拒绝且不触库")
    void updateUserStatus_validatesCode()
    {
        SysUser ok = user(7L, "u");
        ok.setStatus("0");
        when(userMapper.updateUserStatus(7L, "0")).thenReturn(1);
        assertEquals(1, userService.updateUserStatus(ok));
        verify(redisCache).deleteObject(CacheConstants.SYS_USER_ID_KEY + 7L);

        SysUser disable = user(7L, "u");
        disable.setStatus("1");
        when(userMapper.updateUserStatus(7L, "1")).thenReturn(1);
        assertEquals(1, userService.updateUserStatus(disable));

        SysUser deleted = user(7L, "u");
        deleted.setStatus("2");
        assertThrows(ServiceException.class, () -> userService.updateUserStatus(deleted));

        SysUser illegal = user(7L, "u");
        illegal.setStatus("X");
        assertThrows(ServiceException.class, () -> userService.updateUserStatus(illegal));
        verify(userMapper, times(2)).updateUserStatus(anyLong(), any());
    }

    @Test
    @DisplayName("状态修改影响 0 行：不清缓存")
    void updateUserStatus_zeroRowsNoCacheClear()
    {
        SysUser ok = user(8L, "u");
        ok.setStatus("0");
        when(userMapper.updateUserStatus(8L, "0")).thenReturn(0);
        assertEquals(0, userService.updateUserStatus(ok));
        verify(redisCache, never()).deleteObject(anyString());
    }

    @Test
    @DisplayName("头像更新：>0 行返回 true，否则 false")
    void updateUserAvatar_booleanByRows()
    {
        when(userMapper.updateUserAvatar(1L, "/a.png")).thenReturn(1);
        when(userMapper.updateUserAvatar(2L, "/b.png")).thenReturn(0);
        assertTrue(userService.updateUserAvatar(1L, "/a.png"));
        assertFalse(userService.updateUserAvatar(2L, "/b.png"));
    }

    @Test
    @DisplayName("登录信息更新：三参原样透传 Mapper")
    void updateLoginInfo_delegates()
    {
        Date now = new Date();
        userService.updateLoginInfo(4L, "10.0.0.1", now);
        verify(userMapper).updateLoginInfo(4L, "10.0.0.1", now);
    }

    @Test
    @DisplayName("修改基本资料：直接透传 updateUser")
    void updateUserProfile_delegates()
    {
        SysUser u = user(6L, "u");
        when(userMapper.updateUser(u)).thenReturn(1);
        assertEquals(1, userService.updateUserProfile(u));
    }

    // ===== 密码重置 =====

    @Test
    @DisplayName("实体重置密码：成功清 ID 缓存，0 行不清")
    void resetPwd_cacheOnSuccess()
    {
        SysUser u = user(11L, "u");
        u.setPassword("new-pwd");
        when(userMapper.resetUserPwd(11L, "new-pwd")).thenReturn(1);
        assertEquals(1, userService.resetPwd(u));
        verify(redisCache).deleteObject(CacheConstants.SYS_USER_ID_KEY + 11L);

        when(userMapper.resetUserPwd(12L, "x")).thenReturn(0);
        SysUser u2 = user(12L, "u2");
        u2.setPassword("x");
        assertEquals(0, userService.resetPwd(u2));
    }

    @Test
    @DisplayName("双参重置密码：原样透传，不额外清缓存（由调用方决定）")
    void resetUserPwd_plainDelegate()
    {
        when(userMapper.resetUserPwd(13L, "raw")).thenReturn(1);
        assertEquals(1, userService.resetUserPwd(13L, "raw"));
    }

    // ===== 角色 / 岗位关联写入 =====

    @Test
    @DisplayName("授权角色：先删旧关联再批量写新关联")
    void insertUserAuth_deleteThenInsert()
    {
        Long[] roleIds = { 1L, 2L };
        userService.insertUserAuth(20L, roleIds);

        verify(userRoleMapper).deleteUserRoleByUserId(20L);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<SysUserRole>> captor = ArgumentCaptor.forClass(List.class);
        verify(userRoleMapper).batchUserRole(captor.capture());
        List<SysUserRole> rows = captor.getValue();
        assertEquals(2, rows.size());
        assertEquals(20L, rows.get(0).getUserId());
        assertEquals(1L, rows.get(0).getRoleId());
        assertEquals(2L, rows.get(1).getRoleId());
    }

    @Test
    @DisplayName("角色关联：空数组不触发批量写入")
    void insertUserRole_emptySkipsBatch()
    {
        userService.insertUserRole(21L, new Long[0]);
        userService.insertUserRole(21L, null);
        verify(userRoleMapper, never()).batchUserRole(any());
    }

    @Test
    @DisplayName("岗位关联：非空数组批量写入且行内 userId/postId 正确；空数组跳过")
    void insertUserPost_batchAndSkip()
    {
        SysUser u = user(22L, "u");
        u.setPostIds(new Long[] { 3L, 4L });
        userService.insertUserPost(u);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<SysUserPost>> captor = ArgumentCaptor.forClass(List.class);
        verify(userPostMapper).batchUserPost(captor.capture());
        List<SysUserPost> rows = captor.getValue();
        assertEquals(2, rows.size());
        assertEquals(22L, rows.get(1).getUserId());
        assertEquals(4L, rows.get(1).getPostId());

        SysUser noPosts = user(23L, "u2");
        userService.insertUserPost(noPosts);
        verify(userPostMapper, times(1)).batchUserPost(any());
    }

    // ===== 新增 / 删除与教师身份联动 =====

    @Test
    @DisplayName("新增教师类用户：写用户/岗位/角色后建教师档案并回写 identity_id")
    void insertUser_teacherSyncsIdentity()
    {
        SysUser teacher = user(30L, "T001");
        teacher.setUserCategory("teacher");
        teacher.setTeacherCode("T001");
        teacher.setNickName("王老师");
        teacher.setRoleIds(new Long[] { 2L });
        when(userMapper.insertUser(teacher)).thenReturn(1);
        when(brmTeacherService.insertBrmTeacher(any(BrmTeacher.class))).thenAnswer(inv -> {
            inv.getArgument(0, BrmTeacher.class).setTeacherId(99L);
            return 1;
        });

        int rows = userService.insertUser(teacher);

        assertEquals(1, rows);
        ArgumentCaptor<BrmTeacher> tCaptor = ArgumentCaptor.forClass(BrmTeacher.class);
        verify(brmTeacherService).insertBrmTeacher(tCaptor.capture());
        BrmTeacher built = tCaptor.getValue();
        assertEquals(30L, built.getUserId());
        assertEquals("T001", built.getTeacherCode());
        assertEquals("王老师", built.getTeacherName());
        // 回写 identity_id 的更新语句必须携带新教师主键
        ArgumentCaptor<SysUser> uCaptor = ArgumentCaptor.forClass(SysUser.class);
        verify(userMapper).updateUser(uCaptor.capture());
        assertEquals(30L, uCaptor.getValue().getUserId());
        assertEquals(99L, uCaptor.getValue().getIdentityId());
    }

    @Test
    @DisplayName("新增非教师用户：不触达教师服务")
    void insertUser_studentSkipsTeacher()
    {
        SysUser student = user(31L, "S001");
        student.setUserCategory("student");
        when(userMapper.insertUser(student)).thenReturn(1);

        assertEquals(1, userService.insertUser(student));
        verifyNoInteractions(brmTeacherService);
        verify(userMapper, never()).updateUser(any());
    }

    @Test
    @DisplayName("新增教师但工号为空：跳过教师档案同步")
    void insertUser_teacherWithoutCodeSkips()
    {
        SysUser teacher = user(32L, "T002");
        teacher.setUserCategory("teacher");
        teacher.setTeacherCode("  ");
        when(userMapper.insertUser(teacher)).thenReturn(1);

        userService.insertUser(teacher);
        verifyNoInteractions(brmTeacherService);
    }

    @Test
    @DisplayName("删除教师类用户：先删教师档案，再清角色/岗位关联，最后删用户")
    void deleteUserById_teacherCascade()
    {
        SysUser teacher = user(40L, "T010");
        teacher.setUserCategory("teacher");
        teacher.setIdentityId(77L);
        when(userMapper.selectUserById(40L)).thenReturn(teacher);
        when(userMapper.deleteUserById(40L)).thenReturn(1);

        assertEquals(1, userService.deleteUserById(40L));

        verify(brmTeacherService).deleteBrmTeacherByTeacherId(77L);
        verify(userRoleMapper).deleteUserRoleByUserId(40L);
        verify(userPostMapper).deleteUserPostByUserId(40L);
        verify(userMapper).deleteUserById(40L);
    }

    @Test
    @DisplayName("删除普通/不存在用户：不触达教师服务，仍清关联表")
    void deleteUserById_nonTeacherNoTeacherCall()
    {
        when(userMapper.selectUserById(41L)).thenReturn(null);
        when(userMapper.deleteUserById(41L)).thenReturn(1);

        userService.deleteUserById(41L);

        verifyNoInteractions(brmTeacherService);
        verify(userRoleMapper).deleteUserRoleByUserId(41L);
        verify(userPostMapper).deleteUserPostByUserId(41L);
    }

    @Test
    @DisplayName("更新教师且已有 identityId：走教师更新分支，不新建档案")
    void updateUser_teacherExistingIdentityUpdates()
    {
        SysUser old = user(50L, "T020");
        old.setUserCategory("teacher");
        old.setIdentityId(88L);
        when(userMapper.selectUserById(50L)).thenReturn(old);
        when(userMapper.updateUser(any())).thenReturn(1);

        SysUser upd = user(50L, "T020");
        upd.setUserCategory("teacher");
        upd.setNickName("改名教师");
        int rows = userService.updateUser(upd);

        assertEquals(1, rows);
        ArgumentCaptor<BrmTeacher> captor = ArgumentCaptor.forClass(BrmTeacher.class);
        verify(brmTeacherService).updateBrmTeacher(captor.capture());
        assertEquals(88L, captor.getValue().getTeacherId());
        verify(brmTeacherService, never()).insertBrmTeacher(any());
    }

    @Test
    @DisplayName("更新教师但库中无 identityId：走教师新建分支并把新教师主键回写到用户")
    void updateUser_teacherWithoutIdentityInsertsAndBackfills()
    {
        SysUser old = user(52L, "T022");
        old.setUserCategory("teacher");
        // 既存用户没有 identityId，应触发新建而不是更新
        when(userMapper.selectUserById(52L)).thenReturn(old);
        when(userMapper.updateUser(any())).thenReturn(1);
        org.mockito.Mockito.doAnswer(inv -> {
            inv.getArgument(0, BrmTeacher.class).setTeacherId(101L);
            return 1;
        }).when(brmTeacherService).insertBrmTeacher(any(BrmTeacher.class));

        SysUser upd = user(52L, "T022");
        upd.setUserCategory("teacher");
        upd.setNickName("新教师");
        int rows = userService.updateUser(upd);

        assertEquals(1, rows);
        verify(brmTeacherService).insertBrmTeacher(any(BrmTeacher.class));
        verify(brmTeacherService, never()).updateBrmTeacher(any());
        assertEquals(101L, upd.getIdentityId());
    }

    @Test
    @DisplayName("用户由教师改为其他类别且旧身份存在：删除教师档案并清空 identityId")
    void updateUser_categoryChangeRemovesTeacher()
    {
        SysUser old = user(51L, "T021");
        old.setUserCategory("teacher");
        old.setIdentityId(66L);
        when(userMapper.selectUserById(51L)).thenReturn(old);
        when(userMapper.updateUser(any())).thenReturn(1);

        SysUser upd = user(51L, "T021");
        upd.setUserCategory("admin");
        userService.updateUser(upd);

        verify(brmTeacherService).deleteBrmTeacherByTeacherId(66L);
        assertNull(upd.getIdentityId());
    }
}
