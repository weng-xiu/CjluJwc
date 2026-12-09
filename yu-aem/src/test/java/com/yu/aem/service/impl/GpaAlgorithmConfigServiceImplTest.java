package com.yu.aem.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.aem.domain.AemGpaAlgorithmConfig;
import com.yu.aem.domain.AemGpaScoreMapping;
import com.yu.aem.mapper.AemGpaAlgorithmConfigMapper;
import com.yu.aem.mapper.AemGpaScoreMappingMapper;
import com.yu.aem.strategy.GpaStrategyFactory;

/**
 * GPA 算法配置服务测试（G5 覆盖率爬坡 · V6.34 · yu-aem）。
 *
 * <p>锁定配置与策略缓存的联动：新增时补默认「非默认算法 / 正常状态」并刷新策略；
 * 内置算法（CN_STANDARD / GPA_4_0）不重复注册，自定义算法按 configId 取映射注册；
 * 删除先清映射再删配置；设默认先全量清零再置 1；未配置默认时回落 CN_STANDARD；
 * 保存映射批量回填 configId 与序号，空列表只清不插。Mapper 与策略工厂全 Mock。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GpaAlgorithmConfigServiceImplTest
{
    @Mock
    private AemGpaAlgorithmConfigMapper aemGpaAlgorithmConfigMapper;

    @Mock
    private AemGpaScoreMappingMapper aemGpaScoreMappingMapper;

    @Mock
    private GpaStrategyFactory gpaStrategyFactory;

    @InjectMocks
    private GpaAlgorithmConfigServiceImpl service;

    @Test
    @DisplayName("查询单条与列表直接委托 Mapper")
    void delegatesQueries()
    {
        AemGpaAlgorithmConfig config = config(1L, "CN_STANDARD");
        List<AemGpaAlgorithmConfig> list = Collections.singletonList(config);
        when(aemGpaAlgorithmConfigMapper.selectAemGpaAlgorithmConfigById(1L)).thenReturn(config);
        when(aemGpaAlgorithmConfigMapper.selectAemGpaAlgorithmConfigList(any())).thenReturn(list);
        when(aemGpaScoreMappingMapper.selectByConfigId(1L)).thenReturn(Collections.emptyList());

        assertSame(config, service.selectAlgorithmConfigById(1L));
        assertSame(list, service.selectAlgorithmConfigList(new AemGpaAlgorithmConfig()));
        assertEquals(0, service.selectScoreMappings(1L).size());
    }

    @Test
    @DisplayName("新增时补默认值，内置算法不注册自定义策略")
    void insertsWithDefaultsAndSkipsBuiltInStrategy()
    {
        AemGpaAlgorithmConfig config = config(null, "CN_STANDARD");
        when(aemGpaAlgorithmConfigMapper.insertAemGpaAlgorithmConfig(any())).thenReturn(1);

        assertEquals(1, service.insertAlgorithmConfig(config));

        ArgumentCaptor<AemGpaAlgorithmConfig> captor = ArgumentCaptor.forClass(AemGpaAlgorithmConfig.class);
        verify(aemGpaAlgorithmConfigMapper).insertAemGpaAlgorithmConfig(captor.capture());
        assertEquals("0", captor.getValue().getIsDefault());
        assertEquals("0", captor.getValue().getStatus());
        assertNotNull(captor.getValue().getCreateTime());
        verify(gpaStrategyFactory, never()).registerCustomStrategy(any(), any());
    }

    @Test
    @DisplayName("新增自定义算法时注册映射策略")
    void registersCustomStrategyOnInsert()
    {
        AemGpaAlgorithmConfig config = config(7L, "CUSTOM_90");
        List<AemGpaScoreMapping> mappings = Collections.singletonList(mapping("90", "100", "4.0"));
        when(aemGpaAlgorithmConfigMapper.insertAemGpaAlgorithmConfig(any())).thenReturn(1);
        when(aemGpaScoreMappingMapper.selectByConfigId(7L)).thenReturn(mappings);

        service.insertAlgorithmConfig(config);

        verify(gpaStrategyFactory).registerCustomStrategy("CUSTOM_90", mappings);
    }

    @Test
    @DisplayName("修改时写入更新时间并刷新策略")
    void updatesAndRefreshesStrategy()
    {
        AemGpaAlgorithmConfig config = config(7L, "CUSTOM_90");
        when(aemGpaAlgorithmConfigMapper.updateAemGpaAlgorithmConfig(any())).thenReturn(1);
        when(aemGpaScoreMappingMapper.selectByConfigId(7L)).thenReturn(Collections.emptyList());

        assertEquals(1, service.updateAlgorithmConfig(config));

        ArgumentCaptor<AemGpaAlgorithmConfig> captor = ArgumentCaptor.forClass(AemGpaAlgorithmConfig.class);
        verify(aemGpaAlgorithmConfigMapper).updateAemGpaAlgorithmConfig(captor.capture());
        assertNotNull(captor.getValue().getUpdateTime());
        verify(gpaStrategyFactory).registerCustomStrategy("CUSTOM_90", Collections.emptyList());
    }

    @Test
    @DisplayName("删除配置先逐个清映射再删主表")
    void deletesMappingsBeforeConfigs()
    {
        Long[] ids = { 1L, 2L };
        when(aemGpaAlgorithmConfigMapper.deleteAemGpaAlgorithmConfigByIds(ids)).thenReturn(2);

        assertEquals(2, service.deleteAlgorithmConfigByIds(ids));

        verify(aemGpaScoreMappingMapper).deleteByConfigId(1L);
        verify(aemGpaScoreMappingMapper).deleteByConfigId(2L);
    }

    @Test
    @DisplayName("设默认先全量清零再把目标置 1")
    void setsDefaultAfterClearingAll()
    {
        when(aemGpaAlgorithmConfigMapper.updateAemGpaAlgorithmConfig(any())).thenReturn(1);

        assertEquals(1, service.setDefaultAlgorithm(5L));

        verify(aemGpaAlgorithmConfigMapper).updateAllDefaultToZero();
        ArgumentCaptor<AemGpaAlgorithmConfig> captor = ArgumentCaptor.forClass(AemGpaAlgorithmConfig.class);
        verify(aemGpaAlgorithmConfigMapper).updateAemGpaAlgorithmConfig(captor.capture());
        assertEquals(5L, captor.getValue().getConfigId());
        assertEquals("1", captor.getValue().getIsDefault());
        assertNotNull(captor.getValue().getUpdateTime());
    }

    @Test
    @DisplayName("默认算法未配置时回落 CN_STANDARD")
    void fallsBackToChinaStandard()
    {
        when(aemGpaAlgorithmConfigMapper.selectDefaultAlgorithm()).thenReturn(null);
        assertEquals("CN_STANDARD", service.getDefaultAlgorithmCode());

        when(aemGpaAlgorithmConfigMapper.selectDefaultAlgorithm()).thenReturn(config(1L, ""));
        assertEquals("CN_STANDARD", service.getDefaultAlgorithmCode());

        when(aemGpaAlgorithmConfigMapper.selectDefaultAlgorithm()).thenReturn(config(1L, "GPA_4_0"));
        assertEquals("GPA_4_0", service.getDefaultAlgorithmCode());
    }

    @Test
    @DisplayName("保存映射批量回填 configId 与缺省序号，空列表只清不插")
    void savesMappingsWithDefaults()
    {
        AemGpaScoreMapping first = mapping("90", "100", "4.0");
        AemGpaScoreMapping second = mapping("60", "89", "2.0");
        second.setSortOrder(9);
        when(aemGpaScoreMappingMapper.insertBatch(any())).thenReturn(2);
        when(aemGpaAlgorithmConfigMapper.selectAemGpaAlgorithmConfigById(7L)).thenReturn(config(7L, "CN_STANDARD"));

        assertEquals(2, service.saveScoreMappings(7L, Arrays.asList(first, second)));

        ArgumentCaptor<List<AemGpaScoreMapping>> captor = ArgumentCaptor.forClass(List.class);
        verify(aemGpaScoreMappingMapper).insertBatch(captor.capture());
        assertEquals(7L, captor.getValue().get(0).getConfigId());
        assertEquals(1, captor.getValue().get(0).getSortOrder());
        assertEquals(9, captor.getValue().get(1).getSortOrder());

        service.saveScoreMappings(8L, Collections.emptyList());
        verify(aemGpaScoreMappingMapper).deleteByConfigId(8L);
        verify(aemGpaScoreMappingMapper, times(1)).insertBatch(any());
    }

    @Test
    @DisplayName("保存映射时 null 列表只清不插")
    void savesNullMappingsAsEmpty()
    {
        when(aemGpaAlgorithmConfigMapper.selectAemGpaAlgorithmConfigById(7L)).thenReturn(null);

        assertEquals(0, service.saveScoreMappings(7L, null));

        verify(aemGpaScoreMappingMapper).deleteByConfigId(7L);
        verify(aemGpaScoreMappingMapper, never()).insertBatch(any());
    }

    private AemGpaAlgorithmConfig config(Long configId, String algorithmCode)
    {
        AemGpaAlgorithmConfig config = new AemGpaAlgorithmConfig();
        config.setConfigId(configId);
        config.setAlgorithmCode(algorithmCode);
        return config;
    }

    private AemGpaScoreMapping mapping(String min, String max, String point)
    {
        AemGpaScoreMapping mapping = new AemGpaScoreMapping();
        mapping.setMinScore(new BigDecimal(min));
        mapping.setMaxScore(new BigDecimal(max));
        mapping.setGradePoint(new BigDecimal(point));
        return mapping;
    }
}
