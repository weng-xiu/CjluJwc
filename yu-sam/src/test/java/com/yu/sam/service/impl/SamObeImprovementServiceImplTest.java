package com.yu.sam.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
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

import com.yu.sam.domain.SamObeImprovement;
import com.yu.sam.mapper.SamObeImprovementMapper;

/**
 * OBE 持续改进台账服务单元测试（G5 覆盖率爬坡 · V6.57）。
 *
 * <p>纯 Mockito 隔离改进台账 Mapper，覆盖查询、增删改与时间戳。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SamObeImprovementServiceImplTest {

    private static final Long IMP_ID = 41L;

    @Mock
    private SamObeImprovementMapper improvementMapper;

    @InjectMocks
    private SamObeImprovementServiceImpl service;

    @BeforeEach
    void setUp() {
        when(improvementMapper.insertSamObeImprovement(any())).thenReturn(1);
        when(improvementMapper.updateSamObeImprovement(any())).thenReturn(1);
        when(improvementMapper.deleteSamObeImprovementByImpIds(any())).thenReturn(2);
    }

    private SamObeImprovement record() {
        SamObeImprovement record = new SamObeImprovement();
        record.setImpId(IMP_ID);
        return record;
    }

    @Test
    @DisplayName("列表与详情查询直通 Mapper")
    void queries() {
        SamObeImprovement record = record();
        when(improvementMapper.selectSamObeImprovementList(any()))
                .thenReturn(Collections.singletonList(record));
        when(improvementMapper.selectSamObeImprovementByImpId(IMP_ID)).thenReturn(record);

        assertEquals(1, service.selectImprovementList(new SamObeImprovement()).size());
        assertSame(record, service.selectImprovementByImpId(IMP_ID));
    }

    @Test
    @DisplayName("新增与修改补齐对应时间戳")
    void insertAndUpdate() {
        SamObeImprovement record = record();

        assertEquals(1, service.insertImprovement(record));
        assertNotNull(record.getCreateTime());

        assertEquals(1, service.updateImprovement(record));
        assertNotNull(record.getUpdateTime());

        verify(improvementMapper).insertSamObeImprovement(record);
        verify(improvementMapper).updateSamObeImprovement(record);
    }

    @Test
    @DisplayName("批量删除直通 Mapper")
    void delete() {
        assertEquals(2, service.deleteImprovementByImpIds(new Long[] { 1L, 2L }));
        verify(improvementMapper).deleteSamObeImprovementByImpIds(any());
    }
}
