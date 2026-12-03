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

import com.yu.brm.domain.BrmEquipment;
import com.yu.brm.mapper.BrmEquipmentMapper;

/**
 * 多媒体设备服务测试（G5 覆盖率爬坡 · V6.26 · yu-brm）。
 *
 * <p>薄 CRUD 服务：查询纯委托、写操作只补时间戳、删除透传。纯 Mockito，不启容器。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BrmEquipmentServiceImplTest
{
    @Mock
    private BrmEquipmentMapper brmEquipmentMapper;

    @InjectMocks
    private BrmEquipmentServiceImpl equipmentService;

    private BrmEquipment equipment(Long id)
    {
        BrmEquipment e = new BrmEquipment();
        e.setEquipId(id);
        return e;
    }

    @Test
    @DisplayName("只读方法：主键与列表查询原样透传")
    void readMethods_delegate()
    {
        BrmEquipment one = equipment(1L);
        when(brmEquipmentMapper.selectBrmEquipmentByEquipId(1L)).thenReturn(one);
        when(brmEquipmentMapper.selectBrmEquipmentList(any())).thenReturn(Collections.singletonList(one));

        assertSame(one, equipmentService.selectBrmEquipmentByEquipId(1L));
        assertEquals(1, equipmentService.selectBrmEquipmentList(new BrmEquipment()).size());
    }

    @Test
    @DisplayName("新增/修改：补齐创建/更新时间并透传 Mapper")
    void insertAndUpdate_setTimestamps()
    {
        BrmEquipment e = equipment(null);
        when(brmEquipmentMapper.insertBrmEquipment(e)).thenReturn(1);
        assertEquals(1, equipmentService.insertBrmEquipment(e));
        assertTrue(e.getCreateTime() != null);

        BrmEquipment u = equipment(2L);
        when(brmEquipmentMapper.updateBrmEquipment(u)).thenReturn(1);
        assertEquals(1, equipmentService.updateBrmEquipment(u));
        assertTrue(u.getUpdateTime() != null);
    }

    @Test
    @DisplayName("删除：单个与批量删除原样透传")
    void delete_delegates()
    {
        when(brmEquipmentMapper.deleteBrmEquipmentByEquipId(1L)).thenReturn(1);
        Long[] ids = { 1L, 2L };
        when(brmEquipmentMapper.deleteBrmEquipmentByEquipIds(ids)).thenReturn(2);

        assertEquals(1, equipmentService.deleteBrmEquipmentByEquipId(1L));
        assertEquals(2, equipmentService.deleteBrmEquipmentByEquipIds(ids));
        verify(brmEquipmentMapper).deleteBrmEquipmentByEquipId(1L);
    }
}
