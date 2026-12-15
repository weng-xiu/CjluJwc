package com.yu.system.facade;

import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.system.service.impl.SysMenuServiceImpl;
import com.yu.system.service.impl.SysNoticeServiceImpl;
import com.yu.system.service.impl.SysNoticeReadServiceImpl;
import com.yu.system.service.impl.DataChangeAuditServiceImpl;

/**
 * 系统域内容门面（A-2）：只验证逐方法原样委托。
 *
 * @author cjlu
 */
@ExtendWith(MockitoExtension.class)
class SystemContentFacadeImplTest
{
    @Mock
    private SysMenuServiceImpl sysMenuServiceImpl;

    @Mock
    private SysNoticeServiceImpl sysNoticeServiceImpl;

    @Mock
    private SysNoticeReadServiceImpl sysNoticeReadServiceImpl;

    @Mock
    private DataChangeAuditServiceImpl dataChangeAuditServiceImpl;

    @InjectMocks
    private SystemContentFacadeImpl facade;

    @Test
    @DisplayName("SysMenuServiceImpl 方法原样委托")
    void delegates_SysMenuServiceImpl()
    {
        facade.buildMenus(null);
        verify(sysMenuServiceImpl).buildMenus(null);

        facade.selectMenuTreeByUserId(0L);
        verify(sysMenuServiceImpl).selectMenuTreeByUserId(0L);

        facade.buildMenuTreeSelect(null);
        verify(sysMenuServiceImpl).buildMenuTreeSelect(null);

        facade.checkMenuExistRole(0L);
        verify(sysMenuServiceImpl).checkMenuExistRole(0L);

        facade.checkMenuNameUnique(null);
        verify(sysMenuServiceImpl).checkMenuNameUnique(null);

        facade.checkRouteConfigUnique(null);
        verify(sysMenuServiceImpl).checkRouteConfigUnique(null);

        facade.deleteMenuById(0L);
        verify(sysMenuServiceImpl).deleteMenuById(0L);

        facade.hasChildByMenuId(0L);
        verify(sysMenuServiceImpl).hasChildByMenuId(0L);

        facade.insertMenu(null);
        verify(sysMenuServiceImpl).insertMenu(null);

        facade.selectMenuById(0L);
        verify(sysMenuServiceImpl).selectMenuById(0L);

        facade.selectMenuList(0L);
        verify(sysMenuServiceImpl).selectMenuList(0L);

        facade.selectMenuList(null, 0L);
        verify(sysMenuServiceImpl).selectMenuList(null, 0L);

        facade.selectMenuListByPlatform(0L, null);
        verify(sysMenuServiceImpl).selectMenuListByPlatform(0L, null);

        facade.selectMenuListByRoleId(0L);
        verify(sysMenuServiceImpl).selectMenuListByRoleId(0L);

        facade.selectMenuListByRoleIdAndPlatform(0L, null);
        verify(sysMenuServiceImpl).selectMenuListByRoleIdAndPlatform(0L, null);

        facade.updateMenu(null);
        verify(sysMenuServiceImpl).updateMenu(null);

        facade.updateMenuSort((String[]) null, (String[]) null);
        verify(sysMenuServiceImpl).updateMenuSort((String[]) null, (String[]) null);
    }

    @Test
    @DisplayName("SysNoticeServiceImpl 方法原样委托")
    void delegates_SysNoticeServiceImpl()
    {
        facade.deleteNoticeByIds((Long[]) null);
        verify(sysNoticeServiceImpl).deleteNoticeByIds((Long[]) null);

        facade.insertNotice(null);
        verify(sysNoticeServiceImpl).insertNotice(null);

        facade.selectNoticeById(0L);
        verify(sysNoticeServiceImpl).selectNoticeById(0L);

        facade.selectNoticeList(null);
        verify(sysNoticeServiceImpl).selectNoticeList(null);

        facade.updateNotice(null);
        verify(sysNoticeServiceImpl).updateNotice(null);
    }

    @Test
    @DisplayName("SysNoticeReadServiceImpl 方法原样委托")
    void delegates_SysNoticeReadServiceImpl()
    {
        facade.deleteByNoticeIds((Long[]) null);
        verify(sysNoticeReadServiceImpl).deleteByNoticeIds((Long[]) null);

        facade.markRead(0L, 0L);
        verify(sysNoticeReadServiceImpl).markRead(0L, 0L);

        facade.markReadBatch(0L, (Long[]) null);
        verify(sysNoticeReadServiceImpl).markReadBatch(0L, (Long[]) null);

        facade.selectNoticeListWithReadStatus(0L, 0);
        verify(sysNoticeReadServiceImpl).selectNoticeListWithReadStatus(0L, 0);

        facade.selectReadUsersByNoticeId(0L, null);
        verify(sysNoticeReadServiceImpl).selectReadUsersByNoticeId(0L, null);
    }

    @Test
    @DisplayName("DataChangeAuditServiceImpl 方法原样委托")
    void delegates_DataChangeAuditServiceImpl()
    {
        facade.selectByBiz(null, null);
        verify(dataChangeAuditServiceImpl).selectByBiz(null, null);

        facade.selectDataChangeAuditList(null);
        verify(dataChangeAuditServiceImpl).selectDataChangeAuditList(null);
    }
}
