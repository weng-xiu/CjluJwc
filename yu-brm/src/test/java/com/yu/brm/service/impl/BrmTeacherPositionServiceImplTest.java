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

import com.yu.brm.domain.BrmTeacherPosition;
import com.yu.brm.mapper.BrmTeacherPositionMapper;

/**
 * 教师任职信息服务测试（G5 覆盖率爬坡 · V6.26 · yu-brm）。
 *
 * <p>薄 CRUD 服务：查询纯委托、写操作只补时间戳、删除透传。纯 Mockito，不启容器。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BrmTeacherPositionServiceImplTest
{
    @Mock
    private BrmTeacherPositionMapper brmTeacherPositionMapper;

    @InjectMocks
    private BrmTeacherPositionServiceImpl teacherPositionService;

    private BrmTeacherPosition position(Long id)
    {
        BrmTeacherPosition p = new BrmTeacherPosition();
        p.setPosId(id);
        return p;
    }

    @Test
    @DisplayName("只读方法：主键与列表查询原样透传")
    void readMethods_delegate()
    {
        BrmTeacherPosition one = position(1L);
        when(brmTeacherPositionMapper.selectBrmTeacherPositionByPosId(1L)).thenReturn(one);
        when(brmTeacherPositionMapper.selectBrmTeacherPositionList(any()))
                .thenReturn(Collections.singletonList(one));

        assertSame(one, teacherPositionService.selectBrmTeacherPositionByPosId(1L));
        assertEquals(1, teacherPositionService.selectBrmTeacherPositionList(new BrmTeacherPosition()).size());
    }

    @Test
    @DisplayName("新增/修改：补齐创建/更新时间并透传 Mapper")
    void insertAndUpdate_setTimestamps()
    {
        BrmTeacherPosition p = position(null);
        when(brmTeacherPositionMapper.insertBrmTeacherPosition(p)).thenReturn(1);
        assertEquals(1, teacherPositionService.insertBrmTeacherPosition(p));
        assertTrue(p.getCreateTime() != null);

        BrmTeacherPosition u = position(2L);
        when(brmTeacherPositionMapper.updateBrmTeacherPosition(u)).thenReturn(1);
        assertEquals(1, teacherPositionService.updateBrmTeacherPosition(u));
        assertTrue(u.getUpdateTime() != null);
    }

    @Test
    @DisplayName("删除：单个与批量删除原样透传")
    void delete_delegates()
    {
        when(brmTeacherPositionMapper.deleteBrmTeacherPositionByPosId(1L)).thenReturn(1);
        Long[] ids = { 1L, 2L };
        when(brmTeacherPositionMapper.deleteBrmTeacherPositionByPosIds(ids)).thenReturn(2);

        assertEquals(1, teacherPositionService.deleteBrmTeacherPositionByPosId(1L));
        assertEquals(2, teacherPositionService.deleteBrmTeacherPositionByPosIds(ids));
        verify(brmTeacherPositionMapper).deleteBrmTeacherPositionByPosId(1L);
    }
}
