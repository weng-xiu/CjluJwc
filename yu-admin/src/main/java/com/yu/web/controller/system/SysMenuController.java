package com.yu.web.controller.system;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.yu.common.annotation.Log;
import com.yu.common.constant.UserConstants;
import com.yu.common.core.controller.BaseController;
import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.core.domain.entity.SysMenu;
import com.yu.common.enums.BusinessType;
import com.yu.common.utils.text.StringUtils;
import com.yu.system.facade.SystemContentFacade;
import com.yu.web.domain.dto.MenuSortRequest;
import com.yu.web.domain.dto.SysMenuForm;

/**
 * 菜单信息
 * 
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/menu")
public class SysMenuController extends BaseController
{
    @Autowired
    private SystemContentFacade menuService;

    /**
     * 获取菜单列表
     */
    @PreAuthorize("@ss.hasPermi('system:menu:list')")
    @GetMapping("/list")
    public AjaxResult list(SysMenu menu)
    {
        List<SysMenu> menus = menuService.selectMenuList(menu, getUserId());
        return success(menus);
    }

    /**
     * 根据菜单编号获取详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:menu:query')")
    @GetMapping(value = "/{menuId}")
    public AjaxResult getInfo(@PathVariable Long menuId)
    {
        return success(menuService.selectMenuById(menuId));
    }

    /**
     * 获取菜单下拉树列表
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/treeselect")
    public AjaxResult treeselect(SysMenu menu, @RequestParam(value = "platform", required = false) String platform)
    {
        List<SysMenu> menus;
        if (StringUtils.isNotEmpty(platform))
        {
            menus = menuService.selectMenuListByPlatform(getUserId(), platform);
        }
        else
        {
            menus = menuService.selectMenuList(menu, getUserId());
        }
        return success(menuService.buildMenuTreeSelect(menus));
    }

    /**
     * 加载对应角色菜单列表树
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping(value = "/roleMenuTreeselect/{roleId}")
    public AjaxResult roleMenuTreeselect(@PathVariable("roleId") Long roleId, @RequestParam(value = "platform", required = false) String platform)
    {
        List<SysMenu> menus;
        AjaxResult ajax = AjaxResult.success();
        if (StringUtils.isNotEmpty(platform))
        {
            menus = menuService.selectMenuListByPlatform(getUserId(), platform);
            ajax.put("checkedKeys", menuService.selectMenuListByRoleIdAndPlatform(roleId, platform));
        }
        else
        {
            menus = menuService.selectMenuList(getUserId());
            ajax.put("checkedKeys", menuService.selectMenuListByRoleId(roleId));
        }
        ajax.put("menus", menuService.buildMenuTreeSelect(menus));
        return ajax;
    }

    /**
     * 新增菜单
     */
    @PreAuthorize("@ss.hasPermi('system:menu:add')")
    @Log(title = "菜单管理", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody SysMenuForm form)
    {
        SysMenu menu = toEntity(form);
        if (!menuService.checkMenuNameUnique(menu))
        {
            return error("新增菜单'" + menu.getMenuName() + "'失败，菜单名称已存在");
        }
        else if (UserConstants.YES_FRAME.equals(menu.getIsFrame()) && !StringUtils.ishttp(menu.getPath()))
        {
            return error("新增菜单'" + menu.getMenuName() + "'失败，地址必须以http(s)://开头");
        }
        else if (!menuService.checkRouteConfigUnique(menu))
        {
            return error("新增菜单'" + menu.getMenuName() + "'失败，路由名称或地址已存在");
        }
        menu.setCreateBy(getUsername());
        return toAjax(menuService.insertMenu(menu));
    }

    /**
     * 修改菜单
     */
    @PreAuthorize("@ss.hasPermi('system:menu:edit')")
    @Log(title = "菜单管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody SysMenuForm form)
    {
        SysMenu menu = toEntity(form);
        if (!menuService.checkMenuNameUnique(menu))
        {
            return error("修改菜单'" + menu.getMenuName() + "'失败，菜单名称已存在");
        }
        else if (UserConstants.YES_FRAME.equals(menu.getIsFrame()) && !StringUtils.ishttp(menu.getPath()))
        {
            return error("修改菜单'" + menu.getMenuName() + "'失败，地址必须以http(s)://开头");
        }
        else if (menu.getMenuId().equals(menu.getParentId()))
        {
            return error("修改菜单'" + menu.getMenuName() + "'失败，上级菜单不能选择自己");
        }
        else if (!menuService.checkRouteConfigUnique(menu))
        {
            return error("修改菜单'" + menu.getMenuName() + "'失败，路由名称或地址已存在");
        }
        menu.setUpdateBy(getUsername());
        return toAjax(menuService.updateMenu(menu));
    }

    /** 表单 → 领域实体：只搬运客户端可写字段，审计列按登录态回填 */
    private SysMenu toEntity(SysMenuForm form)
    {
        SysMenu menu = new SysMenu();
        menu.setMenuId(form.getMenuId());
        menu.setMenuName(form.getMenuName());
        menu.setParentId(form.getParentId());
        menu.setOrderNum(form.getOrderNum());
        menu.setPath(form.getPath());
        menu.setComponent(form.getComponent());
        menu.setQuery(form.getQuery());
        menu.setRouteName(form.getRouteName());
        menu.setIsFrame(form.getIsFrame());
        menu.setIsCache(form.getIsCache());
        menu.setMenuType(form.getMenuType());
        menu.setVisible(form.getVisible());
        menu.setStatus(form.getStatus());
        menu.setPerms(form.getPerms());
        menu.setIcon(form.getIcon());
        menu.setRemark(form.getRemark());
        return menu;
    }

    /**
     * 保存菜单排序
     */
    @PreAuthorize("@ss.hasPermi('system:menu:edit')")
    @Log(title = "保存菜单排序", businessType = BusinessType.UPDATE)
    @PutMapping("/updateSort")
    public AjaxResult updateSort(@Validated @RequestBody MenuSortRequest request)
    {
        String[] menuIds = request.getMenuIds().split(",");
        String[] orderNums = request.getOrderNums().split(",");
        if (menuIds.length != orderNums.length)
        {
            return error("菜单ID与排序值数量不一致");
        }
        menuService.updateMenuSort(menuIds, orderNums);
        return success();
    }

    /**
     * 删除菜单
     */
    @PreAuthorize("@ss.hasPermi('system:menu:remove')")
    @Log(title = "菜单管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{menuId}")
    public AjaxResult remove(@PathVariable("menuId") Long menuId)
    {
        if (menuService.hasChildByMenuId(menuId))
        {
            return warn("存在子菜单,不允许删除");
        }
        if (menuService.checkMenuExistRole(menuId))
        {
            return warn("菜单已分配,不允许删除");
        }
        return toAjax(menuService.deleteMenuById(menuId));
    }
}