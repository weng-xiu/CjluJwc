package com.yu.sam.service.impl;

import java.util.List;
import com.yu.common.utils.date.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.yu.sam.mapper.SamWarningRuleConfigMapper;
import com.yu.sam.domain.SamWarningRuleConfig;

/**
 * 预警规则配置Service业务层处理
 * 
 * @author ruoyi
 * @date 2026-07-13
 */
@Service
public class SamWarningRuleConfigServiceImpl 
{
    @Autowired
    private SamWarningRuleConfigMapper samWarningRuleConfigMapper;

    public SamWarningRuleConfig selectSamWarningRuleConfigById(Long ruleId) 
    {
        return samWarningRuleConfigMapper.selectSamWarningRuleConfigById(ruleId);
    }

    public List<SamWarningRuleConfig> selectSamWarningRuleConfigList(SamWarningRuleConfig samWarningRuleConfig) 
    {
        return samWarningRuleConfigMapper.selectSamWarningRuleConfigList(samWarningRuleConfig);
    }

    public List<SamWarningRuleConfig> selectEnabledRules() 
    {
        return samWarningRuleConfigMapper.selectEnabledRules();
    }

    public SamWarningRuleConfig selectByRuleCode(String ruleCode) 
    {
        return samWarningRuleConfigMapper.selectByRuleCode(ruleCode);
    }

    @Transactional(rollbackFor = Exception.class)
    public int insertSamWarningRuleConfig(SamWarningRuleConfig samWarningRuleConfig) 
    {
        samWarningRuleConfig.setCreateTime(DateUtils.getNowDate());
        return samWarningRuleConfigMapper.insertSamWarningRuleConfig(samWarningRuleConfig);
    }

    @Transactional(rollbackFor = Exception.class)
    public int updateSamWarningRuleConfig(SamWarningRuleConfig samWarningRuleConfig) 
    {
        samWarningRuleConfig.setUpdateTime(DateUtils.getNowDate());
        return samWarningRuleConfigMapper.updateSamWarningRuleConfig(samWarningRuleConfig);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteSamWarningRuleConfigById(Long ruleId) 
    {
        return samWarningRuleConfigMapper.deleteSamWarningRuleConfigById(ruleId);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteSamWarningRuleConfigByIds(Long[] ruleIds) 
    {
        return samWarningRuleConfigMapper.deleteSamWarningRuleConfigByIds(ruleIds);
    }
}
