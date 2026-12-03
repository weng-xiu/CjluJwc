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

import com.yu.brm.domain.BrmEquipmentMaintenance;
import com.yu.brm.mapper.BrmEquipmentMaintenanceMapper;

/**
 * 设备维护记录服务测试（G5 覆盖率爬坡 · V6.26 · yu-brm）。
 *
 * <p>薄 CRUD 服务：查询纯委托、写操作只补时间戳、删除透传。纯 Mockito，不启容器。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BrmEquipmentMaintenanceServiceImplTest
{
    @Mock
    private BrmEquipmentMaintenanceMapper brmEquipmentMaintenanceMapper;

    @InjectMocks
    private BrmEquipmentMaintenanceServiceImpl maintenanceService;

    private BrmEquipmentMaintenance maintenance(Long id)
    {
        BrmEquipmentMaintenance m = new BrmEquipmentMaintenance();
        m.setMaintenanceId(id);
        return m;
    }

    @Test
    @DisplayName("只读方法：主键与列表查询原样透传")
    void readMethods_delegate()
    {
        BrmEquipmentMaintenance one = maintenance(1L);
        when(brmEquipmentMaintenanceMapper.selectBrmEquipmentMaintenanceByMaintenanceId(1L)).thenReturn(one);
        when(brmEquipmentMaintenanceMapper.selectBrmEquipmentMaintenanceList(any()))
                .thenReturn(Collections.singletonList(one));

        assertSame(one, maintenanceService.selectBrmEquipmentMaintenanceByMaintenanceId(1L));
        assertEquals(1, maintenanceService.selectBrmEquipmentMaintenanceList(new BrmEquipmentMaintenance()).size());
    }

    @Test
    @DisplayName("新增/修改：补齐创建/更新时间并透传 Mapper")
    void insertAndUpdate_setTimestamps()
    {
        BrmEquipmentMaintenance m = maintenance(null);
        when(brmEquipmentMaintenanceMapper.insertBrmEquipmentMaintenance(m)).thenReturn(1);
        assertEquals(1, maintenanceService.insertBrmEquipmentMaintenance(m));
        assertTrue(m.getCreateTime() != null);

        BrmEquipmentMaintenance u = maintenance(2L);
        when(brmEquipmentMaintenanceMapper.updateBrmEquipmentMaintenance(u)).thenReturn(1);
        assertEquals(1, maintenanceService.updateBrmEquipmentMaintenance(u));
        assertTrue(u.getUpdateTime() != null);
    }

    @Test
    @DisplayName("删除：单个与批量删除原样透传")
    void delete_delegates()
    {
        when(brmEquipmentMaintenanceMapper.deleteBrmEquipmentMaintenanceByMaintenanceId(1L)).thenReturn(1);
        Long[] ids = { 1L, 2L };
        when(brmEquipmentMaintenanceMapper.deleteBrmEquipmentMaintenanceByMaintenanceIds(ids)).thenReturn(2);

        assertEquals(1, maintenanceService.deleteBrmEquipmentMaintenanceByMaintenanceId(1L));
        assertEquals(2, maintenanceService.deleteBrmEquipmentMaintenanceByMaintenanceIds(ids));
        verify(brmEquipmentMaintenanceMapper).deleteBrmEquipmentMaintenanceByMaintenanceId(1L);
    }
}
