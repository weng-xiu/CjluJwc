package com.yu.tpm.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.tpm.domain.TpmCreditStructure;
import com.yu.tpm.mapper.TpmCreditStructureMapper;

/**
 * 学分结构服务单元测试（G5 覆盖率爬坡 · V6.59）。
 *
 * <p>纯 Mockito 隔离学分结构 Mapper，覆盖查询、增删改与时间戳。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TpmCreditStructureServiceImplTest {

    private static final Long STRUCT_ID = 141L;

    @Mock
    private TpmCreditStructureMapper tpmCreditStructureMapper;

    @InjectMocks
    private TpmCreditStructureServiceImpl service;

    @BeforeEach
    void setUp() {
        when(tpmCreditStructureMapper.insertTpmCreditStructure(any())).thenReturn(1);
        when(tpmCreditStructureMapper.updateTpmCreditStructure(any())).thenReturn(1);
        when(tpmCreditStructureMapper.deleteTpmCreditStructureByStructId(any())).thenReturn(1);
        when(tpmCreditStructureMapper.deleteTpmCreditStructureByStructIds(any())).thenReturn(2);
    }

    private TpmCreditStructure structure() {
        TpmCreditStructure structure = new TpmCreditStructure();
        structure.setStructId(STRUCT_ID);
        return structure;
    }

    @Test
    @DisplayName("详情、列表、增删改直通 Mapper 并补时间戳")
    void crud() {
        when(tpmCreditStructureMapper.selectTpmCreditStructureByStructId(STRUCT_ID)).thenReturn(structure());
        when(tpmCreditStructureMapper.selectTpmCreditStructureList(any()))
                .thenReturn(Collections.singletonList(structure()));

        assertEquals(STRUCT_ID, service.selectTpmCreditStructureByStructId(STRUCT_ID).getStructId());
        assertEquals(1, service.selectTpmCreditStructureList(new TpmCreditStructure()).size());

        TpmCreditStructure insert = structure();
        assertEquals(1, service.insertTpmCreditStructure(insert));
        assertNotNull(insert.getCreateTime());

        TpmCreditStructure update = structure();
        assertEquals(1, service.updateTpmCreditStructure(update));
        assertNotNull(update.getUpdateTime());

        assertEquals(1, service.deleteTpmCreditStructureByStructId(STRUCT_ID));
        assertEquals(2, service.deleteTpmCreditStructureByStructIds(new Long[] { 1L, 2L }));

        verify(tpmCreditStructureMapper).insertTpmCreditStructure(insert);
        verify(tpmCreditStructureMapper).updateTpmCreditStructure(update);
    }
}
