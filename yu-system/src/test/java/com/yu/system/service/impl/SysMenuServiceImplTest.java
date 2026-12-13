package com.yu.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.common.constant.MenuConstants;
import com.yu.common.constant.UserConstants;
import com.yu.common.core.domain.entity.SysMenu;
import com.yu.common.core.domain.entity.SysRole;
import com.yu.common.exception.ServiceException;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.system.domain.vo.RouterVo;
import com.yu.system.mapper.SysMenuMapper;
import com.yu.system.mapper.SysRoleMapper;
import com.yu.system.mapper.SysRoleMenuMapper;

/**
 * 菜单服务测试（G5 覆盖率爬坡 · yu-system）。
 *
 * <p>菜单树、路由与唯一性校验直接决定师生能看到哪些页面：树断链会造成页面消失，
 * 路由冲突会被 Vue Router 静默覆盖，唯一性判错则会让合法修改被拒。本类不启动容器，
 * 只把 Mapper 结果作为输入，逐条验证这些纯编排逻辑。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
class SysMenuServiceImplTest
{
    @Mock
    private SysMenuMapper menuMapper;

    @Mock
    private SysRoleMapper roleMapper;

    @Mock
    private SysRoleMenuMapper roleMenuMapper;

    @InjectMocks
    private SysMenuServiceImpl menuService;

    private static SysMenu menu(Long id, Long parentId, String name, String path, String type, String component)
    {
        SysMenu menu = new SysMenu();
        menu.setMenuId(id);
        menu.setParentId(parentId);
        menu.setMenuName(name);
        menu.setPath(path);
        menu.setMenuType(type);
        menu.setComponent(component);
        menu.setIsFrame(UserConstants.NO_FRAME);
        menu.setIsCache("0");
        menu.setVisible("0");
        return menu;
    }

    @Test
    @DisplayName("菜单查询：管理员走全量 Mapper，普通用户带 userId 走权限 Mapper")
    void selectMenuList_separatesAdminAndUser()
    {
        SysMenu query = new SysMenu();
        List<SysMenu> all = List.of(menu(1L, 0L, "系统", "system", UserConstants.TYPE_DIR, null));
        when(menuMapper.selectMenuList(query)).thenReturn(all);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(() -> SecurityUtils.isAdmin(1L)).thenReturn(true);
            assertSame(all, menuService.selectMenuList(query, 1L));
            verify(menuMapper, never()).selectMenuListByUserId(any());

            security.when(() -> SecurityUtils.isAdmin(2L)).thenReturn(false);
            List<SysMenu> mine = List.of(menu(2L, 1L, "用户", "user", UserConstants.TYPE_MENU, "system/user/index"));
            when(menuMapper.selectMenuListByUserId(query)).thenReturn(mine);
            assertSame(mine, menuService.selectMenuList(query, 2L));
            assertEquals(2L, query.getParams().get("userId"));
        }
    }

    @Test
    @DisplayName("权限集合：按逗号拆分、去空格并忽略空权限")
    void selectPerms_splitsAndDeduplicates()
    {
        when(menuMapper.selectMenuPermsByUserId(7L))
                .thenReturn(Arrays.asList(" system:user:list, system:user:query ", "", "system:user:list", null));
        when(menuMapper.selectMenuPermsByRoleId(8L)).thenReturn(List.of("tpm:enroll:edit,tpm:enroll:remove"));

        Set<String> userPerms = menuService.selectMenuPermsByUserId(7L);
        Set<String> rolePerms = menuService.selectMenuPermsByRoleId(8L);

        assertEquals(Set.of("system:user:list", "system:user:query"), userPerms);
        assertEquals(Set.of("tpm:enroll:edit", "tpm:enroll:remove"), rolePerms);
    }

    @Test
    @DisplayName("菜单树：管理员与普通用户使用不同来源，并递归挂载三级节点")
    void selectMenuTreeByUserId_recursesForBothRoles()
    {
        SysMenu root = menu(1L, 0L, "教务", "tpm", UserConstants.TYPE_DIR, null);
        SysMenu child = menu(2L, 1L, "选课", "enroll", UserConstants.TYPE_MENU, "tpm/enroll/index");
        SysMenu leaf = menu(3L, 2L, "名单", "list", UserConstants.TYPE_MENU, "tpm/enroll/list");
        List<SysMenu> flat = new ArrayList<>(List.of(leaf, child, root));
        when(menuMapper.selectMenuTreeAll()).thenReturn(flat);
        when(menuMapper.selectMenuTreeByUserId(9L)).thenReturn(flat);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(() -> SecurityUtils.isAdmin(1L)).thenReturn(true);
            List<SysMenu> adminTree = menuService.selectMenuTreeByUserId(1L);
            assertEquals(1, adminTree.size());
            assertEquals(3L, adminTree.get(0).getChildren().get(0).getChildren().get(0).getMenuId());

            security.when(() -> SecurityUtils.isAdmin(9L)).thenReturn(false);
            List<SysMenu> userTree = menuService.selectMenuTreeByUserId(9L);
            assertEquals(1, userTree.size());
            verify(menuMapper).selectMenuTreeByUserId(9L);
        }
    }

    @Test
    @DisplayName("角色菜单：严格勾选模式来自角色配置并原样传给 Mapper")
    void roleMenuQueries_preserveStrictCheck()
    {
        SysRole role = new SysRole();
        role.setMenuCheckStrictly(true);
        when(roleMapper.selectRoleById(4L)).thenReturn(role);
        List<Long> checked = List.of(10L, 11L);
        when(menuMapper.selectMenuListByRoleId(4L, true)).thenReturn(checked);
        when(menuMapper.selectMenuListByRoleIdAndPlatform(4L, MenuConstants.PLATFORM_PORTAL, true))
                .thenReturn(List.of(20L));

        assertSame(checked, menuService.selectMenuListByRoleId(4L));
        assertEquals(List.of(20L), menuService.selectMenuListByRoleIdAndPlatform(4L, MenuConstants.PLATFORM_PORTAL));
    }

    @Test
    @DisplayName("平台菜单：门户与管理端按菜单 ID 边界过滤，管理员不做二次过滤")
    void selectMenuListByPlatform_filtersByBoundary()
    {
        List<SysMenu> rows = new ArrayList<>(List.of(
                menu(2499L, 0L, "管理端边界", "a", UserConstants.TYPE_MENU, "a"),
                menu(2500L, 0L, "门户下边界", "p1", UserConstants.TYPE_MENU, "p1"),
                menu(2599L, 0L, "门户上边界", "p2", UserConstants.TYPE_MENU, "p2"),
                menu(2600L, 0L, "越界", "x", UserConstants.TYPE_MENU, "x")));
        when(menuMapper.selectMenuTreeByUserId(2L)).thenReturn(rows);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(() -> SecurityUtils.isAdmin(2L)).thenReturn(false);
            assertEquals(List.of(2500L, 2599L), menuService.selectMenuListByPlatform(2L, MenuConstants.PLATFORM_PORTAL)
                    .stream().map(SysMenu::getMenuId).toList());
            assertEquals(List.of(2499L), menuService.selectMenuListByPlatform(2L, MenuConstants.PLATFORM_ADMIN)
                    .stream().map(SysMenu::getMenuId).toList());

            security.when(() -> SecurityUtils.isAdmin(1L)).thenReturn(true);
            when(menuMapper.selectMenuListByPlatform(MenuConstants.PLATFORM_PORTAL)).thenReturn(rows);
            assertSame(rows, menuService.selectMenuListByPlatform(1L, MenuConstants.PLATFORM_PORTAL));
        }
    }

    @Test
    @DisplayName("路由构建：一级目录递归子路由，保留隐藏、缓存、查询参数等元数据")
    void buildMenus_directoryRecursesAndKeepsMeta()
    {
        SysMenu root = menu(1L, 0L, "系统管理", "system", UserConstants.TYPE_DIR, null);
        root.setVisible("1");
        root.setQuery("{\"from\":\"menu\"}");
        SysMenu child = menu(2L, 1L, "用户管理", "user", UserConstants.TYPE_MENU, "system/user/index");
        child.setRouteName("UserManage");
        child.setIsCache("1");
        root.setChildren(new ArrayList<>(List.of(child)));

        RouterVo router = menuService.buildMenus(List.of(root)).get(0);

        assertTrue(router.getAlwaysShow());
        assertEquals("noRedirect", router.getRedirect());
        assertTrue(router.getHidden());
        assertEquals(UserConstants.LAYOUT, router.getComponent());
        assertEquals("{\"from\":\"menu\"}", router.getQuery());
        assertEquals("UserManage", router.getChildren().get(0).getName());
        assertTrue(router.getChildren().get(0).getMeta().isNoCache());
        assertEquals("system/user/index", router.getChildren().get(0).getComponent());
    }

    @Test
    @DisplayName("路由构建：一级无框架菜单转换为 Layout 下单一路由")
    void buildMenus_topLevelMenuBecomesFrameChild()
    {
        SysMenu top = menu(1L, 0L, "首页", "index", UserConstants.TYPE_MENU, "home/index");

        RouterVo router = menuService.buildMenus(List.of(top)).get(0);

        assertEquals("", router.getName());
        assertEquals("/", router.getPath());
        assertNull(router.getMeta());
        assertEquals("index", router.getChildren().get(0).getPath());
        assertEquals("home/index", router.getChildren().get(0).getComponent());
        assertEquals("首页", router.getChildren().get(0).getMeta().getTitle());
    }

    @Test
    @DisplayName("路由构建：根外链与子级外链分别生成 InnerLink 路由")
    void buildMenus_innerLinksAtRootAndChild()
    {
        SysMenu rootLink = menu(1L, 0L, "学校官网", "https://www.example.edu.cn", UserConstants.TYPE_MENU, null);
        SysMenu childLink = menu(2L, 1L, "子外链", "http://example.edu.cn/news", UserConstants.TYPE_MENU, null);

        RouterVo rootRouter = menuService.buildMenus(List.of(rootLink)).get(0);
        RouterVo childRouter = menuService.buildMenus(List.of(childLink)).get(0);

        assertEquals("/", rootRouter.getPath());
        assertEquals(UserConstants.INNER_LINK, rootRouter.getChildren().get(0).getComponent());
        assertEquals("example/edu/cn", rootRouter.getChildren().get(0).getPath());
        assertEquals("https://www.example.edu.cn", rootRouter.getChildren().get(0).getMeta().getLink());
        assertEquals("example/edu/cn/news", childRouter.getPath());
        assertEquals(UserConstants.INNER_LINK, childRouter.getComponent());
    }

    @Test
    @DisplayName("组件解析：无组件目录使用 ParentView，普通菜单使用配置组件")
    void getComponent_parentViewAndConfigured()
    {
        SysMenu dir = menu(2L, 1L, "目录", "dir", UserConstants.TYPE_DIR, null);
        SysMenu page = menu(3L, 1L, "页面", "page", UserConstants.TYPE_MENU, "custom/page");

        assertEquals(UserConstants.PARENT_VIEW, menuService.getComponent(dir));
        assertEquals("custom/page", menuService.getComponent(page));
        assertEquals(UserConstants.LAYOUT, menuService.getComponent(menu(1L, 0L, "根", "root", UserConstants.TYPE_DIR, null)));
    }

    @Test
    @DisplayName("树结构：无顶级节点时原样返回，下拉树保持层级")
    void buildMenuTree_fallbackAndSelect()
    {
        SysMenu a = menu(1L, 2L, "甲", "a", UserConstants.TYPE_MENU, "a");
        SysMenu b = menu(2L, 1L, "乙", "b", UserConstants.TYPE_MENU, "b");
        List<SysMenu> cyclic = List.of(a, b);
        assertSame(cyclic, menuService.buildMenuTree(cyclic));

        SysMenu root = menu(10L, 0L, "根", "root", UserConstants.TYPE_DIR, null);
        SysMenu child = menu(11L, 10L, "子", "child", UserConstants.TYPE_MENU, "child");
        List<com.yu.common.core.domain.model.TreeSelect> tree = menuService.buildMenuTreeSelect(List.of(child, root));
        assertEquals(10L, tree.get(0).getId());
        assertEquals(11L, tree.get(0).getChildren().get(0).getId());
    }

    @Test
    @DisplayName("名称唯一性：同 ID 可修改，其他 ID 占用同名同级名称则拒绝")
    void checkMenuNameUnique_ignoresSelfOnly()
    {
        SysMenu query = menu(1L, 0L, "用户", "user", UserConstants.TYPE_MENU, "user");
        SysMenu existing = menu(1L, 0L, "用户", "user", UserConstants.TYPE_MENU, "user");
        when(menuMapper.checkMenuNameUnique("用户", 0L)).thenReturn(existing);
        assertTrue(menuService.checkMenuNameUnique(query));

        existing.setMenuId(2L);
        assertFalse(menuService.checkMenuNameUnique(query));
    }

    @Test
    @DisplayName("路由唯一性：同级路径、根路径与全局路由名三类冲突均拒绝")
    void checkRouteConfigUnique_detectsThreeConflictKinds()
    {
        SysMenu query = menu(1L, 10L, "页面", "same", UserConstants.TYPE_MENU, "page");
        query.setRouteName("SameRoute");

        SysMenu sibling = menu(2L, 10L, "同级", "SAME", UserConstants.TYPE_MENU, "other");
        when(menuMapper.selectMenusByPathOrRouteName("same", "SameRoute")).thenReturn(List.of(sibling));
        assertFalse(menuService.checkRouteConfigUnique(query));

        query.setParentId(0L);
        sibling.setParentId(20L);
        when(menuMapper.selectMenusByPathOrRouteName("same", "SameRoute")).thenReturn(List.of(sibling));
        assertFalse(menuService.checkRouteConfigUnique(query));

        query.setParentId(10L);
        sibling.setParentId(20L);
        sibling.setPath("other");
        sibling.setRouteName("samERoute");
        when(menuMapper.selectMenusByPathOrRouteName("same", "SameRoute")).thenReturn(List.of(sibling));
        assertFalse(menuService.checkRouteConfigUnique(query));

        sibling.setRouteName("Different");
        when(menuMapper.selectMenusByPathOrRouteName("same", "SameRoute")).thenReturn(List.of(sibling));
        assertTrue(menuService.checkRouteConfigUnique(query));
    }

    @Test
    @DisplayName("菜单排序：按输入顺序写排序值，持久化异常转成可读业务异常")
    void updateMenuSort_convertsAndWrapsFailure()
    {
        menuService.updateMenuSort(new String[] { "11", "12" }, new String[] { "3", "4" });
        ArgumentCaptor<SysMenu> captor = ArgumentCaptor.forClass(SysMenu.class);
        verify(menuMapper, org.mockito.Mockito.times(2)).updateMenuSort(captor.capture());
        assertEquals(List.of(11L, 12L), captor.getAllValues().stream().map(SysMenu::getMenuId).toList());
        assertEquals(List.of(3, 4), captor.getAllValues().stream().map(SysMenu::getOrderNum).toList());

        doThrow(new IllegalStateException("db")).when(menuMapper).updateMenuSort(any());
        ServiceException error = assertThrows(ServiceException.class,
                () -> menuService.updateMenuSort(new String[] { "11" }, new String[] { "1" }));
        assertEquals("保存排序异常，请联系管理员", error.getMessage());
    }

    @Test
    @DisplayName("菜单 CRUD 与占用检查：透传返回值，子节点/角色引用按行数判断")
    void crudAndUsageChecks_delegateToMappers()
    {
        SysMenu menu = menu(1L, 0L, "根", "root", UserConstants.TYPE_DIR, null);
        when(menuMapper.insertMenu(menu)).thenReturn(1);
        when(menuMapper.updateMenu(menu)).thenReturn(1);
        when(menuMapper.deleteMenuById(1L)).thenReturn(1);
        when(menuMapper.hasChildByMenuId(1L)).thenReturn(1);
        when(roleMenuMapper.checkMenuExistRole(1L)).thenReturn(0);

        assertEquals(1, menuService.insertMenu(menu));
        assertEquals(1, menuService.updateMenu(menu));
        assertEquals(1, menuService.deleteMenuById(1L));
        assertTrue(menuService.hasChildByMenuId(1L));
        assertFalse(menuService.checkMenuExistRole(1L));
    }

    @Test
    @DisplayName("路由名称与路径：一级目录补斜杠，显式路由名优先并首字母大写")
    void routeNameAndPath_normalize()
    {
        SysMenu dir = menu(1L, 0L, "目录", "system", UserConstants.TYPE_DIR, null);
        SysMenu page = menu(2L, 1L, "页面", "user", UserConstants.TYPE_MENU, "user");
        page.setRouteName("userManage");

        assertEquals("/system", menuService.getRouterPath(dir));
        assertEquals("UserManage", menuService.getRouteName(page));
        assertEquals("User", menuService.getRouteName(null, "user"));
        assertTrue(menuService.isParentView(menu(3L, 1L, "子目录", "sub", UserConstants.TYPE_DIR, null)));
        assertFalse(menuService.isMenuFrame(page));
    }
}
