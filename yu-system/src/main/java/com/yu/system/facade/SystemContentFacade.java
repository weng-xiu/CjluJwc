package com.yu.system.facade;

import com.yu.common.core.domain.entity.SysMenu;
import com.yu.common.core.domain.model.TreeSelect;
import com.yu.system.domain.DataChangeAudit;
import com.yu.system.domain.SysNotice;
import com.yu.system.domain.vo.RouterVo;
import java.util.List;
import java.util.Map;

/**
 * 系统域内容门面（A-2）。
 *
 * <p>管理端只通过本门面使用菜单、公告、公告已读与字段级变更审计能力，不再直接依赖 system 服务实现。</p>
 *
 * @author cjlu
 */
public interface SystemContentFacade
{
    /** 委托 {@code SysMenuServiceImpl#buildMenus}。 */
    List<RouterVo> buildMenus(List<SysMenu> menus);

    /** 委托 {@code SysMenuServiceImpl#selectMenuTreeByUserId}。 */
    List<SysMenu> selectMenuTreeByUserId(Long userId);

    /** 委托 {@code SysMenuServiceImpl#buildMenuTreeSelect}。 */
    List<TreeSelect> buildMenuTreeSelect(List<SysMenu> menus);

    /** 委托 {@code SysMenuServiceImpl#checkMenuExistRole}。 */
    boolean checkMenuExistRole(Long menuId);

    /** 委托 {@code SysMenuServiceImpl#checkMenuNameUnique}。 */
    boolean checkMenuNameUnique(SysMenu menu);

    /** 委托 {@code SysMenuServiceImpl#checkRouteConfigUnique}。 */
    boolean checkRouteConfigUnique(SysMenu menu);

    /** 委托 {@code SysMenuServiceImpl#deleteMenuById}。 */
    int deleteMenuById(Long menuId);

    /** 委托 {@code SysMenuServiceImpl#hasChildByMenuId}。 */
    boolean hasChildByMenuId(Long menuId);

    /** 委托 {@code SysMenuServiceImpl#insertMenu}。 */
    int insertMenu(SysMenu menu);

    /** 委托 {@code SysMenuServiceImpl#selectMenuById}。 */
    SysMenu selectMenuById(Long menuId);

    /** 委托 {@code SysMenuServiceImpl#selectMenuList}。 */
    List<SysMenu> selectMenuList(Long userId);

    /** 委托 {@code SysMenuServiceImpl#selectMenuList}。 */
    List<SysMenu> selectMenuList(SysMenu menu, Long userId);

    /** 委托 {@code SysMenuServiceImpl#selectMenuListByPlatform}。 */
    List<SysMenu> selectMenuListByPlatform(Long userId, String platform);

    /** 委托 {@code SysMenuServiceImpl#selectMenuListByRoleId}。 */
    List<Long> selectMenuListByRoleId(Long roleId);

    /** 委托 {@code SysMenuServiceImpl#selectMenuListByRoleIdAndPlatform}。 */
    List<Long> selectMenuListByRoleIdAndPlatform(Long roleId, String platform);

    /** 委托 {@code SysMenuServiceImpl#updateMenu}。 */
    int updateMenu(SysMenu menu);

    /** 委托 {@code SysMenuServiceImpl#updateMenuSort}。 */
    void updateMenuSort(String[] menuIds, String[] orderNums);

    /** 委托 {@code SysNoticeServiceImpl#deleteNoticeByIds}。 */
    int deleteNoticeByIds(Long[] noticeIds);

    /** 委托 {@code SysNoticeServiceImpl#insertNotice}。 */
    int insertNotice(SysNotice notice);

    /** 委托 {@code SysNoticeServiceImpl#selectNoticeById}。 */
    SysNotice selectNoticeById(Long noticeId);

    /** 委托 {@code SysNoticeServiceImpl#selectNoticeList}。 */
    List<SysNotice> selectNoticeList(SysNotice notice);

    /** 委托 {@code SysNoticeServiceImpl#updateNotice}。 */
    int updateNotice(SysNotice notice);

    /** 委托 {@code SysNoticeReadServiceImpl#deleteByNoticeIds}。 */
    void deleteByNoticeIds(Long[] noticeIds);

    /** 委托 {@code SysNoticeReadServiceImpl#markRead}。 */
    void markRead(Long noticeId, Long userId);

    /** 委托 {@code SysNoticeReadServiceImpl#markReadBatch}。 */
    void markReadBatch(Long userId, Long[] noticeIds);

    /** 委托 {@code SysNoticeReadServiceImpl#selectNoticeListWithReadStatus}。 */
    List<SysNotice> selectNoticeListWithReadStatus(Long userId, int limit);

    /** 委托 {@code SysNoticeReadServiceImpl#selectReadUsersByNoticeId}。 */
    List<Map<String, Object>> selectReadUsersByNoticeId(Long noticeId, String searchValue);

    /** 委托 {@code DataChangeAuditServiceImpl#selectByBiz}。 */
    List<DataChangeAudit> selectByBiz(String entityType, String bizId);

    /** 委托 {@code DataChangeAuditServiceImpl#selectDataChangeAuditList}。 */
    List<DataChangeAudit> selectDataChangeAuditList(DataChangeAudit dataChangeAudit);
}
