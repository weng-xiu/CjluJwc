package com.yu.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.common.constant.CacheConstants;
import com.yu.common.constant.UserConstants;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.redis.RedisCache;
import com.yu.common.exception.ServiceException;
import com.yu.system.domain.SysTeacherLink;
import com.yu.system.mapper.SysTeacherLinkMapper;
import com.yu.system.mapper.SysUserMapper;

/**
 * 教师账号关联服务测试（G5 覆盖率爬坡 · yu-system）。
 *
 * <p>关联写操作在同一事务内既要落 {@code sys_teacher_link}，又要把 {@code sys_user} 的
 * userCategory/identityId 同步过去并清缓存；任一步漏做都会让「账号 ↔ 教师」身份漂移。
 * 本类用纯 Mockito 锁定三个写路径的联动顺序与失败短路，不启动 Spring/Redis 容器。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
class SysTeacherLinkServiceImplTest
{
    @Mock
    private SysTeacherLinkMapper teacherLinkMapper;

    @Mock
    private SysUserMapper userMapper;

    @Mock
    private RedisCache redisCache;

    @InjectMocks
    private SysTeacherLinkServiceImpl teacherLinkService;

    private SysTeacherLink link(Long userId, Long teacherId)
    {
        SysTeacherLink link = new SysTeacherLink();
        link.setLinkId(7L);
        link.setUserId(userId);
        link.setTeacherId(teacherId);
        link.setTeacherCode("T" + teacherId);
        return link;
    }

    @Test
    @DisplayName("只读查询：按主键/用户ID/列表均原样透传 Mapper")
    void readMethods_delegateToMapper()
    {
        SysTeacherLink byId = link(100L, 200L);
        when(teacherLinkMapper.selectTeacherLinkById(7L)).thenReturn(byId);
        when(teacherLinkMapper.selectTeacherLinkByUserId(100L)).thenReturn(byId);
        when(teacherLinkMapper.selectTeacherLinkList(any())).thenReturn(java.util.Collections.singletonList(byId));

        assertSame(byId, teacherLinkService.selectTeacherLinkById(7L));
        assertSame(byId, teacherLinkService.selectTeacherLinkByUserId(100L));
        assertEquals(1, teacherLinkService.selectTeacherLinkList(new SysTeacherLink()).size());
    }

    @Test
    @DisplayName("唯一性校验：无既存关联时返回 UNIQUE")
    void checkUserTeacherUnique_noExisting()
    {
        when(teacherLinkMapper.checkUserTeacherUnique(100L)).thenReturn(null);

        assertEquals(UserConstants.UNIQUE, teacherLinkService.checkUserTeacherUnique(link(100L, 200L)));
    }

    @Test
    @DisplayName("唯一性校验：既存关联属于同一用户（自身更新场景）仍判 UNIQUE")
    void checkUserTeacherUnique_sameUser()
    {
        SysTeacherLink existing = link(100L, 200L);
        when(teacherLinkMapper.checkUserTeacherUnique(100L)).thenReturn(existing);

        assertEquals(UserConstants.UNIQUE, teacherLinkService.checkUserTeacherUnique(link(100L, 200L)));
    }

    @Test
    @DisplayName("唯一性校验：既存关联属于别的用户，判 NOT_UNIQUE")
    void checkUserTeacherUnique_otherUser()
    {
        SysTeacherLink existing = link(999L, 200L);
        when(teacherLinkMapper.checkUserTeacherUnique(100L)).thenReturn(existing);

        assertEquals(UserConstants.NOT_UNIQUE, teacherLinkService.checkUserTeacherUnique(link(100L, 200L)));
        assertFalse(teacherLinkService.checkUserTeacherUnique(link(100L, 200L)));
    }

    @Test
    @DisplayName("唯一性校验：入参 userId 为 null 按 -1 哨兵处理，既存他人关联即不唯一")
    void checkUserTeacherUnique_nullUserId()
    {
        SysTeacherLink existing = link(999L, 200L);
        SysTeacherLink param = link(null, 200L);
        when(teacherLinkMapper.checkUserTeacherUnique(null)).thenReturn(existing);

        assertFalse(teacherLinkService.checkUserTeacherUnique(param));
    }

    @Test
    @DisplayName("新增关联：重复关联被拒绝，不触库")
    void insertTeacherLink_duplicateRejected()
    {
        SysTeacherLink param = link(100L, 200L);
        SysTeacherLink existing = link(999L, 200L);
        when(teacherLinkMapper.checkUserTeacherUnique(100L)).thenReturn(existing);

        ServiceException ex = assertThrows(ServiceException.class,
                () -> teacherLinkService.insertTeacherLink(param));
        assertTrue(ex.getMessage().contains("不可重复关联"));
        verify(teacherLinkMapper, never()).insertTeacherLink(any());
        verifyNoInteractions(userMapper, redisCache);
    }

    @Test
    @DisplayName("新增关联成功：同步 sys_user 身份字段并清两处缓存")
    void insertTeacherLink_successSyncsUserAndCache()
    {
        SysTeacherLink param = link(100L, 200L);
        when(teacherLinkMapper.checkUserTeacherUnique(100L)).thenReturn(null);
        when(teacherLinkMapper.insertTeacherLink(param)).thenReturn(1);
        SysUser cachedUser = new SysUser();
        cachedUser.setUserName("teacher01");
        when(userMapper.selectUserById(100L)).thenReturn(cachedUser);

        int rows = teacherLinkService.insertTeacherLink(param);

        assertEquals(1, rows);
        ArgumentCaptor<SysUser> userCaptor = ArgumentCaptor.forClass(SysUser.class);
        verify(userMapper).updateUser(userCaptor.capture());
        SysUser synced = userCaptor.getValue();
        assertEquals(100L, synced.getUserId());
        assertEquals("teacher", synced.getUserCategory());
        assertEquals(200L, synced.getIdentityId());
        assertEquals("active", synced.getAccountStatus());
        verify(redisCache).deleteObject(CacheConstants.SYS_USER_ID_KEY + 100L);
        verify(redisCache).deleteObject(CacheConstants.SYS_USER_NAME_KEY + "teacher01");
    }

    @Test
    @DisplayName("新增关联 Mapper 返回 0：不做用户同步与缓存清理")
    void insertTeacherLink_zeroRowsSkipsSideEffects()
    {
        SysTeacherLink param = link(100L, 200L);
        when(teacherLinkMapper.checkUserTeacherUnique(100L)).thenReturn(null);
        when(teacherLinkMapper.insertTeacherLink(param)).thenReturn(0);

        assertEquals(0, teacherLinkService.insertTeacherLink(param));
        verify(userMapper, never()).updateUser(any());
        verifyNoInteractions(redisCache);
    }

    @Test
    @DisplayName("修改关联成功：仅同步 identityId，并按用户清缓存")
    void updateTeacherLink_success()
    {
        SysTeacherLink param = link(100L, 201L);
        when(teacherLinkMapper.updateTeacherLink(param)).thenReturn(1);
        SysUser cachedUser = new SysUser();
        cachedUser.setUserName("teacher01");
        when(userMapper.selectUserById(100L)).thenReturn(cachedUser);

        assertEquals(1, teacherLinkService.updateTeacherLink(param));

        ArgumentCaptor<SysUser> userCaptor = ArgumentCaptor.forClass(SysUser.class);
        verify(userMapper).updateUser(userCaptor.capture());
        assertEquals(201L, userCaptor.getValue().getIdentityId());
        assertEquals(100L, userCaptor.getValue().getUserId());
        verify(redisCache).deleteObject(eq(CacheConstants.SYS_USER_ID_KEY + 100L));
    }

    @Test
    @DisplayName("修改关联影响 0 行：不产生副作用")
    void updateTeacherLink_zeroRows()
    {
        SysTeacherLink param = link(100L, 201L);
        when(teacherLinkMapper.updateTeacherLink(param)).thenReturn(0);

        assertEquals(0, teacherLinkService.updateTeacherLink(param));
        verify(userMapper, never()).updateUser(any());
        verifyNoInteractions(redisCache);
    }

    @Test
    @DisplayName("删除不存在的关联：抛业务异常，不删除")
    void deleteTeacherLink_notFound()
    {
        when(teacherLinkMapper.selectTeacherLinkById(7L)).thenReturn(null);

        assertThrows(ServiceException.class, () -> teacherLinkService.deleteTeacherLinkById(7L));
        verify(teacherLinkMapper, never()).deleteTeacherLinkById(any());
    }

    @Test
    @DisplayName("删除关联成功：清空 sys_user 的身份字段并清缓存")
    void deleteTeacherLink_successClearsIdentity()
    {
        SysTeacherLink existing = link(100L, 200L);
        existing.setLinkId(7L);
        when(teacherLinkMapper.selectTeacherLinkById(7L)).thenReturn(existing);
        when(teacherLinkMapper.deleteTeacherLinkById(7L)).thenReturn(1);
        SysUser cachedUser = new SysUser();
        cachedUser.setUserName("teacher01");
        when(userMapper.selectUserById(100L)).thenReturn(cachedUser);

        assertEquals(1, teacherLinkService.deleteTeacherLinkById(7L));

        ArgumentCaptor<SysUser> userCaptor = ArgumentCaptor.forClass(SysUser.class);
        verify(userMapper).updateUser(userCaptor.capture());
        SysUser cleared = userCaptor.getValue();
        assertEquals(100L, cleared.getUserId());
        // 身份字段必须显式置空，而不是保留旧教师身份
        assertEquals(null, cleared.getIdentityId());
        assertEquals(null, cleared.getUserCategory());
        verify(redisCache).deleteObject(CacheConstants.SYS_USER_ID_KEY + 100L);
        verify(redisCache).deleteObject(CacheConstants.SYS_USER_NAME_KEY + "teacher01");
    }

    @Test
    @DisplayName("删除关联 Mapper 返回 0：不做用户侧清理")
    void deleteTeacherLink_zeroRows()
    {
        SysTeacherLink existing = link(100L, 200L);
        when(teacherLinkMapper.selectTeacherLinkById(7L)).thenReturn(existing);
        when(teacherLinkMapper.deleteTeacherLinkById(7L)).thenReturn(0);

        assertEquals(0, teacherLinkService.deleteTeacherLinkById(7L));
        verify(userMapper, never()).updateUser(any());
        verifyNoInteractions(redisCache);
    }

    @Test
    @DisplayName("清缓存时用户查不到或无用户名：只清 ID 键，不拼空用户名键")
    void clearUserCache_userMissingSkipsNameKey()
    {
        SysTeacherLink param = link(100L, 201L);
        when(teacherLinkMapper.updateTeacherLink(param)).thenReturn(1);
        when(userMapper.selectUserById(100L)).thenReturn(null);

        teacherLinkService.updateTeacherLink(param);

        verify(redisCache).deleteObject(CacheConstants.SYS_USER_ID_KEY + 100L);
        verify(redisCache, never()).deleteObject(CacheConstants.SYS_USER_NAME_KEY + "null");
    }
}
