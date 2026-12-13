package com.yu.brm.service.impl;

import java.util.List;
import com.yu.common.utils.date.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.yu.brm.mapper.BrmEquipmentMapper;
import com.yu.brm.domain.BrmEquipment;

/**
 * 多媒体设备Service业务层处理
 * 
 * @author ruoyi
 * @date 2026-05-08
 */
@Service
public class BrmEquipmentServiceImpl 
{
    @Autowired
    private BrmEquipmentMapper brmEquipmentMapper;

    public BrmEquipment selectBrmEquipmentByEquipId(Long equipId)
    {
        return brmEquipmentMapper.selectBrmEquipmentByEquipId(equipId);
    }

    public List<BrmEquipment> selectBrmEquipmentList(BrmEquipment brmEquipment)
    {
        return brmEquipmentMapper.selectBrmEquipmentList(brmEquipment);
    }

    @Transactional(rollbackFor = Exception.class)
    public int insertBrmEquipment(BrmEquipment brmEquipment)
    {
        brmEquipment.setCreateTime(DateUtils.getNowDate());
        return brmEquipmentMapper.insertBrmEquipment(brmEquipment);
    }

    @Transactional(rollbackFor = Exception.class)
    public int updateBrmEquipment(BrmEquipment brmEquipment)
    {
        brmEquipment.setUpdateTime(DateUtils.getNowDate());
        return brmEquipmentMapper.updateBrmEquipment(brmEquipment);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteBrmEquipmentByEquipId(Long equipId)
    {
        return brmEquipmentMapper.deleteBrmEquipmentByEquipId(equipId);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteBrmEquipmentByEquipIds(Long[] equipIds)
    {
        return brmEquipmentMapper.deleteBrmEquipmentByEquipIds(equipIds);
    }
}
