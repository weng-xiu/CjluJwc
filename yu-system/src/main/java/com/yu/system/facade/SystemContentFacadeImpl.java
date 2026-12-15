package com.yu.system.facade;

import com.yu.common.core.domain.entity.SysMenu;
import com.yu.common.core.domain.model.TreeSelect;
import com.yu.system.domain.DataChangeAudit;
import com.yu.system.domain.SysNotice;
import com.yu.system.domain.vo.RouterVo;
import com.yu.system.service.impl.DataChangeAuditServiceImpl;
import com.yu.system.service.impl.SysMenuServiceImpl;
import com.yu.system.service.impl.SysNoticeReadServiceImpl;
import com.yu.system.service.impl.SysNoticeServiceImpl;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 系统域内容门面（A-2）实现：只做委托，不含业务逻辑。
 *
 * @author cjlu
 */
@Component
public class SystemContentFacadeImpl implements SystemContentFacade
{
    @Autowired
    private SysMenuServiceImpl sysMenuServiceImpl;

    @Autowired
    private SysNoticeServiceImpl sysNoticeServiceImpl;

    @Autowired
    private SysNoticeReadServiceImpl sysNoticeReadServiceImpl;

    @Autowired
    private DataChangeAuditServiceImpl dataChangeAuditServiceImpl;

    @Override
    public List<RouterVo> buildMenus(List<SysMenu> menus)
    {
        return sysMenuServiceImpl.buildMenus(menus);
    }

    @Override
    public List<SysMenu> selectMenuTreeByUserId(Long userId)
    {
        return sysMenuServiceImpl.selectMenuTreeByUserId(userId);
    }

    @Override
    public List<TreeSelect> buildMenuTreeSelect(List<SysMenu> menus)
    {
        return sysMenuServiceImpl.buildMenuTreeSelect(menus);
    }

    @Override
    public boolean checkMenuExistRole(Long menuId)
    {
        return sysMenuServiceImpl.checkMenuExistRole(menuId);
    }

    @Override
    public boolean checkMenuNameUnique(SysMenu menu)
    {
        return sysMenuServiceImpl.checkMenuNameUnique(menu);
    }

    @Override
    public boolean checkRouteConfigUnique(SysMenu menu)
    {
        return sysMenuServiceImpl.checkRouteConfigUnique(menu);
    }

    @Override
    public int deleteMenuById(Long menuId)
    {
        return sysMenuServiceImpl.deleteMenuById(menuId);
    }

    @Override
    public boolean hasChildByMenuId(Long menuId)
    {
        return sysMenuServiceImpl.hasChildByMenuId(menuId);
    }

    @Override
    public int insertMenu(SysMenu menu)
    {
        return sysMenuServiceImpl.insertMenu(menu);
    }

    @Override
    public SysMenu selectMenuById(Long menuId)
    {
        return sysMenuServiceImpl.selectMenuById(menuId);
    }

    @Override
    public List<SysMenu> selectMenuList(Long userId)
    {
        return sysMenuServiceImpl.selectMenuList(userId);
    }

    @Override
    public List<SysMenu> selectMenuList(SysMenu menu, Long userId)
    {
        return sysMenuServiceImpl.selectMenuList(menu, userId);
    }

    @Override
    public List<SysMenu> selectMenuListByPlatform(Long userId, String platform)
    {
        return sysMenuServiceImpl.selectMenuListByPlatform(userId, platform);
    }

    @Override
    public List<Long> selectMenuListByRoleId(Long roleId)
    {
        return sysMenuServiceImpl.selectMenuListByRoleId(roleId);
    }

    @Override
    public List<Long> selectMenuListByRoleIdAndPlatform(Long roleId, String platform)
    {
        return sysMenuServiceImpl.selectMenuListByRoleIdAndPlatform(roleId, platform);
    }

    @Override
    public int updateMenu(SysMenu menu)
    {
        return sysMenuServiceImpl.updateMenu(menu);
    }

    @Override
    public void updateMenuSort(String[] menuIds, String[] orderNums)
    {
        sysMenuServiceImpl.updateMenuSort(menuIds, orderNums);
    }

    @Override
    public int deleteNoticeByIds(Long[] noticeIds)
    {
        return sysNoticeServiceImpl.deleteNoticeByIds(noticeIds);
    }

    @Override
    public int insertNotice(SysNotice notice)
    {
        return sysNoticeServiceImpl.insertNotice(notice);
    }

    @Override
    public SysNotice selectNoticeById(Long noticeId)
    {
        return sysNoticeServiceImpl.selectNoticeById(noticeId);
    }

    @Override
    public List<SysNotice> selectNoticeList(SysNotice notice)
    {
        return sysNoticeServiceImpl.selectNoticeList(notice);
    }

    @Override
    public int updateNotice(SysNotice notice)
    {
        return sysNoticeServiceImpl.updateNotice(notice);
    }

    @Override
    public void deleteByNoticeIds(Long[] noticeIds)
    {
        sysNoticeReadServiceImpl.deleteByNoticeIds(noticeIds);
    }

    @Override
    public void markRead(Long noticeId, Long userId)
    {
        sysNoticeReadServiceImpl.markRead(noticeId, userId);
    }

    @Override
    public void markReadBatch(Long userId, Long[] noticeIds)
    {
        sysNoticeReadServiceImpl.markReadBatch(userId, noticeIds);
    }

    @Override
    public List<SysNotice> selectNoticeListWithReadStatus(Long userId, int limit)
    {
        return sysNoticeReadServiceImpl.selectNoticeListWithReadStatus(userId, limit);
    }

    @Override
    public List<Map<String, Object>> selectReadUsersByNoticeId(Long noticeId, String searchValue)
    {
        return sysNoticeReadServiceImpl.selectReadUsersByNoticeId(noticeId, searchValue);
    }

    @Override
    public List<DataChangeAudit> selectByBiz(String entityType, String bizId)
    {
        return dataChangeAuditServiceImpl.selectByBiz(entityType, bizId);
    }

    @Override
    public List<DataChangeAudit> selectDataChangeAuditList(DataChangeAudit dataChangeAudit)
    {
        return dataChangeAuditServiceImpl.selectDataChangeAuditList(dataChangeAudit);
    }
}
