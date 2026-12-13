package com.yu.portal.service.impl;

import java.util.List;
import com.yu.common.utils.date.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.yu.portal.mapper.PortalBannerMapper;
import com.yu.portal.domain.PortalBanner;

/**
 * 门户轮播Service业务层处理
 *
 * @author ruoyi
 * @date 2026-07-13
 */
@Service
public class PortalBannerServiceImpl
{
    @Autowired
    private PortalBannerMapper portalBannerMapper;

    public List<PortalBanner> selectPortalBannerList(PortalBanner portalBanner)
    {
        return portalBannerMapper.selectPortalBannerList(portalBanner);
    }

    public PortalBanner selectPortalBannerById(Long bannerId)
    {
        return portalBannerMapper.selectPortalBannerById(bannerId);
    }

    public List<PortalBanner> selectActiveBanners()
    {
        return portalBannerMapper.selectActiveBanners();
    }

    @Transactional(rollbackFor = Exception.class)
    public int insertPortalBanner(PortalBanner portalBanner)
    {
        portalBanner.setCreateTime(DateUtils.getNowDate());
        return portalBannerMapper.insertPortalBanner(portalBanner);
    }

    @Transactional(rollbackFor = Exception.class)
    public int updatePortalBanner(PortalBanner portalBanner)
    {
        portalBanner.setUpdateTime(DateUtils.getNowDate());
        return portalBannerMapper.updatePortalBanner(portalBanner);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deletePortalBannerByIds(Long[] bannerIds)
    {
        return portalBannerMapper.deletePortalBannerByIds(bannerIds);
    }
}
