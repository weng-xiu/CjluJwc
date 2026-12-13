package com.yu.dis.service.impl;

import java.util.List;
import com.yu.common.utils.date.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.yu.dis.mapper.DisExternalSystemMapper;
import com.yu.dis.domain.DisExternalSystem;

/**
 * 外部系统配置Service业务层处理
 * 
 * @author ruoyi
 * @date 2026-05-14
 */
@Service
public class DisExternalSystemServiceImpl 
{
    @Autowired
    private DisExternalSystemMapper disExternalSystemMapper;

    public DisExternalSystem selectDisExternalSystemBySystemId(Long systemId)
    {
        return disExternalSystemMapper.selectDisExternalSystemBySystemId(systemId);
    }

    public List<DisExternalSystem> selectDisExternalSystemList(DisExternalSystem disExternalSystem)
    {
        return disExternalSystemMapper.selectDisExternalSystemList(disExternalSystem);
    }

    @Transactional(rollbackFor = Exception.class)
    public int insertDisExternalSystem(DisExternalSystem disExternalSystem)
    {
        disExternalSystem.setCreateTime(DateUtils.getNowDate());
        return disExternalSystemMapper.insertDisExternalSystem(disExternalSystem);
    }

    @Transactional(rollbackFor = Exception.class)
    public int updateDisExternalSystem(DisExternalSystem disExternalSystem)
    {
        disExternalSystem.setUpdateTime(DateUtils.getNowDate());
        return disExternalSystemMapper.updateDisExternalSystem(disExternalSystem);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteDisExternalSystemBySystemId(Long systemId)
    {
        return disExternalSystemMapper.deleteDisExternalSystemBySystemId(systemId);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteDisExternalSystemBySystemIds(Long[] systemIds)
    {
        return disExternalSystemMapper.deleteDisExternalSystemBySystemIds(systemIds);
    }
}
