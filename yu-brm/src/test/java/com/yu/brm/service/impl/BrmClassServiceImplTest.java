package com.yu.brm.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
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
import com.yu.brm.mapper.BrmClassMapper;

/**
 * 班级服务测试（G5 覆盖率爬坡 · V6.26 · yu-brm）。
 *
 * <p>薄 CRUD 服务：查询纯委托、写操作只补时间戳、删除透传。纯 Mockito，不启容器。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BrmClassServiceImplTest
{
    @Mock
    private BrmClassMapper brmClassMapper;

    @InjectMocks
    private BrmClassServiceImpl classService;

    private BrmClass clazz(Long id)
    {
        BrmClass c = new BrmClass();
        c.setClassId(id);
        return c;
    }

    @Test
    @DisplayName("只读方法：主键与列表查询原样透传")
    void readMethods_delegate()
    {
        BrmClass one = clazz(1L);
        when(brmClassMapper.selectBrmClassByClassId(1L)).thenReturn(one);
        when(brmClassMapper.selectBrmClassList(any())).thenReturn(Collections.singletonList(one));

        assertSame(one, classService.selectBrmClassByClassId(1L));
        assertEquals(1, classService.selectBrmClassList(new BrmClass()).size());
    }

    @Test
    @DisplayName("新增/修改：补齐创建/更新时间并透传 Mapper")
    void insertAndUpdate_setTimestamps()
    {
        BrmClass c = clazz(null);
        when(brmClassMapper.insertBrmClass(c)).thenReturn(1);
        assertEquals(1, classService.insertBrmClass(c));
        assertTrue(c.getCreateTime() != null);

        BrmClass u = clazz(2L);
        when(brmClassMapper.updateBrmClass(u)).thenReturn(1);
        assertEquals(1, classService.updateBrmClass(u));
        assertTrue(u.getUpdateTime() != null);
    }

    @Test
    @DisplayName("删除：单个与批量删除原样透传")
    void delete_delegates()
    {
        when(brmClassMapper.deleteBrmClassByClassId(1L)).thenReturn(1);
        Long[] ids = { 1L, 2L };
        when(brmClassMapper.deleteBrmClassByClassIds(ids)).thenReturn(2);

        assertEquals(1, classService.deleteBrmClassByClassId(1L));
        assertEquals(2, classService.deleteBrmClassByClassIds(ids));
        verify(brmClassMapper).deleteBrmClassByClassId(1L);
    }
}
