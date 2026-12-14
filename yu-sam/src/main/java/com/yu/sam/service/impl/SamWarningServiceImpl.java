package com.yu.sam.service.impl;

import java.util.List;
import com.yu.common.utils.date.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.yu.sam.mapper.SamWarningMapper;
import com.yu.sam.domain.SamWarning;

@Service
public class SamWarningServiceImpl 
{
    @Autowired
    private SamWarningMapper samWarningMapper;

    public SamWarning selectSamWarningByWarningId(Long warningId) { return samWarningMapper.selectSamWarningByWarningId(warningId); }
    public List<SamWarning> selectSamWarningList(SamWarning samWarning) { return samWarningMapper.selectSamWarningList(samWarning); }
    @Transactional(rollbackFor = Exception.class)
    public int insertSamWarning(SamWarning samWarning) { samWarning.setCreateTime(DateUtils.getNowDate()); return samWarningMapper.insertSamWarning(samWarning); }
    @Transactional(rollbackFor = Exception.class)
    public int updateSamWarning(SamWarning samWarning) { samWarning.setUpdateTime(DateUtils.getNowDate()); return samWarningMapper.updateSamWarning(samWarning); }
    @Transactional(rollbackFor = Exception.class)
    public int deleteSamWarningByWarningId(Long warningId) { return samWarningMapper.deleteSamWarningByWarningId(warningId); }
    @Transactional(rollbackFor = Exception.class)
    public int deleteSamWarningByWarningIds(Long[] warningIds) { return samWarningMapper.deleteSamWarningByWarningIds(warningIds); }
}
