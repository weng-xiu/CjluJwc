package com.yu.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.annotation.Transactional;

import com.yu.common.core.domain.entity.SysRole;
import com.yu.common.exception.ServiceException;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.common.utils.spring.SpringUtils;
import com.yu.system.domain.SysRoleDept;
import com.yu.system.domain.SysRoleMenu;
import com.yu.system.domain.SysUserRole;
import com.yu.system.mapper.SysRoleDeptMapper;
import com.yu.system.mapper.SysRoleMapper;
import com.yu.system.mapper.SysRoleMenuMapper;
import com.yu.system.mapper.SysUserRoleMapper;

/**
 * 角色服务测试（G5 覆盖率爬坡 · yu-system）。
 *
 * <p>角色键直接进入权限集合，菜单、部门与用户关联缺失时必须安全降级；本类同时验证
 * 唯一性、数据范围和管理员保护，防止权限边界在批量编排中被绕过。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
class SysRoleServiceImplTest
{
    @Mock
    private SysRoleMapper roleMapper;

    @Mock
    private SysRoleMenuMapper roleMenuMapper;

    @Mock
    private SysUserRoleMapper userRoleMapper;

    @Mock
    private SysRoleDeptMapper roleDeptMapper;

    @InjectMocks
    private SysRoleServiceImpl roleService;

    @Test
    @DisplayName("角色查询：列表、用户角色、角色详情与使用数量委托 Mapper")
    void roleQueries_delegate()
    {
        SysRole query = new SysRole();
        List<SysRole> roles = List.of(role(1L, "管理员"));
        when(roleMapper.selectRoleList(query)).thenReturn(roles);
        when(roleMapper.selectRoleListByUserId(7L)).thenReturn(List.of(1L));
        when(roleMapper.selectRoleById(1L)).thenReturn(roles.get(0));
        when(userRoleMapper.countUserRoleByRoleId(1L)).thenReturn(3);

        assertSame(roles, roleService.selectRoleList(query));
        assertEquals(List.of(1L), roleService.selectRoleListByUserId(7L));
        assertSame(roles.get(0), roleService.selectRoleById(1L));
        assertEquals(3, roleService.countUserRoleByRoleId(1L));
    }

    @Test
    @DisplayName("用户角色选择：标记已分配角色并保留全部角色")
    void selectRolesByUserId_marksAssignedRoles()
    {
        SysRole first = role(1L, "管理员");
        SysRole second = role(2L, "教师");
        List<SysRole> all = List.of(first, second);
        when(roleMapper.selectRolePermissionByUserId(7L)).thenReturn(List.of(second));
        when(roleMapper.selectRoleList(any())).thenReturn(all);

        try (MockedStatic<SpringUtils> spring = mockStatic(SpringUtils.class))
        {
            spring.when(() -> SpringUtils.getAopProxy(roleService)).thenReturn(roleService);

            List<SysRole> result = roleService.selectRolesByUserId(7L);

            assertSame(all, result);
            assertFalse(first.isFlag());
            assertTrue(second.isFlag());
        }
    }

    @Test
    @DisplayName("权限集合：拆分去空格、去重并忽略 null 与空权限")
    void selectRolePermissionByUserId_splitsTrimsAndFilters()
    {
        when(roleMapper.selectRolePermissionByUserId(7L)).thenReturn(Arrays.asList(
                role(1L, "管理员", " system:user:list, ,system:user:query "),
                role(2L, "空角色", ""),
                role(3L, "空白角色", "   "),
                role(4L, "空键角色", null),
                null));

        Set<String> permissions = roleService.selectRolePermissionByUserId(7L);

        assertEquals(Set.of("system:user:list", "system:user:query"), permissions);
    }

    @Test
    @DisplayName("唯一性校验：同 ID 可修改，不同 ID 或新记录冲突均判重")
    void uniqueChecks_distinguishSameAndDifferentRole()
    {
        SysRole current = role(2L, "教师");
        current.setRoleName("教师");
        current.setRoleKey("teacher");
        when(roleMapper.checkRoleNameUnique("教师"))
                .thenReturn(null, role(2L, "教师"), role(3L, "教师"));
        when(roleMapper.checkRoleKeyUnique("teacher"))
                .thenReturn(null, role(2L, "教师"), role(3L, "教师"));

        assertTrue(roleService.checkRoleNameUnique(current));
        assertTrue(roleService.checkRoleNameUnique(current));
        assertFalse(roleService.checkRoleNameUnique(current));
        assertTrue(roleService.checkRoleKeyUnique(current));
        assertTrue(roleService.checkRoleKeyUnique(current));
        assertFalse(roleService.checkRoleKeyUnique(current));
    }

    @Test
    @DisplayName("管理员保护：超级管理员角色不可操作")
    void checkRoleAllowed_blocksAdminRole()
    {
        assertThrows(ServiceException.class, () -> roleService.checkRoleAllowed(role(1L, "管理员")));
        assertDoesNotThrow(() -> roleService.checkRoleAllowed(role(2L, "教师")));
    }

    @Test
    @DisplayName("数据范围：管理员跳过，普通用户无权角色明确报错")
    void checkRoleDataScope_enforcesNonAdminScope()
    {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class);
                MockedStatic<SpringUtils> spring = mockStatic(SpringUtils.class))
        {
            security.when(SecurityUtils::isAdmin).thenReturn(true);
            roleService.checkRoleDataScope(2L);
            verifyNoInteractions(roleMapper);

            security.when(SecurityUtils::isAdmin).thenReturn(false);
            spring.when(() -> SpringUtils.getAopProxy(roleService)).thenReturn(roleService);
            when(roleMapper.selectRoleList(any())).thenReturn(List.of());
            assertThrows(ServiceException.class, () -> roleService.checkRoleDataScope(2L));

            when(roleMapper.selectRoleList(any())).thenReturn(List.of(role(2L, "教师")));
            assertDoesNotThrow(() -> roleService.checkRoleDataScope(2L));
        }
    }

    @Test
    @DisplayName("新增角色：菜单关联过滤空 ID 并批量写入")
    void insertRole_filtersNullMenuIds()
    {
        SysRole role = role(null, "教师");
        role.setMenuIds(new Long[] { 10L, null, 11L });
        doAnswer(invocation -> {
            invocation.<SysRole>getArgument(0).setRoleId(5L);
            return 1;
        }).when(roleMapper).insertRole(role);
        when(roleMenuMapper.batchRoleMenu(any())).thenReturn(2);

        assertEquals(2, roleService.insertRole(role));

        ArgumentCaptor<List<SysRoleMenu>> captor = ArgumentCaptor.forClass(List.class);
        verify(roleMenuMapper).batchRoleMenu(captor.capture());
        assertEquals(List.of(10L, 11L), captor.getValue().stream().map(SysRoleMenu::getMenuId).toList());
        assertTrue(captor.getValue().stream().allMatch(rm -> rm.getRoleId().equals(5L)));
    }

    @Test
    @DisplayName("空菜单关联：null 与空数组均不调用批量 Mapper")
    void insertRoleMenu_emptyArraysAreSafe()
    {
        SysRole role = role(5L, "教师");
        assertEquals(1, roleService.insertRole(role));
        role.setMenuIds(new Long[0]);
        assertEquals(1, roleService.insertRole(role));

        verify(roleMenuMapper, never()).batchRoleMenu(any());
    }

    @Test
    @DisplayName("修改角色：先更新角色再删除旧菜单关联，最后写新关联")
    void updateRole_replacesMenuRelationsInOrder()
    {
        SysRole role = role(5L, "教师");
        role.setMenuIds(new Long[] { 10L });
        when(roleMenuMapper.batchRoleMenu(any())).thenReturn(1);

        assertEquals(1, roleService.updateRole(role));

        InOrder order = inOrder(roleMapper, roleMenuMapper);
        order.verify(roleMapper).updateRole(role);
        order.verify(roleMenuMapper).deleteRoleMenuByRoleId(5L);
        order.verify(roleMenuMapper).batchRoleMenu(any());
    }

    @Test
    @DisplayName("数据权限：部门关联过滤空 ID，null 数组安全返回")
    void authDataScope_filtersNullDeptIdsAndHandlesNull()
    {
        SysRole role = role(5L, "教师");
        role.setDeptIds(new Long[] { 20L, null, 21L });
        when(roleDeptMapper.batchRoleDept(any())).thenReturn(2);

        assertEquals(2, roleService.authDataScope(role));
        ArgumentCaptor<List<SysRoleDept>> captor = ArgumentCaptor.forClass(List.class);
        verify(roleDeptMapper).batchRoleDept(captor.capture());
        assertEquals(List.of(20L, 21L), captor.getValue().stream().map(SysRoleDept::getDeptId).toList());

        SysRole empty = role(5L, "教师");
        assertEquals(1, roleService.authDataScope(empty));
        verify(roleDeptMapper, times(2)).deleteRoleDeptByRoleId(5L);
    }

    @Test
    @DisplayName("角色状态修改：委托角色 Mapper")
    void updateRoleStatus_delegates()
    {
        SysRole role = role(5L, "教师");
        when(roleMapper.updateRole(role)).thenReturn(1);

        assertEquals(1, roleService.updateRoleStatus(role));
    }

    @Test
    @DisplayName("删除单角色：按菜单、部门、角色顺序清理")
    void deleteRoleById_cleansRelationsBeforeRole()
    {
        when(roleMapper.deleteRoleById(5L)).thenReturn(1);

        assertEquals(1, roleService.deleteRoleById(5L));

        InOrder order = inOrder(roleMenuMapper, roleDeptMapper, roleMapper);
        order.verify(roleMenuMapper).deleteRoleMenuByRoleId(5L);
        order.verify(roleDeptMapper).deleteRoleDeptByRoleId(5L);
        order.verify(roleMapper).deleteRoleById(5L);
    }

    @Test
    @DisplayName("批量删除空入参：返回零且不触碰 Mapper")
    void deleteRoleByIds_emptyInputIsSafe()
    {
        assertEquals(0, roleService.deleteRoleByIds(null));
        assertEquals(0, roleService.deleteRoleByIds(new Long[0]));
        verifyNoInteractions(roleMapper, roleMenuMapper, roleDeptMapper, userRoleMapper);
    }

    @Test
    @DisplayName("批量删除：管理员角色在数据范围校验前即被拒绝")
    void deleteRoleByIds_blocksAdminFirst()
    {
        assertThrows(ServiceException.class, () -> roleService.deleteRoleByIds(new Long[] { 1L }));
        verifyNoInteractions(roleMapper, roleMenuMapper, roleDeptMapper, userRoleMapper);
    }

    @Test
    @DisplayName("批量删除：已分配角色禁止删除，未分配角色执行三级清理")
    void deleteRoleByIds_checksAssignmentsAndDeletes()
    {
        SysRole assigned = role(2L, "教师");
        when(roleMapper.selectRoleById(2L)).thenReturn(assigned);
        when(userRoleMapper.countUserRoleByRoleId(2L)).thenReturn(1);
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::isAdmin).thenReturn(true);
            assertThrows(ServiceException.class, () -> roleService.deleteRoleByIds(new Long[] { 2L }));
        }
        verifyNoInteractions(roleMenuMapper, roleDeptMapper);

        when(userRoleMapper.countUserRoleByRoleId(2L)).thenReturn(0);
        when(roleMenuMapper.deleteRoleMenu(any())).thenReturn(1);
        when(roleDeptMapper.deleteRoleDept(any())).thenReturn(1);
        when(roleMapper.deleteRoleByIds(any())).thenReturn(1);
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::isAdmin).thenReturn(true);
            assertEquals(1, roleService.deleteRoleByIds(new Long[] { 2L }));
        }
        verify(roleMenuMapper).deleteRoleMenu(any());
        verify(roleDeptMapper).deleteRoleDept(any());
        verify(roleMapper).deleteRoleByIds(any());
    }

    @Test
    @DisplayName("用户授权：过滤空用户 ID，空入参不调用批量 Mapper")
    void insertAuthUsers_filtersNullAndHandlesEmpty()
    {
        when(userRoleMapper.batchUserRole(any())).thenReturn(2);
        assertEquals(2, roleService.insertAuthUsers(5L, new Long[] { 7L, null, 8L }));
        ArgumentCaptor<List<SysUserRole>> captor = ArgumentCaptor.forClass(List.class);
        verify(userRoleMapper).batchUserRole(captor.capture());
        assertEquals(List.of(7L, 8L), captor.getValue().stream().map(SysUserRole::getUserId).toList());
        assertTrue(captor.getValue().stream().allMatch(ur -> ur.getRoleId().equals(5L)));

        assertEquals(0, roleService.insertAuthUsers(5L, null));
        assertEquals(0, roleService.insertAuthUsers(5L, new Long[0]));
        assertEquals(0, roleService.insertAuthUsers(5L, new Long[] { null }));
        verify(userRoleMapper, times(1)).batchUserRole(any());
    }

    @Test
    @DisplayName("取消授权：单条与批量委托 Mapper，空数组安全返回")
    void deleteAuthUsers_delegatesAndHandlesEmpty()
    {
        SysUserRole userRole = new SysUserRole();
        userRole.setUserId(7L);
        userRole.setRoleId(5L);
        when(userRoleMapper.deleteUserRoleInfo(userRole)).thenReturn(1);
        when(userRoleMapper.deleteUserRoleInfos(5L, new Long[] { 7L })).thenReturn(1);

        assertEquals(1, roleService.deleteAuthUser(userRole));
        assertEquals(1, roleService.deleteAuthUsers(5L, new Long[] { 7L }));
        assertEquals(0, roleService.deleteAuthUsers(5L, null));
        assertEquals(0, roleService.deleteAuthUsers(5L, new Long[0]));
    }

    @Test
    @DisplayName("写操作事务：角色、菜单、部门与删除路径均声明异常回滚")
    void writeMethods_declareRollbackForException() throws Exception
    {
        assertRollbackOnException("insertRole", SysRole.class);
        assertRollbackOnException("updateRole", SysRole.class);
        assertRollbackOnException("authDataScope", SysRole.class);
        assertRollbackOnException("deleteRoleById", Long.class);
        assertRollbackOnException("deleteRoleByIds", Long[].class);
    }

    private void assertRollbackOnException(String methodName, Class<?> parameterType) throws Exception
    {
        Transactional transactional = SysRoleServiceImpl.class.getMethod(methodName, parameterType)
                .getAnnotation(Transactional.class);
        assertTrue(transactional != null, methodName + " 必须声明事务");
        assertTrue(Arrays.asList(transactional.rollbackFor()).contains(Exception.class));
    }

    private static SysRole role(Long id, String roleKey)
    {
        return role(id, roleKey, roleKey);
    }

    private static SysRole role(Long id, String name, String roleKey)
    {
        SysRole role = new SysRole();
        role.setRoleId(id);
        role.setRoleName(name);
        role.setRoleKey(roleKey);
        return role;
    }
}
