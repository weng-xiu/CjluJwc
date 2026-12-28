package com.yu.dis.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.dis.domain.DisInterfaceConfig;
import com.yu.dis.mapper.DisInterfaceConfigMapper;

/**
 * 接口配置服务 CRUD 委托测试：时间戳补齐与单/批量删除透传。
 */
@ExtendWith(MockitoExtension.class)
class DisInterfaceConfigServiceImplTest
{
    @Mock
    private DisInterfaceConfigMapper disInterfaceConfigMapper;

    @InjectMocks
    private DisInterfaceConfigServiceImpl service;

    @Test
    @DisplayName("查询与新增：按ID/列表透传，新增补创建时间")
    void selectAndInsert()
    {
        DisInterfaceConfig cfg = new DisInterfaceConfig();
        when(disInterfaceConfigMapper.selectDisInterfaceConfigByInterfaceId(1L)).thenReturn(cfg);
        when(disInterfaceConfigMapper.selectDisInterfaceConfigList(cfg)).thenReturn(List.of(cfg));
        when(disInterfaceConfigMapper.insertDisInterfaceConfig(cfg)).thenReturn(1);

        assertSame(cfg, service.selectDisInterfaceConfigByInterfaceId(1L));
        assertEquals(1, service.selectDisInterfaceConfigList(cfg).size());
        assertEquals(1, service.insertDisInterfaceConfig(cfg));
        assertNotNull(cfg.getCreateTime());
    }

    @Test
    @DisplayName("修改与删除：修改补更新时间，单删/批删透传结果")
    void updateAndDelete()
    {
        DisInterfaceConfig cfg = new DisInterfaceConfig();
        when(disInterfaceConfigMapper.updateDisInterfaceConfig(cfg)).thenReturn(1);
        when(disInterfaceConfigMapper.deleteDisInterfaceConfigByInterfaceId(1L)).thenReturn(1);
        when(disInterfaceConfigMapper.deleteDisInterfaceConfigByInterfaceIds(any())).thenReturn(2);

        assertEquals(1, service.updateDisInterfaceConfig(cfg));
        assertNotNull(cfg.getUpdateTime());
        assertEquals(1, service.deleteDisInterfaceConfigByInterfaceId(1L));
        assertEquals(2, service.deleteDisInterfaceConfigByInterfaceIds(new Long[] { 1L, 2L }));
        verify(disInterfaceConfigMapper).deleteDisInterfaceConfigByInterfaceIds(any());
    }
}
