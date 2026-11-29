package com.yu.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.common.exception.ServiceException;
import com.yu.system.domain.SysPost;
import com.yu.system.mapper.SysPostMapper;
import com.yu.system.mapper.SysUserPostMapper;

/**
 * 岗位服务契约测试：唯一性判定、分配占用保护与 Mapper 委托。
 */
@ExtendWith(MockitoExtension.class)
class SysPostServiceImplTest
{
    @Mock
    private SysPostMapper postMapper;

    @Mock
    private SysUserPostMapper userPostMapper;

    @InjectMocks
    private SysPostServiceImpl service;

    @Test
    @DisplayName("查询与单条 CRUD 原样委托 Mapper")
    void queriesAndCrud_delegate()
    {
        SysPost post = post(7L, "教学秘书", "TEACH_SECRETARY");
        List<SysPost> rows = List.of(post);
        when(postMapper.selectPostList(any())).thenReturn(rows);
        when(postMapper.selectPostAll()).thenReturn(rows);
        when(postMapper.selectPostById(7L)).thenReturn(post);
        when(postMapper.selectPostListByUserId(9L)).thenReturn(List.of(7L));
        when(postMapper.insertPost(post)).thenReturn(1);
        when(postMapper.updatePost(post)).thenReturn(1);
        when(postMapper.deletePostById(7L)).thenReturn(1);
        when(userPostMapper.countUserPostById(7L)).thenReturn(2);

        assertSame(rows, service.selectPostList(post));
        assertSame(rows, service.selectPostAll());
        assertSame(post, service.selectPostById(7L));
        assertEquals(List.of(7L), service.selectPostListByUserId(9L));
        assertEquals(1, service.insertPost(post));
        assertEquals(1, service.updatePost(post));
        assertEquals(1, service.deletePostById(7L));
        assertEquals(2, service.countUserPostById(7L));
    }

    @Test
    @DisplayName("岗位名称唯一性：新增无冲突、命中其他记录冲突、修改自身唯一")
    void checkNameUnique_allBranches()
    {
        SysPost added = post(null, "教学秘书", "TEACH_SECRETARY");
        when(postMapper.checkPostNameUnique("教学秘书")).thenReturn(null);
        assertTrue(service.checkPostNameUnique(added));

        when(postMapper.checkPostNameUnique("教学秘书")).thenReturn(post(8L, "教学秘书", "TEACH_SECRETARY"));
        assertFalse(service.checkPostNameUnique(added));

        added.setPostId(8L);
        assertTrue(service.checkPostNameUnique(added));
    }

    @Test
    @DisplayName("岗位编码唯一性：新增无冲突、命中其他记录冲突、修改自身唯一")
    void checkCodeUnique_allBranches()
    {
        SysPost added = post(null, "教学秘书", "TEACH_SECRETARY");
        when(postMapper.checkPostCodeUnique("TEACH_SECRETARY")).thenReturn(null);
        assertTrue(service.checkPostCodeUnique(added));

        when(postMapper.checkPostCodeUnique("TEACH_SECRETARY")).thenReturn(post(8L, "其他岗位", "TEACH_SECRETARY"));
        assertFalse(service.checkPostCodeUnique(added));

        added.setPostId(8L);
        assertTrue(service.checkPostCodeUnique(added));
    }

    @Test
    @DisplayName("批量删除：未被用户占用时逐条检查后删除")
    void deleteByIds_unassigned()
    {
        Long[] ids = { 7L, 8L };
        when(postMapper.selectPostById(7L)).thenReturn(post(7L, "教学秘书", "TEACH_SECRETARY"));
        when(postMapper.selectPostById(8L)).thenReturn(post(8L, "教务干事", "ACADEMIC_OFFICER"));
        when(userPostMapper.countUserPostById(7L)).thenReturn(0);
        when(userPostMapper.countUserPostById(8L)).thenReturn(0);
        when(postMapper.deletePostByIds(ids)).thenReturn(2);

        assertEquals(2, service.deletePostByIds(ids));
        verify(postMapper).deletePostByIds(ids);
    }

    @Test
    @DisplayName("批量删除：任一岗位已分配则拒绝整批删除")
    void deleteByIds_assignedRejectsBatch()
    {
        Long[] ids = { 7L, 8L };
        when(postMapper.selectPostById(7L)).thenReturn(post(7L, "教学秘书", "TEACH_SECRETARY"));
        when(userPostMapper.countUserPostById(7L)).thenReturn(1);

        ServiceException exception = assertThrows(ServiceException.class, () -> service.deletePostByIds(ids));
        assertEquals("教学秘书已分配,不能删除", exception.getMessage());
        verify(postMapper, never()).deletePostByIds(any());
    }

    private static SysPost post(Long id, String name, String code)
    {
        SysPost post = new SysPost();
        post.setPostId(id);
        post.setPostName(name);
        post.setPostCode(code);
        return post;
    }
}
