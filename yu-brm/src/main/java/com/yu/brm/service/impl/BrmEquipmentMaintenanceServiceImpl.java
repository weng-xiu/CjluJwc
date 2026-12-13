package com.yu.brm.service.impl;

import java.util.List;
import com.yu.common.utils.date.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.yu.brm.mapper.BrmEquipmentMaintenanceMapper;
import com.yu.brm.domain.BrmEquipmentMaintenance;
import com.yu.brm.service.IBrmEquipmentMaintenanceService;

/**
 * 设备维护记录Service业务层处理
 * 
 * @author ruoyi
 * @date 2026-05-08
 */
@Service
public class BrmEquipmentMaintenanceServiceImpl implements IBrmEquipmentMaintenanceService 
{
    @Autowired
    private BrmEquipmentMaintenanceMapper brmEquipmentMaintenanceMapper;

    @Override
    public BrmEquipmentMaintenance selectBrmEquipmentMaintenanceByMaintenanceId(Long maintenanceId)
    {
        return brmEquipmentMaintenanceMapper.selectBrmEquipmentMaintenanceByMaintenanceId(maintenanceId);
    }

    @Override
    public List<BrmEquipmentMaintenance> selectBrmEquipmentMaintenanceList(BrmEquipmentMaintenance brmEquipmentMaintenance)
    {
        return brmEquipmentMaintenanceMapper.selectBrmEquipmentMaintenanceList(brmEquipmentMaintenance);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int insertBrmEquipmentMaintenance(BrmEquipmentMaintenance brmEquipmentMaintenance)
    {
        brmEquipmentMaintenance.setCreateTime(DateUtils.getNowDate());
        return brmEquipmentMaintenanceMapper.insertBrmEquipmentMaintenance(brmEquipmentMaintenance);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateBrmEquipmentMaintenance(BrmEquipmentMaintenance brmEquipmentMaintenance)
    {
        brmEquipmentMaintenance.setUpdateTime(DateUtils.getNowDate());
        return brmEquipmentMaintenanceMapper.updateBrmEquipmentMaintenance(brmEquipmentMaintenance);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteBrmEquipmentMaintenanceByMaintenanceId(Long maintenanceId)
    {
        return brmEquipmentMaintenanceMapper.deleteBrmEquipmentMaintenanceByMaintenanceId(maintenanceId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteBrmEquipmentMaintenanceByMaintenanceIds(Long[] maintenanceIds)
    {
        return brmEquipmentMaintenanceMapper.deleteBrmEquipmentMaintenanceByMaintenanceIds(maintenanceIds);
    }
}
