package com.yu.sam.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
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

import com.yu.common.exception.ServiceException;
import com.yu.sam.domain.SamDegreeConfig;
import com.yu.sam.mapper.SamDegreeConfigMapper;

/**
 * 学位授予条件配置服务单元测试（G5 覆盖率爬坡 · V6.54）。
 *
 * <p>纯 Mockito 隔离配置 Mapper，覆盖首条默认、切换默认、删除保护与生效配置兜底。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SamDegreeConfigServiceImplTest {

    private static final Long CONFIG_ID = 10L;

    @Mock
    private SamDegreeConfigMapper samDegreeConfigMapper;

    @InjectMocks
    private SamDegreeConfigServiceImpl service;

    @BeforeEach
    void setUp() {
        when(samDegreeConfigMapper.insertSamDegreeConfig(any())).thenReturn(1);
        when(samDegreeConfigMapper.updateSamDegreeConfig(any())).thenReturn(1);
        when(samDegreeConfigMapper.deleteSamDegreeConfigByConfigId(any())).thenReturn(1);
    }

    private SamDegreeConfig config(String isDefault, Double gpa) {
        SamDegreeConfig config = new SamDegreeConfig();
        config.setConfigId(CONFIG_ID);
        config.setIsDefault(isDefault);
        config.setGpaThreshold(gpa);
        return config;
    }

    @Test
    @DisplayName("查询与删除直通 Mapper")
    void delegates() {
        when(samDegreeConfigMapper.selectSamDegreeConfigByConfigId(CONFIG_ID)).thenReturn(config("0", 2.5));
        when(samDegreeConfigMapper.selectSamDegreeConfigList(any()))
                .thenReturn(Collections.singletonList(config("0", 2.5)));
        when(samDegreeConfigMapper.deleteSamDegreeConfigByConfigId(CONFIG_ID)).thenReturn(1);
        when(samDegreeConfigMapper.deleteSamDegreeConfigByConfigIds(any())).thenReturn(2);

        assertNotNull(service.selectSamDegreeConfigByConfigId(CONFIG_ID));
        assertEquals(1, service.selectSamDegreeConfigList(new SamDegreeConfig()).size());
        assertEquals(1, service.deleteSamDegreeConfigByConfigId(CONFIG_ID));
        assertEquals(2, service.deleteSamDegreeConfigByConfigIds(new Long[] { CONFIG_ID, 11L }));
    }

    @Test
    @DisplayName("新增：首条自动置默认并清除其它默认标记")
    void insertFirstConfig() {
        when(samDegreeConfigMapper.selectSamDegreeConfigList(any())).thenReturn(Collections.emptyList());
        SamDegreeConfig config = config(null, 2.0);

        assertEquals(1, service.insertSamDegreeConfig(config));

        assertEquals("1", config.getIsDefault());
        assertNotNull(config.getCreateTime());
        verify(samDegreeConfigMapper).clearDefaultFlag();
        verify(samDegreeConfigMapper).insertSamDegreeConfig(config);
    }

    @Test
    @DisplayName("新增：非首条且显式默认时清除其它默认，普通配置不动默认标记")
    void insertNonFirst() {
        when(samDegreeConfigMapper.selectSamDegreeConfigList(any()))
                .thenReturn(Collections.singletonList(config("1", 2.0)));
        SamDegreeConfig explicit = config("1", 2.5);
        service.insertSamDegreeConfig(explicit);
        verify(samDegreeConfigMapper).clearDefaultFlag();

        SamDegreeConfig normal = config("0", 2.5);
        service.insertSamDegreeConfig(normal);
        assertEquals("0", normal.getIsDefault());
        verify(samDegreeConfigMapper).insertSamDegreeConfig(normal);
    }

    @Test
    @DisplayName("修改：置默认时清标记并刷新更新时间；非默认只刷新时间")
    void update() {
        SamDegreeConfig defaultOne = config("1", 2.5);
        assertEquals(1, service.updateSamDegreeConfig(defaultOne));
        verify(samDegreeConfigMapper).clearDefaultFlag();
        assertNotNull(defaultOne.getUpdateTime());

        SamDegreeConfig normal = config("0", 2.5);
        service.updateSamDegreeConfig(normal);
        assertNotNull(normal.getUpdateTime());
    }

    @Test
    @DisplayName("删除单条：默认配置拒绝，普通或不存在放行")
    void deleteSingle() {
        when(samDegreeConfigMapper.selectSamDegreeConfigByConfigId(CONFIG_ID)).thenReturn(config("1", 2.0));
        assertThrows(ServiceException.class, () -> service.deleteSamDegreeConfigByConfigId(CONFIG_ID));

        when(samDegreeConfigMapper.selectSamDegreeConfigByConfigId(CONFIG_ID)).thenReturn(config("0", 2.0));
        assertEquals(1, service.deleteSamDegreeConfigByConfigId(CONFIG_ID));

        when(samDegreeConfigMapper.selectSamDegreeConfigByConfigId(CONFIG_ID)).thenReturn(null);
        assertEquals(1, service.deleteSamDegreeConfigByConfigId(CONFIG_ID));
    }

    @Test
    @DisplayName("批量删除：任一为默认则整体拒绝，否则放行")
    void deleteBatch() {
        when(samDegreeConfigMapper.selectSamDegreeConfigByConfigId(CONFIG_ID)).thenReturn(config("1", 2.0));
        assertThrows(ServiceException.class,
                () -> service.deleteSamDegreeConfigByConfigIds(new Long[] { CONFIG_ID, 11L }));
        verify(samDegreeConfigMapper, never()).deleteSamDegreeConfigByConfigIds(any());

        when(samDegreeConfigMapper.selectSamDegreeConfigByConfigId(CONFIG_ID)).thenReturn(config("0", 2.0));
        when(samDegreeConfigMapper.selectSamDegreeConfigByConfigId(11L)).thenReturn(null);
        when(samDegreeConfigMapper.deleteSamDegreeConfigByConfigIds(any())).thenReturn(2);
        assertEquals(2, service.deleteSamDegreeConfigByConfigIds(new Long[] { CONFIG_ID, 11L }));
    }

    @Test
    @DisplayName("设为默认：配置不存在拒绝；存在则清标记并单独置默认")
    void setDefault() {
        when(samDegreeConfigMapper.selectSamDegreeConfigByConfigId(CONFIG_ID)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.setDefault(CONFIG_ID));

        when(samDegreeConfigMapper.selectSamDegreeConfigByConfigId(CONFIG_ID)).thenReturn(config("0", 2.0));
        assertEquals(1, service.setDefault(CONFIG_ID));
        verify(samDegreeConfigMapper).clearDefaultFlag();
    }

    @Test
    @DisplayName("生效配置：无默认时回退内置阈值与开关")
    void resolveEffectiveFallback() {
        when(samDegreeConfigMapper.selectDefaultConfig()).thenReturn(null);

        SamDegreeConfig effective = service.resolveEffective();

        assertEquals(2.0, effective.getGpaThreshold());
        assertEquals("1", effective.getRequireDegreeCourse());
        assertEquals("0", effective.getRequireForeignLanguage());
        assertEquals("0", effective.getRequireThesis());
        assertEquals("0", effective.getRequireAchievement());
    }

    @Test
    @DisplayName("生效配置：历史数据字段为空时逐项兜底，已有值原样保留")
    void resolveEffectiveFieldFallback() {
        when(samDegreeConfigMapper.selectDefaultConfig()).thenReturn(config("1", null));

        SamDegreeConfig effective = service.resolveEffective();
        assertEquals(2.0, effective.getGpaThreshold());
        assertEquals("1", effective.getRequireDegreeCourse());
        assertEquals("0", effective.getRequireForeignLanguage());
        assertEquals("0", effective.getRequireThesis());
        assertEquals("0", effective.getRequireAchievement());

        SamDegreeConfig full = config("1", 3.0);
        full.setRequireDegreeCourse("0");
        full.setRequireForeignLanguage("1");
        full.setRequireThesis("1");
        full.setRequireAchievement("1");
        when(samDegreeConfigMapper.selectDefaultConfig()).thenReturn(full);
        SamDegreeConfig kept = service.resolveEffective();
        assertEquals(3.0, kept.getGpaThreshold());
        assertEquals("0", kept.getRequireDegreeCourse());
        assertEquals("1", kept.getRequireForeignLanguage());
        assertEquals("1", kept.getRequireThesis());
        assertEquals("1", kept.getRequireAchievement());
        assertEquals("1", kept.getIsDefault());
    }
}
