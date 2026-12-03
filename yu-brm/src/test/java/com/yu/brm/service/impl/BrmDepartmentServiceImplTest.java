package com.yu.brm.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.brm.domain.BrmDepartment;
import com.yu.brm.domain.BrmMajor;
import com.yu.brm.mapper.BrmDepartmentMapper;
import com.yu.brm.mapper.BrmMajorMapper;
import com.yu.common.core.domain.entity.SysDept;
import com.yu.common.exception.ServiceException;

/**
 * 院系服务测试（G5 覆盖率爬坡 · V6.24 · yu-brm）。
 *
 * <p>覆盖真实业务规则：院系名称唯一性校验（新增拒绝、更新排除自身）、新增/改父时的
 * ancestors 祖级链拼接与子院系级联替换、删除前的专业占用守卫，以及 sys_dept → brm_department
 * 的全量同步、单条 upsert（插入/更新两分支）。纯 Mockito，不启容器。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BrmDepartmentServiceImplTest
{
    @Mock
    private BrmDepartmentMapper brmDepartmentMapper;

    @Mock
    private BrmMajorMapper brmMajorMapper;

    @InjectMocks
    private BrmDepartmentServiceImpl departmentService;

    private BrmDepartment dept(Long id)
    {
        BrmDepartment d = new BrmDepartment();
        d.setDeptId(id);
        return d;
    }

    private SysDept sysDept(Long id)
    {
        SysDept s = new SysDept();
        s.setDeptId(id);
        return s;
    }

    @Test
    @DisplayName("只读方法：主键、列表与子院系查询原样透传")
    void readMethods_delegate()
    {
        BrmDepartment one = dept(1L);
        when(brmDepartmentMapper.selectBrmDepartmentByDeptId(1L)).thenReturn(one);
        when(brmDepartmentMapper.selectBrmDepartmentList(any()))
                .thenReturn(Collections.singletonList(one));
        when(brmDepartmentMapper.selectChildrenDeptById(1L))
                .thenReturn(Arrays.asList(dept(2L), dept(3L)));

        assertSame(one, departmentService.selectBrmDepartmentByDeptId(1L));
        assertEquals(1, departmentService.selectBrmDepartmentList(new BrmDepartment()).size());
        assertEquals(2, departmentService.selectChildrenDeptById(1L).size());
    }

    @Test
    @DisplayName("名称唯一：无同名返回唯一标识 1")
    void checkNameUnique_noDuplicate_returnsOne()
    {
        BrmDepartment d = dept(1L);
        d.setDeptName("计算机学院");
        d.setParentId(0L);
        when(brmDepartmentMapper.checkDeptNameUnique("计算机学院", 0L)).thenReturn(null);

        assertEquals("1", departmentService.checkDeptNameUnique(d));
    }

    @Test
    @DisplayName("名称唯一：存在他人同名返回 0")
    void checkNameUnique_otherDuplicate_returnsZero()
    {
        BrmDepartment d = dept(1L);
        d.setDeptName("计算机学院");
        d.setParentId(0L);
        when(brmDepartmentMapper.checkDeptNameUnique("计算机学院", 0L)).thenReturn(dept(2L));

        assertEquals("0", departmentService.checkDeptNameUnique(d));
    }

    @Test
    @DisplayName("名称唯一：命中自身（更新场景）视为唯一返回 1；deptId 为 null 按 -1 处理")
    void checkNameUnique_selfExcluded_returnsOne()
    {
        BrmDepartment d = dept(1L);
        d.setDeptName("计算机学院");
        d.setParentId(0L);
        when(brmDepartmentMapper.checkDeptNameUnique("计算机学院", 0L)).thenReturn(dept(1L));
        assertEquals("1", departmentService.checkDeptNameUnique(d));

        BrmDepartment fresh = new BrmDepartment();
        fresh.setDeptName("新学院");
        fresh.setParentId(0L);
        when(brmDepartmentMapper.checkDeptNameUnique("新学院", 0L)).thenReturn(null);
        assertEquals("1", departmentService.checkDeptNameUnique(fresh));
    }

    @Test
    @DisplayName("存在用户校验：mapper 计数 > 0 返回 true，否则 false")
    void checkDeptExistUser_reflectsCount()
    {
        when(brmDepartmentMapper.checkDeptExistUser(1L)).thenReturn(3);
        when(brmDepartmentMapper.checkDeptExistUser(2L)).thenReturn(0);

        assertTrue(departmentService.checkDeptExistUser(1L));
        assertFalse(departmentService.checkDeptExistUser(2L));
    }

    @Test
    @DisplayName("新增：名称重复直接抛异常，不查父院系也不插入")
    void insert_duplicateName_throws()
    {
        BrmDepartment d = dept(null);
        d.setDeptName("计算机学院");
        d.setParentId(0L);
        when(brmDepartmentMapper.checkDeptNameUnique("计算机学院", 0L)).thenReturn(dept(9L));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> departmentService.insertBrmDepartment(d));
        assertTrue(ex.getMessage().contains("已存在"));
        verify(brmDepartmentMapper, never()).insertBrmDepartment(any());
    }

    @Test
    @DisplayName("新增：有父院系时 ancestors 拼接父链+父ID，并补创建时间")
    void insert_withParent_buildsAncestors()
    {
        BrmDepartment d = dept(null);
        d.setDeptName("软件系");
        d.setParentId(1L);
        BrmDepartment parent = dept(1L);
        parent.setAncestors("0");
        when(brmDepartmentMapper.checkDeptNameUnique(eq("软件系"), eq(1L))).thenReturn(null);
        when(brmDepartmentMapper.selectBrmDepartmentByDeptId(1L)).thenReturn(parent);
        when(brmDepartmentMapper.insertBrmDepartment(d)).thenReturn(1);

        assertEquals(1, departmentService.insertBrmDepartment(d));
        assertEquals("0,1", d.getAncestors());
        assertTrue(d.getCreateTime() != null);
    }

    @Test
    @DisplayName("新增：无父院系时 ancestors 置为 0")
    void insert_withoutParent_setsRootAncestors()
    {
        BrmDepartment d = dept(null);
        d.setDeptName("根学院");
        d.setParentId(0L);
        when(brmDepartmentMapper.checkDeptNameUnique(eq("根学院"), eq(0L))).thenReturn(null);
        when(brmDepartmentMapper.selectBrmDepartmentByDeptId(0L)).thenReturn(null);
        when(brmDepartmentMapper.insertBrmDepartment(d)).thenReturn(1);

        assertEquals(1, departmentService.insertBrmDepartment(d));
        assertEquals("0", d.getAncestors());
    }

    @Test
    @DisplayName("修改：他人同名抛异常且不更新")
    void update_duplicateName_throws()
    {
        BrmDepartment d = dept(1L);
        d.setDeptName("计算机学院");
        d.setParentId(0L);
        when(brmDepartmentMapper.checkDeptNameUnique("计算机学院", 0L)).thenReturn(dept(9L));

        assertThrows(ServiceException.class, () -> departmentService.updateBrmDepartment(d));
        verify(brmDepartmentMapper, never()).updateBrmDepartment(any());
    }

    @Test
    @DisplayName("修改：更换父院系时重算自身 ancestors 并级联替换子院系祖级前缀")
    void update_changeParent_rebuildsAncestorChain()
    {
        BrmDepartment d = dept(3L);
        d.setDeptName("软件系");
        d.setParentId(2L);
        BrmDepartment newParent = dept(2L);
        newParent.setAncestors("0,1");
        BrmDepartment old = dept(3L);
        old.setAncestors("0,8");
        BrmDepartment child = dept(4L);
        child.setAncestors("0,8,3");
        when(brmDepartmentMapper.checkDeptNameUnique(eq("软件系"), eq(2L))).thenReturn(null);
        when(brmDepartmentMapper.selectBrmDepartmentByDeptId(2L)).thenReturn(newParent);
        // 第二次调用按主键查自身
        when(brmDepartmentMapper.selectBrmDepartmentByDeptId(3L)).thenReturn(old);
        when(brmDepartmentMapper.selectChildrenDeptById(3L))
                .thenReturn(Collections.singletonList(child));
        when(brmDepartmentMapper.updateBrmDepartment(d)).thenReturn(1);

        assertEquals(1, departmentService.updateBrmDepartment(d));
        assertEquals("0,1,2", d.getAncestors());
        assertTrue(d.getUpdateTime() != null);

        ArgumentCaptor<List<BrmDepartment>> captor = ArgumentCaptor.forClass(List.class);
        verify(brmDepartmentMapper).updateBrmDepartmentChildren(captor.capture());
        assertEquals("0,1,2,3", captor.getValue().get(0).getAncestors());
    }

    @Test
    @DisplayName("修改：新父或自身记录缺失时跳过祖级链维护，仅补更新时间并更新")
    void update_missingParent_skipsChain()
    {
        BrmDepartment d = dept(3L);
        d.setDeptName("软件系");
        d.setParentId(2L);
        when(brmDepartmentMapper.checkDeptNameUnique(eq("软件系"), eq(2L))).thenReturn(null);
        when(brmDepartmentMapper.selectBrmDepartmentByDeptId(any())).thenReturn(null);
        when(brmDepartmentMapper.updateBrmDepartment(d)).thenReturn(1);

        assertEquals(1, departmentService.updateBrmDepartment(d));
        verify(brmDepartmentMapper, never()).updateBrmDepartmentChildren(anyList());
    }

    @Test
    @DisplayName("删除单个：院系下无专业时放行删除")
    void deleteById_noMajor_succeeds()
    {
        when(brmMajorMapper.selectBrmMajorList(any())).thenReturn(Collections.emptyList());
        when(brmDepartmentMapper.deleteBrmDepartmentByDeptId(1L)).thenReturn(1);

        assertEquals(1, departmentService.deleteBrmDepartmentByDeptId(1L));
        verify(brmDepartmentMapper).deleteBrmDepartmentByDeptId(1L);
    }

    @Test
    @DisplayName("删除单个：院系下存在专业时抛异常且不删除")
    void deleteById_hasMajor_blocks()
    {
        when(brmMajorMapper.selectBrmMajorList(any()))
                .thenReturn(Collections.singletonList(new BrmMajor()));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> departmentService.deleteBrmDepartmentByDeptId(1L));
        assertTrue(ex.getMessage().contains("专业"));
        verify(brmDepartmentMapper, never()).deleteBrmDepartmentByDeptId(any());
    }

    @Test
    @DisplayName("批量删除：全部无专业时透传数组删除")
    void deleteByIds_allClean_succeeds()
    {
        when(brmMajorMapper.selectBrmMajorList(any())).thenReturn(Collections.emptyList());
        Long[] ids = { 1L, 2L };
        when(brmDepartmentMapper.deleteBrmDepartmentByDeptIds(ids)).thenReturn(2);

        assertEquals(2, departmentService.deleteBrmDepartmentByDeptIds(ids));
    }

    @Test
    @DisplayName("批量删除：某院系下有专业，前置循环中断且不执行批量删除")
    void deleteByIds_occupied_aborts()
    {
        when(brmMajorMapper.selectBrmMajorList(any())).thenAnswer(inv -> {
            BrmMajor q = inv.getArgument(0);
            return Long.valueOf(2L).equals(q.getDeptId())
                    ? Collections.singletonList(new BrmMajor())
                    : Collections.emptyList();
        });

        assertThrows(ServiceException.class,
                () -> departmentService.deleteBrmDepartmentByDeptIds(new Long[] { 1L, 2L }));
        verify(brmDepartmentMapper, never()).deleteBrmDepartmentByDeptIds(any());
    }

    @Test
    @DisplayName("全量同步：先清空再逐条灌入，deptCode 按 D+4 位生成，缺创建人补 admin，返回条数")
    void syncFromSysDept_rebuildsAll()
    {
        SysDept s1 = sysDept(5L);
        s1.setDeptName("计算机学院");
        SysDept s2 = sysDept(12L);
        s2.setDeptName("软件系");
        s2.setCreateBy("tester");
        when(brmDepartmentMapper.selectAllSysDept()).thenReturn(Arrays.asList(s1, s2));

        int count = departmentService.syncFromSysDept();

        assertEquals(2, count);
        verify(brmDepartmentMapper).deleteAllBrmDepartment();
        ArgumentCaptor<BrmDepartment> captor = ArgumentCaptor.forClass(BrmDepartment.class);
        verify(brmDepartmentMapper, org.mockito.Mockito.times(2)).insertBrmDepartment(captor.capture());
        List<BrmDepartment> inserted = captor.getAllValues();
        assertEquals("D0005", inserted.get(0).getDeptCode());
        assertEquals("admin", inserted.get(0).getCreateBy());
        assertEquals("0", inserted.get(0).getDelFlag());
        assertEquals("D0012", inserted.get(1).getDeptCode());
        assertEquals("tester", inserted.get(1).getCreateBy());
    }

    @Test
    @DisplayName("单条 upsert：目标不存在时插入，deptCode 生成、delFlag 置 0")
    void upsert_whenMissing_inserts()
    {
        SysDept s = sysDept(7L);
        s.setDeptName("新学院");
        when(brmDepartmentMapper.selectBrmDepartmentByDeptId(7L)).thenReturn(null);
        when(brmDepartmentMapper.insertBrmDepartment(any())).thenReturn(1);

        assertEquals(1, departmentService.upsertFromSysDept(s));

        ArgumentCaptor<BrmDepartment> captor = ArgumentCaptor.forClass(BrmDepartment.class);
        verify(brmDepartmentMapper).insertBrmDepartment(captor.capture());
        assertEquals("D0007", captor.getValue().getDeptCode());
        assertEquals("0", captor.getValue().getDelFlag());
        verify(brmDepartmentMapper, never()).updateBrmDepartment(any());
    }

    @Test
    @DisplayName("单条 upsert：目标已存在时复用记录并更新，不新增")
    void upsert_whenExisting_updates()
    {
        SysDept s = sysDept(7L);
        s.setDeptName("学院改名");
        BrmDepartment existing = dept(7L);
        when(brmDepartmentMapper.selectBrmDepartmentByDeptId(7L)).thenReturn(existing);
        when(brmDepartmentMapper.updateBrmDepartment(existing)).thenReturn(1);

        assertEquals(1, departmentService.upsertFromSysDept(s));

        assertEquals("学院改名", existing.getDeptName());
        verify(brmDepartmentMapper).updateBrmDepartment(existing);
        verify(brmDepartmentMapper, never()).insertBrmDepartment(any());
    }

    @Test
    @DisplayName("单条删除：透传逻辑删除语句")
    void deleteByDeptId_delegates()
    {
        when(brmDepartmentMapper.deleteBrmDepartmentByDeptId(1L)).thenReturn(1);
        assertEquals(1, departmentService.deleteByDeptId(1L));
    }
}
