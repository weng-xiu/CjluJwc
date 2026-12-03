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

import com.yu.brm.domain.BrmClassroom;
import com.yu.brm.domain.BrmClassroomType;
import com.yu.brm.mapper.BrmClassroomMapper;
import com.yu.brm.mapper.BrmClassroomTypeMapper;
import com.yu.common.exception.ServiceException;

/**
 * 教室类型服务测试（G5 覆盖率爬坡 · V6.25 · yu-brm）。
 *
 * <p>锁定真实业务规则：类型名称列表判重（新增拒绝、更新排除自身）、删除前的教室占用守卫
 * （批量删除前置循环遇占用即中断）。纯 Mockito，不启容器。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BrmClassroomTypeServiceImplTest
{
    @Mock
    private BrmClassroomTypeMapper brmClassroomTypeMapper;

    @Mock
    private BrmClassroomMapper brmClassroomMapper;

    @InjectMocks
    private BrmClassroomTypeServiceImpl classroomTypeService;

    private BrmClassroomType type(Long id, String name)
    {
        BrmClassroomType t = new BrmClassroomType();
        t.setTypeId(id);
        t.setTypeName(name);
        return t;
    }

    @Test
    @DisplayName("只读方法：主键与列表查询原样透传")
    void readMethods_delegate()
    {
        BrmClassroomType one = type(1L, "多媒体");
        when(brmClassroomTypeMapper.selectBrmClassroomTypeByTypeId(1L)).thenReturn(one);
        when(brmClassroomTypeMapper.selectBrmClassroomTypeList(any()))
                .thenReturn(Collections.singletonList(one));

        assertSame(one, classroomTypeService.selectBrmClassroomTypeByTypeId(1L));
        assertEquals(1, classroomTypeService.selectBrmClassroomTypeList(new BrmClassroomType()).size());
    }

    @Test
    @DisplayName("新增：无同名类型时补创建时间并插入")
    void insert_uniqueName_succeeds()
    {
        BrmClassroomType t = type(null, "多媒体");
        when(brmClassroomTypeMapper.selectBrmClassroomTypeList(any())).thenReturn(Collections.emptyList());
        when(brmClassroomTypeMapper.insertBrmClassroomType(t)).thenReturn(1);

        assertEquals(1, classroomTypeService.insertBrmClassroomType(t));
        assertTrue(t.getCreateTime() != null);
    }

    @Test
    @DisplayName("新增：名称已存在抛业务异常且不插入")
    void insert_duplicateName_throws()
    {
        BrmClassroomType t = type(null, "多媒体");
        when(brmClassroomTypeMapper.selectBrmClassroomTypeList(any()))
                .thenReturn(Collections.singletonList(type(9L, "多媒体")));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> classroomTypeService.insertBrmClassroomType(t));
        assertTrue(ex.getMessage().contains("已存在"));
        verify(brmClassroomTypeMapper, never()).insertBrmClassroomType(any());
    }

    @Test
    @DisplayName("修改：命中同名但为自身（排除自身）时放行并补更新时间")
    void update_selfExcluded_succeeds()
    {
        BrmClassroomType t = type(1L, "多媒体");
        when(brmClassroomTypeMapper.selectBrmClassroomTypeList(any()))
                .thenReturn(Collections.singletonList(type(1L, "多媒体")));
        when(brmClassroomTypeMapper.updateBrmClassroomType(t)).thenReturn(1);

        assertEquals(1, classroomTypeService.updateBrmClassroomType(t));
        assertTrue(t.getUpdateTime() != null);
    }

    @Test
    @DisplayName("修改：存在他人同名类型时抛异常且不更新")
    void update_otherDuplicate_throws()
    {
        BrmClassroomType t = type(1L, "多媒体");
        when(brmClassroomTypeMapper.selectBrmClassroomTypeList(any()))
                .thenReturn(Collections.singletonList(type(9L, "多媒体")));

        assertThrows(ServiceException.class, () -> classroomTypeService.updateBrmClassroomType(t));
        verify(brmClassroomTypeMapper, never()).updateBrmClassroomType(any());
    }

    @Test
    @DisplayName("删除单个：类型下无教室时放行删除")
    void deleteById_noClassroom_succeeds()
    {
        when(brmClassroomMapper.selectBrmClassroomList(any())).thenReturn(Collections.emptyList());
        when(brmClassroomTypeMapper.deleteBrmClassroomTypeByTypeId(1L)).thenReturn(1);

        assertEquals(1, classroomTypeService.deleteBrmClassroomTypeByTypeId(1L));
        verify(brmClassroomTypeMapper).deleteBrmClassroomTypeByTypeId(1L);
    }

    @Test
    @DisplayName("删除单个：类型下仍有教室时抛异常且不删除")
    void deleteById_hasClassroom_blocks()
    {
        when(brmClassroomMapper.selectBrmClassroomList(any()))
                .thenReturn(Collections.singletonList(new BrmClassroom()));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> classroomTypeService.deleteBrmClassroomTypeByTypeId(1L));
        assertTrue(ex.getMessage().contains("教室"));
        verify(brmClassroomTypeMapper, never()).deleteBrmClassroomTypeByTypeId(any());
    }

    @Test
    @DisplayName("批量删除：全部无教室时透传数组删除")
    void deleteByIds_allClean_succeeds()
    {
        when(brmClassroomMapper.selectBrmClassroomList(any())).thenReturn(Collections.emptyList());
        Long[] ids = { 1L, 2L };
        when(brmClassroomTypeMapper.deleteBrmClassroomTypeByTypeIds(ids)).thenReturn(2);

        assertEquals(2, classroomTypeService.deleteBrmClassroomTypeByTypeIds(ids));
    }

    @Test
    @DisplayName("批量删除：某类型下有教室，前置循环中断且不执行批量删除")
    void deleteByIds_occupied_aborts()
    {
        when(brmClassroomMapper.selectBrmClassroomList(any())).thenAnswer(inv -> {
            BrmClassroom q = inv.getArgument(0);
            return Long.valueOf(2L).equals(q.getTypeId())
                    ? Collections.singletonList(new BrmClassroom())
                    : Collections.emptyList();
        });

        assertThrows(ServiceException.class,
                () -> classroomTypeService.deleteBrmClassroomTypeByTypeIds(new Long[] { 1L, 2L }));
        verify(brmClassroomTypeMapper, never()).deleteBrmClassroomTypeByTypeIds(any());
    }
}
