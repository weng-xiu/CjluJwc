package com.yu.dis.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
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

import com.yu.dis.domain.DisExternalSystem;
import com.yu.dis.domain.DisFieldMapping;
import com.yu.dis.mapper.DisExternalSystemMapper;
import com.yu.dis.mapper.DisFieldMappingMapper;

/**
 * 外部系统与字段映射薄服务测试（G5 覆盖率爬坡 · V6.40 · yu-dis）。
 *
 * <p>两者都是 Mapper 的直通层，锁定「新增写创建时间、修改写更新时间、查询与删除不改写参数」的薄契约，
 * 防止后续把业务逻辑塞进直通层导致字段被覆盖。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DisCrudServicesTest
{
    @Mock
    private DisExternalSystemMapper externalSystemMapper;

    @Mock
    private DisFieldMappingMapper fieldMappingMapper;

    @InjectMocks
    private DisExternalSystemServiceImpl externalSystemService;

    @InjectMocks
    private DisFieldMappingServiceImpl fieldMappingService;

    @Test
    @DisplayName("外部系统：增删改查直通，时间戳按操作补齐")
    void externalSystemCrud()
    {
        DisExternalSystem entity = new DisExternalSystem();
        when(externalSystemMapper.selectDisExternalSystemBySystemId(1L)).thenReturn(entity);
        when(externalSystemMapper.selectDisExternalSystemList(any())).thenReturn(Collections.singletonList(entity));
        when(externalSystemMapper.insertDisExternalSystem(any())).thenReturn(1);
        when(externalSystemMapper.updateDisExternalSystem(any())).thenReturn(1);
        when(externalSystemMapper.deleteDisExternalSystemBySystemId(1L)).thenReturn(1);
        when(externalSystemMapper.deleteDisExternalSystemBySystemIds(any())).thenReturn(2);

        assertSame(entity, externalSystemService.selectDisExternalSystemBySystemId(1L));
        assertEquals(1, externalSystemService.selectDisExternalSystemList(new DisExternalSystem()).size());
        assertEquals(1, externalSystemService.insertDisExternalSystem(entity));
        assertEquals(1, externalSystemService.updateDisExternalSystem(entity));
        assertEquals(1, externalSystemService.deleteDisExternalSystemBySystemId(1L));
        assertEquals(2, externalSystemService.deleteDisExternalSystemBySystemIds(new Long[] { 1L, 2L }));
        assertNotNull(entity.getCreateTime());
        assertNotNull(entity.getUpdateTime());
    }

    @Test
    @DisplayName("字段映射：增删改查直通，并支持按接口取启用映射")
    void fieldMappingCrud()
    {
        DisFieldMapping entity = new DisFieldMapping();
        when(fieldMappingMapper.selectDisFieldMappingByMappingId(1L)).thenReturn(entity);
        when(fieldMappingMapper.selectDisFieldMappingList(any())).thenReturn(Collections.singletonList(entity));
        when(fieldMappingMapper.selectEnabledByInterfaceId(3L)).thenReturn(Collections.singletonList(entity));
        when(fieldMappingMapper.insertDisFieldMapping(any())).thenReturn(1);
        when(fieldMappingMapper.updateDisFieldMapping(any())).thenReturn(1);
        when(fieldMappingMapper.deleteDisFieldMappingByMappingId(1L)).thenReturn(1);
        when(fieldMappingMapper.deleteDisFieldMappingByMappingIds(any())).thenReturn(2);

        assertSame(entity, fieldMappingService.selectDisFieldMappingByMappingId(1L));
        assertEquals(1, fieldMappingService.selectDisFieldMappingList(new DisFieldMapping()).size());
        assertEquals(1, fieldMappingService.selectEnabledByInterfaceId(3L).size());
        assertEquals(1, fieldMappingService.insertDisFieldMapping(entity));
        assertEquals(1, fieldMappingService.updateDisFieldMapping(entity));
        assertEquals(1, fieldMappingService.deleteDisFieldMappingByMappingId(1L));
        assertEquals(2, fieldMappingService.deleteDisFieldMappingByMappingIds(new Long[] { 1L, 2L }));
        assertNotNull(entity.getCreateTime());
        assertNotNull(entity.getUpdateTime());
    }
}
