package com.yu.dis.service.impl;

import java.util.List;
import com.yu.common.utils.date.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.yu.dis.mapper.DisInterfaceConfigMapper;
import com.yu.dis.domain.DisInterfaceConfig;

/**
 * 接口配置Service业务层处理
 * 
 * @author ruoyi
 * @date 2026-05-14
 */
@Service
public class DisInterfaceConfigServiceImpl 
{
    @Autowired
    private DisInterfaceConfigMapper disInterfaceConfigMapper;

    public DisInterfaceConfig selectDisInterfaceConfigByInterfaceId(Long interfaceId)
    {
        return disInterfaceConfigMapper.selectDisInterfaceConfigByInterfaceId(interfaceId);
    }

    public List<DisInterfaceConfig> selectDisInterfaceConfigList(DisInterfaceConfig disInterfaceConfig)
    {
        return disInterfaceConfigMapper.selectDisInterfaceConfigList(disInterfaceConfig);
    }

    @Transactional(rollbackFor = Exception.class)
    public int insertDisInterfaceConfig(DisInterfaceConfig disInterfaceConfig)
    {
        disInterfaceConfig.setCreateTime(DateUtils.getNowDate());
        return disInterfaceConfigMapper.insertDisInterfaceConfig(disInterfaceConfig);
    }

    @Transactional(rollbackFor = Exception.class)
    public int updateDisInterfaceConfig(DisInterfaceConfig disInterfaceConfig)
    {
        disInterfaceConfig.setUpdateTime(DateUtils.getNowDate());
        return disInterfaceConfigMapper.updateDisInterfaceConfig(disInterfaceConfig);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteDisInterfaceConfigByInterfaceId(Long interfaceId)
    {
        return disInterfaceConfigMapper.deleteDisInterfaceConfigByInterfaceId(interfaceId);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteDisInterfaceConfigByInterfaceIds(Long[] interfaceIds)
    {
        return disInterfaceConfigMapper.deleteDisInterfaceConfigByInterfaceIds(interfaceIds);
    }
}
