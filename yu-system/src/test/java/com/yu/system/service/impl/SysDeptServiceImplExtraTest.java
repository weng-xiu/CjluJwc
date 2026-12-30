package com.yu.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.brm.facade.BrmCollaborationFacade;
import com.yu.common.core.domain.entity.SysDept;
import com.yu.common.core.domain.model.TreeSelect;
import com.yu.common.exception.ServiceException;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.common.utils.spring.SpringUtils;
import com.yu.system.mapper.SysDeptMapper;
import com.yu.system.mapper.SysRoleMapper;

/**
 * 部门服务补充测试：列表/树委托、数据权限校验、更新分支与空 parentId 子节点过滤。
 */
@ExtendWith(MockitoExtension.class)
class SysDeptServiceImplExtraTest
{
    @Mock
    private SysDeptMapper deptMapper;

    @Mock
    private SysRoleMapper roleMapper;

    @Mock
    private BrmCollaborationFacade brmDepartmentService;

    @InjectMocks
    private SysDeptServiceImpl deptService;

    private static SysDept dept(Long id, Long parentId, String ancestors, String status)
    {
        SysDept d = new SysDept();
        d.setDeptId(id);
        d.setParentId(parentId);
        d.setAncestors(ancestors);
        d.setDeptName("d" + id);
        d.setStatus(status);
        return d;
    }

    @Test
    @DisplayName("selectDeptList/selectDeptTreeList：列表透传，树转换经 AOP 代理调用")
    void listAndTreeDelegation()
    {
        SysDept query = dept(null, null, null, "0");
        SysDept root = dept(100L, 0L, "0", "0");
        SysDept child = dept(101L, 100L, "0,100", "0");
        SysDept orphan = dept(102L, null, "0", "0");
        when(deptMapper.selectDeptList(query)).thenReturn(new ArrayList<>(List.of(root, child, orphan)));

        assertEquals(3, deptService.selectDeptList(query).size());

        try (MockedStatic<SpringUtils> spring = mockStatic(SpringUtils.class))
        {
            spring.when(() -> SpringUtils.getAopProxy(any())).thenReturn(deptService);
            List<TreeSelect> tree = deptService.selectDeptTreeList(query);
            assertEquals(2, tree.size());
        }
    }

    @Test
    @DisplayName("checkDeptDataScope：管理员/null 跳过，无权限抛异常，有权限放行")
    void checkDeptDataScopeBranches()
    {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class);
                MockedStatic<SpringUtils> spring = mockStatic(SpringUtils.class))
        {
            spring.when(() -> SpringUtils.getAopProxy(any())).thenReturn(deptService);
            security.when(SecurityUtils::isAdmin).thenReturn(true);
            deptService.checkDeptDataScope(200L);
            verify(deptMapper, never()).selectDeptList(any());

            security.when(SecurityUtils::isAdmin).thenReturn(false);
            deptService.checkDeptDataScope(null);

            when(deptMapper.selectDeptList(any(SysDept.class))).thenReturn(new ArrayList<>());
            assertThrows(ServiceException.class, () -> deptService.checkDeptDataScope(200L));

            when(deptMapper.selectDeptList(any(SysDept.class))).thenReturn(List.of(dept(200L, 0L, "0", "0")));
            deptService.checkDeptDataScope(200L);
        }
    }

    @Test
    @DisplayName("updateDept：父/旧部门缺失走跳过分支，正常状态且有祖先时同步启用上级部门")
    void updateDeptBranches()
    {
        SysDept target = dept(10L, 20L, "0,20", "0");
        when(deptMapper.selectDeptById(20L)).thenReturn(null);
        when(deptMapper.selectDeptById(10L)).thenReturn(null);
        when(deptMapper.updateDept(target)).thenReturn(1);

        assertEquals(1, deptService.updateDept(target));
        verify(deptMapper, never()).updateDeptChildren(any());
        verify(deptMapper).updateDeptStatusNormal(any());

        SysDept noAncestor = dept(11L, 20L, "", "0");
        when(deptMapper.selectDeptById(20L)).thenReturn(null);
        when(deptMapper.selectDeptById(11L)).thenReturn(null);
        when(deptMapper.updateDept(noAncestor)).thenReturn(1);
        assertEquals(1, deptService.updateDept(noAncestor));
        verify(deptMapper, org.mockito.Mockito.times(1)).updateDeptStatusNormal(any());

        SysDept rootAncestor = dept(12L, 20L, "0", "1");
        when(deptMapper.selectDeptById(20L)).thenReturn(null);
        when(deptMapper.selectDeptById(12L)).thenReturn(null);
        when(deptMapper.updateDept(rootAncestor)).thenReturn(1);
        assertEquals(1, deptService.updateDept(rootAncestor));
        verify(deptMapper, org.mockito.Mockito.times(1)).updateDeptStatusNormal(any());
        verify(brmDepartmentService, org.mockito.Mockito.times(3)).upsertFromSysDept(any());
    }

    @Test
    @DisplayName("getChildList：忽略 parentId 为空的节点后正常挂载")
    void buildTreeSkipsNullParentId()
    {
        SysDept root = dept(1L, 0L, "0", "0");
        SysDept child = dept(2L, 1L, "0,1", "0");
        SysDept noParent = dept(3L, null, "0", "0");

        List<SysDept> tree = deptService.buildDeptTree(new ArrayList<>(List.of(root, child, noParent)));

        assertTrue(tree.containsAll(List.of(root, noParent)));
        assertEquals(1, root.getChildren().size());
        assertEquals(2L, root.getChildren().get(0).getDeptId());
    }
}
