package com.yu.sam.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.yu.common.utils.date.DateUtils;
import com.yu.sam.domain.SamObeImprovement;
import com.yu.sam.mapper.SamObeImprovementMapper;

/**
 * OBE持续改进台账 Service 实现（F3 整改闭环）。
 *
 * @author N1
 */
@Service
public class SamObeImprovementServiceImpl
{
    @Autowired
    private SamObeImprovementMapper improvementMapper;

    public List<SamObeImprovement> selectImprovementList(SamObeImprovement query)
    {
        return improvementMapper.selectSamObeImprovementList(query);
    }

    public SamObeImprovement selectImprovementByImpId(Long impId)
    {
        return improvementMapper.selectSamObeImprovementByImpId(impId);
    }

    @Transactional(rollbackFor = Exception.class)
    public int insertImprovement(SamObeImprovement record)
    {
        record.setCreateTime(DateUtils.getNowDate());
        return improvementMapper.insertSamObeImprovement(record);
    }

    @Transactional(rollbackFor = Exception.class)
    public int updateImprovement(SamObeImprovement record)
    {
        record.setUpdateTime(DateUtils.getNowDate());
        return improvementMapper.updateSamObeImprovement(record);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteImprovementByImpIds(Long[] impIds)
    {
        return improvementMapper.deleteSamObeImprovementByImpIds(impIds);
    }
}
