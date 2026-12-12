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

import com.yu.sam.domain.SamWarning;
import com.yu.sam.mapper.SamWarningMapper;

/**
 * 学籍预警服务单元测试（G5 覆盖率爬坡 · V6.57）。
 *
 * <p>纯 Mockito 隔离预警 Mapper，覆盖查询、增删改与时间戳。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SamWarningServiceImplTest {

    private static final Long WARNING_ID = 51L;

    @Mock
    private SamWarningMapper samWarningMapper;

    @InjectMocks
    private SamWarningServiceImpl service;

    @BeforeEach
    void setUp() {
        when(samWarningMapper.insertSamWarning(any())).thenReturn(1);
        when(samWarningMapper.updateSamWarning(any())).thenReturn(1);
        when(samWarningMapper.deleteSamWarningByWarningId(any())).thenReturn(1);
        when(samWarningMapper.deleteSamWarningByWarningIds(any())).thenReturn(2);
    }

    private SamWarning warning() {
        SamWarning warning = new SamWarning();
        warning.setWarningId(WARNING_ID);
        return warning;
    }

    @Test
    @DisplayName("详情与列表查询直通 Mapper")
    void queries() {
        SamWarning warning = warning();
        when(samWarningMapper.selectSamWarningByWarningId(WARNING_ID)).thenReturn(warning);
        when(samWarningMapper.selectSamWarningList(any()))
                .thenReturn(Collections.singletonList(warning));

        assertSame(warning, service.selectSamWarningByWarningId(WARNING_ID));
        assertEquals(1, service.selectSamWarningList(new SamWarning()).size());
    }

    @Test
    @DisplayName("新增与修改补齐对应时间戳")
    void insertAndUpdate() {
        SamWarning warning = warning();

        assertEquals(1, service.insertSamWarning(warning));
        assertNotNull(warning.getCreateTime());

        assertEquals(1, service.updateSamWarning(warning));
        assertNotNull(warning.getUpdateTime());

        verify(samWarningMapper).insertSamWarning(warning);
        verify(samWarningMapper).updateSamWarning(warning);
    }

    @Test
    @DisplayName("单条与批量删除直通 Mapper")
    void deletes() {
        assertEquals(1, service.deleteSamWarningByWarningId(WARNING_ID));
        assertEquals(2, service.deleteSamWarningByWarningIds(new Long[] { 1L, 2L }));

        verify(samWarningMapper).deleteSamWarningByWarningId(WARNING_ID);
        verify(samWarningMapper).deleteSamWarningByWarningIds(any());
    }
}
