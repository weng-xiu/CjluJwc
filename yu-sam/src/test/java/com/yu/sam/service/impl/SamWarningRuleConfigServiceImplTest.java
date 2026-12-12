package com.yu.sam.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.sam.domain.SamWarningRuleConfig;
import com.yu.sam.mapper.SamWarningRuleConfigMapper;

/**
 * 预警规则配置服务单元测试（G5 覆盖率爬坡 · V6.57）。
 *
 * <p>纯 Mockito 隔离规则配置 Mapper，覆盖查询、启用规则、按编码查询与增删改。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SamWarningRuleConfigServiceImplTest {

    private static final Long RULE_ID = 31L;

    @Mock
    private SamWarningRuleConfigMapper samWarningRuleConfigMapper;

    @InjectMocks
    private SamWarningRuleConfigServiceImpl service;

    @BeforeEach
    void setUp() {
        when(samWarningRuleConfigMapper.insertSamWarningRuleConfig(any())).thenReturn(1);
        when(samWarningRuleConfigMapper.updateSamWarningRuleConfig(any())).thenReturn(1);
        when(samWarningRuleConfigMapper.deleteSamWarningRuleConfigById(any())).thenReturn(1);
        when(samWarningRuleConfigMapper.deleteSamWarningRuleConfigByIds(any())).thenReturn(2);
    }

    private SamWarningRuleConfig config() {
        SamWarningRuleConfig config = new SamWarningRuleConfig();
        config.setRuleId(RULE_ID);
        config.setRuleCode("CREDIT_GAP");
        return config;
    }

    @Test
    @DisplayName("四类查询直通 Mapper")
    void queries() {
        SamWarningRuleConfig config = config();
        List<SamWarningRuleConfig> list = Collections.singletonList(config);
        when(samWarningRuleConfigMapper.selectSamWarningRuleConfigById(RULE_ID)).thenReturn(config);
        when(samWarningRuleConfigMapper.selectSamWarningRuleConfigList(any())).thenReturn(list);
        when(samWarningRuleConfigMapper.selectEnabledRules()).thenReturn(list);
        when(samWarningRuleConfigMapper.selectByRuleCode("CREDIT_GAP")).thenReturn(config);

        assertSame(config, service.selectSamWarningRuleConfigById(RULE_ID));
        assertEquals(1, service.selectSamWarningRuleConfigList(new SamWarningRuleConfig()).size());
        assertEquals(1, service.selectEnabledRules().size());
        assertSame(config, service.selectByRuleCode("CREDIT_GAP"));
    }

    @Test
    @DisplayName("新增：写入创建时间")
    void insert() {
        SamWarningRuleConfig config = config();

        assertEquals(1, service.insertSamWarningRuleConfig(config));

        assertNotNull(config.getCreateTime());
        verify(samWarningRuleConfigMapper).insertSamWarningRuleConfig(config);
    }

    @Test
    @DisplayName("修改：刷新更新时间")
    void update() {
        SamWarningRuleConfig config = config();

        assertEquals(1, service.updateSamWarningRuleConfig(config));

        assertNotNull(config.getUpdateTime());
    }

    @Test
    @DisplayName("单条与批量删除直通 Mapper")
    void deletes() {
        assertEquals(1, service.deleteSamWarningRuleConfigById(RULE_ID));
        assertEquals(2, service.deleteSamWarningRuleConfigByIds(new Long[] { 1L, 2L }));

        verify(samWarningRuleConfigMapper).deleteSamWarningRuleConfigById(RULE_ID);
        verify(samWarningRuleConfigMapper).deleteSamWarningRuleConfigByIds(any());
    }
}
