package com.yu.brm.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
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

import com.yu.brm.domain.BrmTeacher;
import com.yu.brm.domain.BrmTeacherPosition;
import com.yu.brm.domain.BrmTeacherQualification;
import com.yu.brm.mapper.BrmDepartmentMapper;
import com.yu.brm.mapper.BrmTeacherMapper;
import com.yu.common.exception.ServiceException;

/**
 * 教师服务测试（G5 覆盖率爬坡 · V6.24 · yu-brm）。
 *
 * <p>覆盖三类真实业务规则：写操作的任职/资格子表级联维护（先删后插、teacherId 回填）、
 * 按 userId 删除时「查无教师直接返回 0 不级联」的空值守卫，以及 P7 批量导入的逐行校验
 * （工号/姓名/院系必填、院系存在性、工号唯一、updateSupport 开关、部分失败不回滚）。
 * 纯 Mockito，不启容器。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BrmTeacherServiceImplTest
{
    @Mock
    private BrmTeacherMapper brmTeacherMapper;

    @Mock
    private BrmDepartmentMapper brmDepartmentMapper;

    @InjectMocks
    private BrmTeacherServiceImpl teacherService;

    private BrmTeacher teacher(Long id)
    {
        BrmTeacher t = new BrmTeacher();
        t.setTeacherId(id);
        return t;
    }

    private BrmTeacherPosition position()
    {
        return new BrmTeacherPosition();
    }

    private BrmTeacherQualification qualification()
    {
        return new BrmTeacherQualification();
    }

    @Test
    @DisplayName("只读方法：主键、userId 与列表查询原样透传")
    void readMethods_delegate()
    {
        BrmTeacher one = teacher(1L);
        when(brmTeacherMapper.selectBrmTeacherByTeacherId(1L)).thenReturn(one);
        when(brmTeacherMapper.selectBrmTeacherByUserId(9L)).thenReturn(one);
        when(brmTeacherMapper.selectBrmTeacherList(any())).thenReturn(Collections.singletonList(one));

        assertSame(one, teacherService.selectBrmTeacherByTeacherId(1L));
        assertSame(one, teacherService.selectBrmTeacherByUserId(9L));
        assertEquals(1, teacherService.selectBrmTeacherList(new BrmTeacher()).size());
    }

    @Test
    @DisplayName("A-2 门面：无数据权限的教师列表查询原样透传")
    void selectBrmTeacherListWithoutScope_delegates()
    {
        BrmTeacher one = teacher(1L);
        when(brmTeacherMapper.selectBrmTeacherList(any())).thenReturn(Collections.singletonList(one));

        assertEquals(1, teacherService.selectBrmTeacherListWithoutScope(new BrmTeacher()).size());
    }

    @Test
    @DisplayName("新增：补创建时间，并级联批量插入任职与资格子表（teacherId 回填）")
    void insert_cascadesPositionAndQualification()
    {
        BrmTeacher t = teacher(7L);
        t.setPositionList(new ArrayList<>(Arrays.asList(position(), position())));
        t.setQualificationList(new ArrayList<>(Collections.singletonList(qualification())));
        when(brmTeacherMapper.insertBrmTeacher(t)).thenReturn(1);

        assertEquals(1, teacherService.insertBrmTeacher(t));
        assertTrue(t.getCreateTime() != null);

        ArgumentCaptor<List<BrmTeacherPosition>> posCaptor = ArgumentCaptor.forClass(List.class);
        verify(brmTeacherMapper).batchBrmTeacherPosition(posCaptor.capture());
        assertEquals(2, posCaptor.getValue().size());
        assertEquals(7L, posCaptor.getValue().get(0).getTeacherId());

        ArgumentCaptor<List<BrmTeacherQualification>> qualCaptor = ArgumentCaptor.forClass(List.class);
        verify(brmTeacherMapper).batchBrmTeacherQualification(qualCaptor.capture());
        assertEquals(1, qualCaptor.getValue().size());
        assertEquals(7L, qualCaptor.getValue().get(0).getTeacherId());
    }

    @Test
    @DisplayName("新增：子表列表为 null 时不触发批量插入")
    void insert_nullChildListsSkipsBatch()
    {
        BrmTeacher t = teacher(7L);
        when(brmTeacherMapper.insertBrmTeacher(t)).thenReturn(1);

        teacherService.insertBrmTeacher(t);

        verify(brmTeacherMapper, never()).batchBrmTeacherPosition(anyList());
        verify(brmTeacherMapper, never()).batchBrmTeacherQualification(anyList());
    }

    @Test
    @DisplayName("新增：空子表列表不触发批量插入")
    void insert_emptyChildListsSkipsBatch()
    {
        BrmTeacher t = teacher(7L);
        t.setPositionList(Collections.emptyList());
        t.setQualificationList(Collections.emptyList());
        when(brmTeacherMapper.insertBrmTeacher(t)).thenReturn(1);

        teacherService.insertBrmTeacher(t);

        verify(brmTeacherMapper, never()).batchBrmTeacherPosition(anyList());
        verify(brmTeacherMapper, never()).batchBrmTeacherQualification(anyList());
    }

    @Test
    @DisplayName("修改：先清空旧任职/资格再重建，补更新时间并透传更新")
    void update_deletesChildrenThenRebuilds()
    {
        BrmTeacher t = teacher(7L);
        t.setPositionList(new ArrayList<>(Collections.singletonList(position())));
        t.setQualificationList(new ArrayList<>(Collections.singletonList(qualification())));
        when(brmTeacherMapper.updateBrmTeacher(t)).thenReturn(1);

        assertEquals(1, teacherService.updateBrmTeacher(t));
        assertTrue(t.getUpdateTime() != null);

        verify(brmTeacherMapper).deleteBrmTeacherPositionByTeacherId(7L);
        verify(brmTeacherMapper).deleteBrmTeacherQualificationByTeacherId(7L);
        verify(brmTeacherMapper).batchBrmTeacherPosition(anyList());
        verify(brmTeacherMapper).batchBrmTeacherQualification(anyList());
        verify(brmTeacherMapper).updateBrmTeacher(t);
    }

    @Test
    @DisplayName("按 userId 修改：补更新时间并透传专用更新语句")
    void updateByUserId_setsTimestampAndDelegates()
    {
        BrmTeacher t = teacher(3L);
        when(brmTeacherMapper.updateBrmTeacherByUserId(t)).thenReturn(1);

        assertEquals(1, teacherService.updateBrmTeacherByUserId(t));
        assertTrue(t.getUpdateTime() != null);
        verify(brmTeacherMapper).updateBrmTeacherByUserId(t);
    }

    @Test
    @DisplayName("按主键删除：先清任职/资格子表再删主表")
    void deleteByTeacherId_cascades()
    {
        when(brmTeacherMapper.deleteBrmTeacherByTeacherId(7L)).thenReturn(1);

        assertEquals(1, teacherService.deleteBrmTeacherByTeacherId(7L));

        verify(brmTeacherMapper).deleteBrmTeacherPositionByTeacherId(7L);
        verify(brmTeacherMapper).deleteBrmTeacherQualificationByTeacherId(7L);
        verify(brmTeacherMapper).deleteBrmTeacherByTeacherId(7L);
    }

    @Test
    @DisplayName("批量删除：先批量清子表再批量删主表，数组原样透传")
    void deleteByTeacherIds_cascadesBatch()
    {
        Long[] ids = { 1L, 2L };
        when(brmTeacherMapper.deleteBrmTeacherByTeacherIds(ids)).thenReturn(2);

        assertEquals(2, teacherService.deleteBrmTeacherByTeacherIds(ids));

        verify(brmTeacherMapper).deleteBrmTeacherPositionByTeacherIds(ids);
        verify(brmTeacherMapper).deleteBrmTeacherQualificationByTeacherIds(ids);
        verify(brmTeacherMapper).deleteBrmTeacherByTeacherIds(ids);
    }

    @Test
    @DisplayName("按 userId 删除：存在教师时级联清理并删除")
    void deleteByUserId_whenFound_cascades()
    {
        BrmTeacher t = teacher(7L);
        when(brmTeacherMapper.selectBrmTeacherByUserId(9L)).thenReturn(t);
        when(brmTeacherMapper.deleteBrmTeacherByUserId(9L)).thenReturn(1);

        assertEquals(1, teacherService.deleteBrmTeacherByUserId(9L));

        verify(brmTeacherMapper).deleteBrmTeacherPositionByTeacherId(7L);
        verify(brmTeacherMapper).deleteBrmTeacherQualificationByTeacherId(7L);
        verify(brmTeacherMapper).deleteBrmTeacherByUserId(9L);
    }

    @Test
    @DisplayName("按 userId 删除：查无教师时直接返回 0，不做任何级联删除")
    void deleteByUserId_whenMissing_returnsZeroWithoutCascade()
    {
        when(brmTeacherMapper.selectBrmTeacherByUserId(9L)).thenReturn(null);

        assertEquals(0, teacherService.deleteBrmTeacherByUserId(9L));

        verify(brmTeacherMapper, never()).deleteBrmTeacherPositionByTeacherId(anyLong());
        verify(brmTeacherMapper, never()).deleteBrmTeacherQualificationByTeacherId(anyLong());
        verify(brmTeacherMapper, never()).deleteBrmTeacherByUserId(anyLong());
    }

    // ---------- P7 批量导入 importTeacher ----------

    private BrmTeacher importRow(String code, String name, Long deptId)
    {
        BrmTeacher t = new BrmTeacher();
        t.setTeacherCode(code);
        t.setTeacherName(name);
        t.setDeptId(deptId);
        return t;
    }

    @Test
    @DisplayName("导入：入参为 null 或空列表直接抛业务异常")
    void import_emptyInput_throws()
    {
        assertThrows(ServiceException.class,
                () -> teacherService.importTeacher(null, "admin", false));
        assertThrows(ServiceException.class,
                () -> teacherService.importTeacher(Collections.emptyList(), "admin", false));
        verify(brmTeacherMapper, never()).insertBrmTeacher(any());
    }

    @Test
    @DisplayName("导入：工号为空记为失败，且不查院系/不写库")
    void import_blankCode_fails()
    {
        BrmTeacher row = importRow("  ", "张老师", 10L);

        ServiceException ex = assertThrows(ServiceException.class,
                () -> teacherService.importTeacher(Collections.singletonList(row), "admin", false));
        assertTrue(ex.getMessage().contains("教师工号不能为空"));
        verify(brmDepartmentMapper, never()).selectBrmDepartmentByDeptId(anyLong());
        verify(brmTeacherMapper, never()).insertBrmTeacher(any());
    }

    @Test
    @DisplayName("导入：姓名为空记为失败")
    void import_blankName_fails()
    {
        BrmTeacher row = importRow("T001", "", 10L);

        ServiceException ex = assertThrows(ServiceException.class,
                () -> teacherService.importTeacher(Collections.singletonList(row), "admin", false));
        assertTrue(ex.getMessage().contains("教师姓名不能为空"));
        verify(brmTeacherMapper, never()).insertBrmTeacher(any());
    }

    @Test
    @DisplayName("导入：院系 ID 为空记为失败")
    void import_nullDeptId_fails()
    {
        BrmTeacher row = importRow("T001", "张老师", null);

        ServiceException ex = assertThrows(ServiceException.class,
                () -> teacherService.importTeacher(Collections.singletonList(row), "admin", false));
        assertTrue(ex.getMessage().contains("所属院系ID不能为空"));
        verify(brmTeacherMapper, never()).insertBrmTeacher(any());
    }

    @Test
    @DisplayName("导入：院系不存在记为失败，不做工号唯一查询")
    void import_deptNotExist_fails()
    {
        BrmTeacher row = importRow("T001", "张老师", 99L);
        when(brmDepartmentMapper.selectBrmDepartmentByDeptId(99L)).thenReturn(null);

        ServiceException ex = assertThrows(ServiceException.class,
                () -> teacherService.importTeacher(Collections.singletonList(row), "admin", false));
        assertTrue(ex.getMessage().contains("不存在"));
        verify(brmTeacherMapper, never()).selectBrmTeacherByTeacherCode(any());
        verify(brmTeacherMapper, never()).insertBrmTeacher(any());
    }

    @Test
    @DisplayName("导入：工号不存在则新增，缺省状态补 0、补创建人/时间，返回成功文案")
    void import_newTeacher_insertsWithDefaults()
    {
        BrmTeacher row = importRow("T001", "张老师", 10L);
        when(brmDepartmentMapper.selectBrmDepartmentByDeptId(10L))
                .thenReturn(new com.yu.brm.domain.BrmDepartment());
        when(brmTeacherMapper.selectBrmTeacherByTeacherCode("T001")).thenReturn(null);

        String result = teacherService.importTeacher(Collections.singletonList(row), "admin", false);

        assertEquals("0", row.getStatus());
        assertEquals("admin", row.getCreateBy());
        assertTrue(row.getCreateTime() != null);
        assertTrue(result.contains("全部导入成功"));
        verify(brmTeacherMapper).insertBrmTeacher(row);
        verify(brmTeacherMapper, never()).updateBrmTeacher(any());
    }

    @Test
    @DisplayName("导入：工号已存在且开启更新支持，回填主键并走更新")
    void import_duplicateWithUpdateSupport_updates()
    {
        BrmTeacher row = importRow("T001", "张老师", 10L);
        BrmTeacher existing = teacher(88L);
        when(brmDepartmentMapper.selectBrmDepartmentByDeptId(10L))
                .thenReturn(new com.yu.brm.domain.BrmDepartment());
        when(brmTeacherMapper.selectBrmTeacherByTeacherCode("T001")).thenReturn(existing);

        String result = teacherService.importTeacher(Collections.singletonList(row), "admin", true);

        assertEquals(88L, row.getTeacherId());
        assertEquals("admin", row.getUpdateBy());
        assertTrue(row.getUpdateTime() != null);
        assertTrue(result.contains("更新成功"));
        verify(brmTeacherMapper).updateBrmTeacher(row);
        verify(brmTeacherMapper, never()).insertBrmTeacher(any());
    }

    @Test
    @DisplayName("导入：工号已存在且未开启更新支持，记为失败并抛异常，不写库")
    void import_duplicateWithoutUpdateSupport_fails()
    {
        BrmTeacher row = importRow("T001", "张老师", 10L);
        when(brmDepartmentMapper.selectBrmDepartmentByDeptId(10L))
                .thenReturn(new com.yu.brm.domain.BrmDepartment());
        when(brmTeacherMapper.selectBrmTeacherByTeacherCode("T001")).thenReturn(teacher(88L));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> teacherService.importTeacher(Collections.singletonList(row), "admin", false));
        assertTrue(ex.getMessage().contains("已存在"));
        verify(brmTeacherMapper, never()).insertBrmTeacher(any());
        verify(brmTeacherMapper, never()).updateBrmTeacher(any());
    }

    @Test
    @DisplayName("导入：既有成功行又有失败行时不回滚，返回部分完成汇总而非抛异常")
    void import_partialFailure_returnsSummary()
    {
        BrmTeacher ok = importRow("T001", "张老师", 10L);
        BrmTeacher bad = importRow("", "李老师", 10L);
        when(brmDepartmentMapper.selectBrmDepartmentByDeptId(10L))
                .thenReturn(new com.yu.brm.domain.BrmDepartment());
        when(brmTeacherMapper.selectBrmTeacherByTeacherCode("T001")).thenReturn(null);

        String result = teacherService.importTeacher(Arrays.asList(ok, bad), "admin", false);

        assertTrue(result.startsWith("导入完成"));
        assertTrue(result.contains("成功 1 条"));
        assertTrue(result.contains("失败 1 条"));
        verify(brmTeacherMapper, times(1)).insertBrmTeacher(any());
    }

    @Test
    @DisplayName("导入：写库抛异常被逐行捕获并计入失败，不中断后续行")
    void import_mapperThrows_collectedAsFailure()
    {
        BrmTeacher row = importRow("T001", "张老师", 10L);
        when(brmDepartmentMapper.selectBrmDepartmentByDeptId(10L))
                .thenReturn(new com.yu.brm.domain.BrmDepartment());
        when(brmTeacherMapper.selectBrmTeacherByTeacherCode("T001")).thenReturn(null);
        when(brmTeacherMapper.insertBrmTeacher(any()))
                .thenThrow(new RuntimeException("约束冲突"));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> teacherService.importTeacher(Collections.singletonList(row), "admin", false));
        assertTrue(ex.getMessage().contains("约束冲突"));
    }
}
