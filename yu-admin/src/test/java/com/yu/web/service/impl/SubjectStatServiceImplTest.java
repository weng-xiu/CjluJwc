package com.yu.web.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.web.domain.SubjectReportVo;
import com.yu.web.mapper.SubjectStatMapper;

/**
 * 主题分析服务单元测试（G5 覆盖率爬坡 · V6.44 · yu-admin）。
 *
 * <p>三大主题（学生结构 / 成绩分析 / 师资分析）此前零覆盖。它们本身不含 SQL，
 * 价值在于「聚合口径不丢项、不串项」：每个主题必须把当前学期 + 各维度一起返回，
 * 少放一个键，前端看板就整块空白。另外钉住上报数据的类型转换——MySQL 的
 * {@code SUM()} 返回 BigDecimal、{@code COUNT()} 返回 Long/Integer，转换失败要落 0
 * 而不是把整份上报打成 500。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SubjectStatServiceImplTest
{
    @Mock
    private SubjectStatMapper subjectStatMapper;

    @InjectMocks
    private SubjectStatServiceImpl service;

    @Test
    @DisplayName("学生结构：当前学期与五个维度全部进结果")
    void studentStructure()
    {
        Map<String, Object> semester = map("semesterId", 7L, "semesterName", "2026-2027-1");
        when(subjectStatMapper.selectCurrentSemester()).thenReturn(semester);
        when(subjectStatMapper.selectStudentOverview()).thenReturn(map("total", 1000L));
        when(subjectStatMapper.selectStudentByDept()).thenReturn(rows());
        when(subjectStatMapper.selectStudentByEnrollmentYear()).thenReturn(rows());
        when(subjectStatMapper.selectStudentByGender()).thenReturn(rows());
        when(subjectStatMapper.selectStudentByEducationLevel()).thenReturn(rows());

        Map<String, Object> result = service.selectStudentStructure();

        assertSame(semester, result.get("semester"));
        assertEquals(6, result.size());
        assertEquals(1000L, ((Map<?, ?>) result.get("overview")).get("total"));
        assertTrue(result.containsKey("byDept"));
        assertTrue(result.containsKey("byEnrollmentYear"));
        assertTrue(result.containsKey("byGender"));
        assertTrue(result.containsKey("byEducationLevel"));
    }

    @Test
    @DisplayName("成绩分析：学期参数透传，五个维度全部进结果")
    void gradeAnalysis()
    {
        when(subjectStatMapper.selectGradeOverview(9L)).thenReturn(map("avgScore", 78.5d));
        when(subjectStatMapper.selectGradeScoreBand(9L)).thenReturn(rows());
        when(subjectStatMapper.selectGradeByDept(9L)).thenReturn(rows());
        when(subjectStatMapper.selectGradeTrend()).thenReturn(rows());

        Map<String, Object> result = service.selectGradeAnalysis(9L);

        assertEquals(5, result.size());
        assertTrue(result.containsKey("semester"));
        assertTrue(result.containsKey("overview"));
        assertTrue(result.containsKey("scoreBand"));
        assertTrue(result.containsKey("byDept"));
        assertTrue(result.containsKey("trend"));
        verify(subjectStatMapper).selectGradeOverview(9L);
    }

    @Test
    @DisplayName("师资分析：工作量 TOP 固定取前 10，六个维度全部进结果")
    void teacherStructure()
    {
        when(subjectStatMapper.selectTeacherWorkloadTop(9L, 10)).thenReturn(rows());

        Map<String, Object> result = service.selectTeacherStructure(9L);

        assertEquals(7, result.size());
        assertTrue(result.containsKey("byTitle"));
        assertTrue(result.containsKey("byEducation"));
        assertTrue(result.containsKey("byGender"));
        assertTrue(result.containsKey("workloadTop"));
        verify(subjectStatMapper).selectTeacherWorkloadTop(9L, 10);
    }

    @Test
    @DisplayName("上报明细：BigDecimal/Long/Integer/字符串数字统一转 Long，null 与脏数据落 0")
    void reportByDeptConvertsTypes()
    {
        Map<String, Object> bigDecimalRow = new LinkedHashMap<>();
        bigDecimalRow.put("deptName", "计算机学院");
        bigDecimalRow.put("totalStudent", new BigDecimal("128"));
        bigDecimalRow.put("enrolledStudent", 120L);
        bigDecimalRow.put("teacherCount", 30);
        bigDecimalRow.put("offeringCount", "45");
        bigDecimalRow.put("avgPassRate", new BigDecimal("0.91"));

        Map<String, Object> emptyRow = new HashMap<>();
        emptyRow.put("totalStudent", "不是数字");

        when(subjectStatMapper.selectReportByDept(9L))
                .thenReturn(new ArrayList<>(Arrays.asList(bigDecimalRow, emptyRow)));

        List<SubjectReportVo> list = service.selectReportByDept(9L);

        assertEquals(2, list.size());
        SubjectReportVo first = list.get(0);
        assertEquals("计算机学院", first.getDeptName());
        assertEquals(128L, first.getTotalStudent());
        assertEquals(120L, first.getEnrolledStudent());
        assertEquals(30L, first.getTeacherCount());
        assertEquals(45L, first.getOfferingCount());
        assertEquals("0.91", first.getAvgPassRate());

        SubjectReportVo second = list.get(1);
        assertEquals("", second.getDeptName(), "null 机构名回落空串，不渲染 null");
        assertEquals(0L, second.getTotalStudent(), "非法数字落 0，不打断整份上报");
        assertEquals(0L, second.getTeacherCount());
        assertEquals("", second.getAvgPassRate());
    }

    @Test
    @DisplayName("上报明细：Mapper 返回 null 时给空集合而不是 NPE")
    void reportByDeptNullRows()
    {
        when(subjectStatMapper.selectReportByDept(null)).thenReturn(null);

        assertEquals(0, service.selectReportByDept(null).size());
    }

    private static Map<String, Object> map(Object... kv)
    {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2)
        {
            m.put(String.valueOf(kv[i]), kv[i + 1]);
        }
        return m;
    }

    private static List<Map<String, Object>> rows()
    {
        return new ArrayList<>(List.of(map("name", "x", "total", 1L)));
    }
}
