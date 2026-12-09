package com.yu.aem.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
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

import com.yu.aem.mapper.AemEvaluationStatMapper;

/**
 * 评教统计服务测试（G5 覆盖率爬坡 · V6.35 · yu-aem）。
 *
 * <p>评教统计直接供教师反馈报告与督导使用，锁定：① 概览/分布/课程/班级/趋势为空时返回空容器而非 null；
 * ② 教师维度按 SQL 已排序结果补 1 起始排名；③ 教师报告三段聚合（概要/课程明细/分布）各自兜底；
 * ④ 评语词频只按预置正向/待改进词表计数（不引外部词典），同一评语多次命中累加、null 评语跳过、结果按次数降序。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AemEvaluationStatServiceImplTest
{
    private static final Long TEACHER_ID = 8L;

    @Mock
    private AemEvaluationStatMapper aemEvaluationStatMapper;

    @InjectMocks
    private AemEvaluationStatServiceImpl service;

    @Test
    @DisplayName("概览与分布为空时返回空 Map")
    void overviewFallsBackToEmptyMaps()
    {
        when(aemEvaluationStatMapper.statOverview(any(), any())).thenReturn(null);
        when(aemEvaluationStatMapper.statDistribution(any(), any())).thenReturn(null);

        Map<String, Object> result = service.overview(1L, 2L);

        assertTrue(((Map<?, ?>) result.get("overview")).isEmpty());
        assertTrue(((Map<?, ?>) result.get("distribution")).isEmpty());
    }

    @Test
    @DisplayName("概览与分布非空时原样返回")
    void overviewPassesThrough()
    {
        Map<String, Object> overview = new LinkedHashMap<>();
        overview.put("avgScore", 4.6);
        Map<String, Object> dist = new LinkedHashMap<>();
        dist.put("excellent", 12);
        when(aemEvaluationStatMapper.statOverview(1L, 2L)).thenReturn(overview);
        when(aemEvaluationStatMapper.statDistribution(1L, 2L)).thenReturn(dist);

        Map<String, Object> result = service.overview(1L, 2L);

        assertSame(overview, result.get("overview"));
        assertSame(dist, result.get("distribution"));
    }

    @Test
    @DisplayName("课程/班级/趋势为空时返回空列表")
    void listQueriesFallBackToEmpty()
    {
        when(aemEvaluationStatMapper.statByCourse(any(), any())).thenReturn(null);
        when(aemEvaluationStatMapper.statByClass(any(), any(), any())).thenReturn(null);
        when(aemEvaluationStatMapper.statTrend(any())).thenReturn(null);
        when(aemEvaluationStatMapper.teacherCourseBreakdown(any())).thenReturn(null);

        assertTrue(service.byCourse(1L, 2L).isEmpty());
        assertTrue(service.byClass(1L, 2L, 3L).isEmpty());
        assertTrue(service.trend(1L).isEmpty());
        assertTrue(service.teacherCourseBreakdown(TEACHER_ID).isEmpty());
    }

    @Test
    @DisplayName("教师维度按已排序结果补 1 起始排名")
    void assignsTeacherRank()
    {
        List<Map<String, Object>> rows = new ArrayList<>(Arrays.asList(row("teacherA", 4.8), row("teacherB", 4.2)));
        when(aemEvaluationStatMapper.statByTeacher(1L, 2L)).thenReturn(rows);
        when(aemEvaluationStatMapper.statByTeacher(null, null)).thenReturn(null);

        List<Map<String, Object>> ranked = service.byTeacher(1L, 2L);

        assertEquals(1, ranked.get(0).get("rank"));
        assertEquals(2, ranked.get(1).get("rank"));
        assertTrue(service.byTeacher(null, null).isEmpty());
    }

    @Test
    @DisplayName("教师报告三段聚合为空时各自兜底")
    void teacherReportFallsBack()
    {
        when(aemEvaluationStatMapper.teacherSummary(TEACHER_ID)).thenReturn(null);
        when(aemEvaluationStatMapper.teacherCourseBreakdown(TEACHER_ID)).thenReturn(null);
        when(aemEvaluationStatMapper.teacherDistribution(TEACHER_ID)).thenReturn(null);
        when(aemEvaluationStatMapper.selectComments(TEACHER_ID, null, null)).thenReturn(null);

        Map<String, Object> report = service.teacherReport(TEACHER_ID);

        assertTrue(((Map<?, ?>) report.get("summary")).isEmpty());
        assertTrue(((List<?>) report.get("courses")).isEmpty());
        assertTrue(((Map<?, ?>) report.get("distribution")).isEmpty());
        assertEquals(0, ((Map<?, ?>) report.get("commentAnalysis")).get("commentCount"));
    }

    @Test
    @DisplayName("评语词频：多次命中累加、null 跳过、按次数降序")
    void analysesCommentWords()
    {
        List<String> comments = Arrays.asList(
                "老师很认真，讲解清晰，认真负责",
                "有点枯燥，作业多",
                null,
                "认真，认真，认真");
        when(aemEvaluationStatMapper.selectComments(TEACHER_ID, 3L, 5L)).thenReturn(comments);

        Map<String, Object> analysis = service.commentAnalysis(TEACHER_ID, 3L, 5L);

        assertEquals(4, analysis.get("commentCount"));
        List<?> positive = (List<?>) analysis.get("positive");
        List<?> improve = (List<?>) analysis.get("improve");
        // 认真 5 次（1+0+0+3+...）、清晰 1 次 → 首位是认真且次数最多
        Map<?, ?> first = (Map<?, ?>) positive.get(0);
        assertEquals("认真", first.get("word"));
        assertEquals(5, first.get("count"));
        for (int i = 1; i < positive.size(); i++)
        {
            assertTrue((Integer) ((Map<?, ?>) positive.get(i)).get("count")
                    <= (Integer) ((Map<?, ?>) positive.get(i - 1)).get("count"));
        }
        assertEquals("枯燥", ((Map<?, ?>) improve.get(0)).get("word"));
        assertEquals(1, ((Map<?, ?>) improve.get(0)).get("count"));
    }

    @Test
    @DisplayName("空评语返回零计数与空词表")
    void analysesEmptyComments()
    {
        when(aemEvaluationStatMapper.selectComments(TEACHER_ID, null, null)).thenReturn(Collections.emptyList());

        Map<String, Object> analysis = service.commentAnalysis(TEACHER_ID, null, null);

        assertEquals(0, analysis.get("commentCount"));
        assertTrue(((List<?>) analysis.get("positive")).isEmpty());
        assertTrue(((List<?>) analysis.get("improve")).isEmpty());
    }

    private Map<String, Object> row(String teacherName, double avgScore)
    {
        Map<String, Object> row = new HashMap<>();
        row.put("teacherName", teacherName);
        row.put("avgScore", avgScore);
        return row;
    }
}
