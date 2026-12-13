package com.yu.tpm.service.impl;

import java.util.List;
import com.yu.common.utils.date.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.yu.tpm.mapper.TpmCreditStructureMapper;
import com.yu.tpm.domain.TpmCreditStructure;

/**
 * 学分结构Service业务层处理
 * 
 * @author ruoyi
 * @date 2026-05-09
 */
@Service
public class TpmCreditStructureServiceImpl 
{
    @Autowired
    private TpmCreditStructureMapper tpmCreditStructureMapper;

    public TpmCreditStructure selectTpmCreditStructureByStructId(Long structId)
    {
        return tpmCreditStructureMapper.selectTpmCreditStructureByStructId(structId);
    }

    public List<TpmCreditStructure> selectTpmCreditStructureList(TpmCreditStructure tpmCreditStructure)
    {
        return tpmCreditStructureMapper.selectTpmCreditStructureList(tpmCreditStructure);
    }

    @Transactional(rollbackFor = Exception.class)
    public int insertTpmCreditStructure(TpmCreditStructure tpmCreditStructure)
    {
        tpmCreditStructure.setCreateTime(DateUtils.getNowDate());
        return tpmCreditStructureMapper.insertTpmCreditStructure(tpmCreditStructure);
    }

    @Transactional(rollbackFor = Exception.class)
    public int updateTpmCreditStructure(TpmCreditStructure tpmCreditStructure)
    {
        tpmCreditStructure.setUpdateTime(DateUtils.getNowDate());
        return tpmCreditStructureMapper.updateTpmCreditStructure(tpmCreditStructure);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteTpmCreditStructureByStructId(Long structId)
    {
        return tpmCreditStructureMapper.deleteTpmCreditStructureByStructId(structId);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteTpmCreditStructureByStructIds(Long[] structIds)
    {
        return tpmCreditStructureMapper.deleteTpmCreditStructureByStructIds(structIds);
    }
}
