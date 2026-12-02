package com.yu.brm.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.brm.domain.BrmSemester;
import com.yu.brm.mapper.BrmSemesterMapper;
import com.yu.common.exception.ServiceException;

/**
 * 学期服务业务规则测试（G5 覆盖率爬坡 · V6.23 · yu-brm）。
 *
 * <p>本服务的核心价值不在 CRUD 委托本身，而在两条会静默破坏数据一致性的规则：
 * 同学年下学期名称唯一（更新时排除自身）、删除前的考试/开课计划占用守卫。
 * 全部用例纯 Mockito，不启 Spring 容器，{@code @CacheEvict} 是 AOP 行为、单测不验证。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BrmSemesterServiceImplTest
{
    @Mock
    private BrmSemesterMapper brmSemesterMapper;

    @InjectMocks
    private BrmSemesterServiceImpl semesterService;

    private BrmSemester semester(Long id, String name, Long yearId)
    {
        BrmSemester s = new BrmSemester();
        s.setSemesterId(id);
        s.setSemesterName(name);
        s.setAcademicYearId(yearId);
        return s;
    }

    @Test
    @DisplayName("只读方法：主键查询与列表查询原样透传 Mapper")
    void readMethods_delegate()
    {
        BrmSemester one = semester(1L, "第一学期", 2026L);
        when(brmSemesterMapper.selectBrmSemesterBySemesterId(1L)).thenReturn(one);
        when(brmSemesterMapper.selectBrmSemesterList(any())).thenReturn(Collections.singletonList(one));

        assertSame(one, semesterService.selectBrmSemesterBySemesterId(1L));
        assertEquals(1, semesterService.selectBrmSemesterList(new BrmSemester()).size());
    }

    @Test
    @DisplayName("新增：同学年下无同名学期时放行，并补齐创建时间")
    void insert_noConflictSucceeds()
    {
        BrmSemester s = semester(null, "第二学期", 2026L);
        when(brmSemesterMapper.selectBrmSemesterList(any())).thenReturn(Collections.emptyList());
        when(brmSemesterMapper.insertBrmSemester(s)).thenReturn(1);

        assertEquals(1, semesterService.insertBrmSemester(s));
        assertTrue(s.getCreateTime() != null, "创建时间应由服务层补齐");
        verify(brmSemesterMapper).insertBrmSemester(s);
    }

    @Test
    @DisplayName("新增：同学年下已存在同名学期，抛业务异常且不触库插入")
    void insert_duplicateNameRejected()
    {
        BrmSemester s = semester(null, "第一学期", 2026L);
        when(brmSemesterMapper.selectBrmSemesterList(any()))
                .thenReturn(Collections.singletonList(semester(9L, "第一学期", 2026L)));

        ServiceException ex = assertThrows(ServiceException.class, () -> semesterService.insertBrmSemester(s));
        assertTrue(ex.getMessage().contains("已存在"));
        verify(brmSemesterMapper, never()).insertBrmSemester(any());
    }

    @Test
    @DisplayName("修改：命中的同名记录就是自身（排除自身），放行并补齐更新时间")
    void update_selfMatchPasses()
    {
        BrmSemester s = semester(5L, "第一学期", 2026L);
        when(brmSemesterMapper.selectBrmSemesterList(any()))
                .thenReturn(Collections.singletonList(semester(5L, "第一学期", 2026L)));
        when(brmSemesterMapper.updateBrmSemester(s)).thenReturn(1);

        assertEquals(1, semesterService.updateBrmSemester(s));
        assertTrue(s.getUpdateTime() != null);
    }

    @Test
    @DisplayName("修改：同名记录属于别的学期，判重抛异常且不更新")
    void update_otherRecordConflictRejected()
    {
        BrmSemester s = semester(5L, "第一学期", 2026L);
        when(brmSemesterMapper.selectBrmSemesterList(any()))
                .thenReturn(Collections.singletonList(semester(8L, "第一学期", 2026L)));

        assertThrows(ServiceException.class, () -> semesterService.updateBrmSemester(s));
        verify(brmSemesterMapper, never()).updateBrmSemester(any());
    }

    @Test
    @DisplayName("删除单个：无考试/开课占用时放行删除")
    void deleteById_noOccupationSucceeds()
    {
        when(brmSemesterMapper.checkSemesterHasExamPlan(1L)).thenReturn(0);
        when(brmSemesterMapper.checkSemesterHasCourseOffering(1L)).thenReturn(0);
        when(brmSemesterMapper.deleteBrmSemesterBySemesterId(1L)).thenReturn(1);

        assertEquals(1, semesterService.deleteBrmSemesterBySemesterId(1L));
    }

    @Test
    @DisplayName("删除单个：存在考试计划时拒绝，且不再检查开课、不删除")
    void deleteById_examPlanBlocks()
    {
        when(brmSemesterMapper.checkSemesterHasExamPlan(1L)).thenReturn(2);

        ServiceException ex = assertThrows(ServiceException.class,
                () -> semesterService.deleteBrmSemesterBySemesterId(1L));
        assertTrue(ex.getMessage().contains("考试计划"));
        verify(brmSemesterMapper, never()).checkSemesterHasCourseOffering(any());
        verify(brmSemesterMapper, never()).deleteBrmSemesterBySemesterId(any());
    }

    @Test
    @DisplayName("删除单个：无考试但有开课计划时拒绝删除")
    void deleteById_courseOfferingBlocks()
    {
        when(brmSemesterMapper.checkSemesterHasExamPlan(1L)).thenReturn(0);
        when(brmSemesterMapper.checkSemesterHasCourseOffering(1L)).thenReturn(1);

        ServiceException ex = assertThrows(ServiceException.class,
                () -> semesterService.deleteBrmSemesterBySemesterId(1L));
        assertTrue(ex.getMessage().contains("开课计划"));
        verify(brmSemesterMapper, never()).deleteBrmSemesterBySemesterId(any());
    }

    @Test
    @DisplayName("批量删除：全部无占用时透传删除数组")
    void deleteByIds_allCleanSucceeds()
    {
        when(brmSemesterMapper.checkSemesterHasExamPlan(any())).thenReturn(0);
        when(brmSemesterMapper.checkSemesterHasCourseOffering(any())).thenReturn(0);
        when(brmSemesterMapper.deleteBrmSemesterBySemesterIds(any())).thenReturn(2);

        Long[] ids = { 1L, 2L };
        assertEquals(2, semesterService.deleteBrmSemesterBySemesterIds(ids));
    }

    @Test
    @DisplayName("批量删除：第二个学期有考试占用，前置循环即抛异常，不执行批量删除")
    void deleteByIds_secondOccupiedAborts()
    {
        when(brmSemesterMapper.checkSemesterHasExamPlan(1L)).thenReturn(0);
        when(brmSemesterMapper.checkSemesterHasCourseOffering(1L)).thenReturn(0);
        when(brmSemesterMapper.checkSemesterHasExamPlan(2L)).thenReturn(1);

        List<Long> idList = Arrays.asList(1L, 2L);
        assertThrows(ServiceException.class,
                () -> semesterService.deleteBrmSemesterBySemesterIds(idList.toArray(new Long[0])));
        verify(brmSemesterMapper, never()).deleteBrmSemesterBySemesterIds(any());
    }
}
