package com.yu.brm.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.brm.domain.BrmClass;
import com.yu.brm.domain.BrmMajor;
import com.yu.brm.mapper.BrmClassMapper;
import com.yu.brm.mapper.BrmMajorMapper;
import com.yu.common.exception.ServiceException;

/**
 * 专业服务测试（G5 覆盖率爬坡 · V6.23 · yu-brm）。
 *
 * <p>核心规则是删除前的班级占用守卫——专业下仍挂班级时物理删除会造成班级外键悬空。
 * 写操作只补时间戳，查询纯委托。纯 Mockito，不启容器。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BrmMajorServiceImplTest
{
    @Mock
    private BrmMajorMapper brmMajorMapper;

    @Mock
    private BrmClassMapper brmClassMapper;

    @InjectMocks
    private BrmMajorServiceImpl majorService;

    private BrmMajor major(Long id)
    {
        BrmMajor m = new BrmMajor();
        m.setMajorId(id);
        return m;
    }

    @Test
    @DisplayName("只读方法：主键与列表查询原样透传")
    void readMethods_delegate()
    {
        BrmMajor one = major(1L);
        when(brmMajorMapper.selectBrmMajorByMajorId(1L)).thenReturn(one);
        when(brmMajorMapper.selectBrmMajorList(any())).thenReturn(Collections.singletonList(one));

        assertSame(one, majorService.selectBrmMajorByMajorId(1L));
        assertEquals(1, majorService.selectBrmMajorList(new BrmMajor()).size());
    }

    @Test
    @DisplayName("新增/修改：补齐创建/更新时间并透传 Mapper")
    void insertAndUpdate_setTimestamps()
    {
        BrmMajor m = major(null);
        when(brmMajorMapper.insertBrmMajor(m)).thenReturn(1);
        assertEquals(1, majorService.insertBrmMajor(m));
        assertTrue(m.getCreateTime() != null);

        BrmMajor u = major(2L);
        when(brmMajorMapper.updateBrmMajor(u)).thenReturn(1);
        assertEquals(1, majorService.updateBrmMajor(u));
        assertTrue(u.getUpdateTime() != null);
    }

    @Test
    @DisplayName("删除单个：专业下无班级时放行删除")
    void deleteById_noClassSucceeds()
    {
        when(brmClassMapper.selectBrmClassList(any())).thenReturn(Collections.emptyList());
        when(brmMajorMapper.deleteBrmMajorByMajorId(1L)).thenReturn(1);

        assertEquals(1, majorService.deleteBrmMajorByMajorId(1L));
        verify(brmMajorMapper).deleteBrmMajorByMajorId(1L);
    }

    @Test
    @DisplayName("删除单个：专业下仍有班级，抛业务异常且不删除")
    void deleteById_hasClassBlocks()
    {
        when(brmClassMapper.selectBrmClassList(any()))
                .thenReturn(Collections.singletonList(new BrmClass()));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> majorService.deleteBrmMajorByMajorId(1L));
        assertTrue(ex.getMessage().contains("班级"));
        verify(brmMajorMapper, never()).deleteBrmMajorByMajorId(any());
    }

    @Test
    @DisplayName("批量删除：全部无班级时透传数组删除")
    void deleteByIds_allCleanSucceeds()
    {
        when(brmClassMapper.selectBrmClassList(any())).thenReturn(Collections.emptyList());
        Long[] ids = { 1L, 2L };
        when(brmMajorMapper.deleteBrmMajorByMajorIds(ids)).thenReturn(2);

        assertEquals(2, majorService.deleteBrmMajorByMajorIds(ids));
    }

    @Test
    @DisplayName("批量删除：某个专业下有班级，前置循环即中断，不执行批量删除")
    void deleteByIds_occupiedAborts()
    {
        // 第一个专业无班级，第二个有班级
        when(brmClassMapper.selectBrmClassList(any())).thenAnswer(inv -> {
            BrmClass q = inv.getArgument(0);
            return Long.valueOf(2L).equals(q.getMajorId())
                    ? Collections.singletonList(new BrmClass())
                    : Collections.emptyList();
        });

        assertThrows(ServiceException.class,
                () -> majorService.deleteBrmMajorByMajorIds(new Long[] { 1L, 2L }));
        verify(brmMajorMapper, never()).deleteBrmMajorByMajorIds(any());
    }
}
