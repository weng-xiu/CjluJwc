package com.yu.portal.service.impl;

import java.util.List;
import com.yu.common.utils.date.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.yu.portal.mapper.PortalColumnMapper;
import com.yu.portal.domain.PortalColumn;

/**
 * 门户栏目Service业务层处理
 *
 * @author ruoyi
 * @date 2026-07-13
 */
@Service
public class PortalColumnServiceImpl
{
    @Autowired
    private PortalColumnMapper portalColumnMapper;

    public List<PortalColumn> selectPortalColumnList(PortalColumn portalColumn)
    {
        return portalColumnMapper.selectPortalColumnList(portalColumn);
    }

    public PortalColumn selectPortalColumnById(Long columnId)
    {
        return portalColumnMapper.selectPortalColumnById(columnId);
    }

    public PortalColumn selectPortalColumnByCode(String columnCode)
    {
        return portalColumnMapper.selectPortalColumnByCode(columnCode);
    }

    @Transactional(rollbackFor = Exception.class)
    public int insertPortalColumn(PortalColumn portalColumn)
    {
        portalColumn.setCreateTime(DateUtils.getNowDate());
        return portalColumnMapper.insertPortalColumn(portalColumn);
    }

    @Transactional(rollbackFor = Exception.class)
    public int updatePortalColumn(PortalColumn portalColumn)
    {
        portalColumn.setUpdateTime(DateUtils.getNowDate());
        return portalColumnMapper.updatePortalColumn(portalColumn);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deletePortalColumnByIds(Long[] columnIds)
    {
        return portalColumnMapper.deletePortalColumnByIds(columnIds);
    }
}
