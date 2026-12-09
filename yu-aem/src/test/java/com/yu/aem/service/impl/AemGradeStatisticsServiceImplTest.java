package com.yu.aem.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.aem.domain.AemGradeStatistics;
import com.yu.aem.mapper.AemGradeStatisticsMapper;

/**
 * 成绩统计服务测试（G5 覆盖率爬坡 · V6.35 · yu-aem）。
 *
 * <p>统计快照是成绩报表与专业质量档案的数据源，锁定：① 聚合口径全部取自 Mapper 的 SQL 结果并写入 12 个统计字段；
 * ② 无成绩记录（聚合为空或人数为 0）返回 null 且不落库；③ 已有快照走更新、否则新增，并统一置状态 0 与统计时间；
 * ④ 学期批量聚合跳过无课程ID的脏行、统一批次号并逐门更新；⑤ 分布/概览为空时返回空 Map 由前端兜底。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AemGradeStatisticsServiceImplTest
{
    private static final Long COURSE_ID = 100L;

    private static final Long SEMESTER_ID = 2L;

    @Mock
    private AemGradeStatisticsMapper aemGradeStatisticsMapper;

    @InjectMocks
    private AemGradeStatisticsServiceImpl service;

    @BeforeEach
    void setUp()
    {
        when(aemGradeStatisticsMapper.insertAemGradeStatistics(any())).thenReturn(1);
        when(aemGradeStatisticsMapper.updateAemGradeStatistics(any())).thenReturn(1);
    }

    @Test
    @DisplayName("基础 CRUD 委托 Mapper，新增写入创建时间")
    void delegatesCrud()
    {
        AemGradeStatistics stat = new AemGradeStatistics();
        when(aemGradeStatisticsMapper.selectAemGradeStatisticsByStatId(1L)).thenReturn(stat);
        when(aemGradeStatisticsMapper.selectAemGradeStatisticsList(any())).thenReturn(Collections.singletonList(stat));
        when(aemGradeStatisticsMapper.deleteAemGradeStatisticsByStatId(1L)).thenReturn(1);
        when(aemGradeStatisticsMapper.deleteAemGradeStatisticsByStatIds(any())).thenReturn(2);

        assertSame(stat, service.selectAemGradeStatisticsByStatId(1L));
        assertEquals(1, service.selectAemGradeStatisticsList(new AemGradeStatistics()).size());
        assertEquals(1, service.insertAemGradeStatistics(stat));
        assertEquals(1, service.deleteAemGradeStatisticsByStatId(1L));
        assertEquals(2, service.deleteAemGradeStatisticsByStatIds(new Long[] { 1L, 2L }));
        assertNotNull(stat.getCreateTime());
    }

    @Test
    @DisplayName("无成绩记录时不落统计快照")
    void skipsAggregateWithoutRecords()
    {
        when(aemGradeStatisticsMapper.aggregateGradeByCourse(COURSE_ID, SEMESTER_ID)).thenReturn(null);
        assertNull(service.aggregateByCourse(COURSE_ID, SEMESTER_ID));

        Map<String, Object> empty = new HashMap<>();
        empty.put("totalStudents", 0);
        when(aemGradeStatisticsMapper.aggregateGradeByCourse(COURSE_ID, SEMESTER_ID)).thenReturn(empty);
        assertNull(service.aggregateByCourse(COURSE_ID, SEMESTER_ID));

        verify(aemGradeStatisticsMapper, never()).insertAemGradeStatistics(any());
        verify(aemGradeStatisticsMapper, never()).updateAemGradeStatistics(any());
    }

    @Test
    @DisplayName("首次聚合新增快照并映射全部统计字段")
    void insertsSnapshotOnFirstAggregate()
    {
        when(aemGradeStatisticsMapper.aggregateGradeByCourse(COURSE_ID, SEMESTER_ID)).thenReturn(agg());
        when(aemGradeStatisticsMapper.selectByCourseAndSemester(COURSE_ID, SEMESTER_ID)).thenReturn(null);

        AemGradeStatistics stat = service.aggregateByCourse(COURSE_ID, SEMESTER_ID);

        ArgumentCaptor<AemGradeStatistics> captor = ArgumentCaptor.forClass(AemGradeStatistics.class);
        verify(aemGradeStatisticsMapper).insertAemGradeStatistics(captor.capture());
        AemGradeStatistics saved = captor.getValue();
        assertEquals(COURSE_ID, saved.getCourseId());
        assertEquals(SEMESTER_ID, saved.getSemesterId());
        assertEquals(100, saved.getTotalStudents());
        assertEquals(95.0, saved.getMaxScore());
        assertEquals(40.0, saved.getMinScore());
        assertEquals(72.5, saved.getAvgScore());
        assertEquals(85, saved.getPassCount());
        assertEquals(15, saved.getFailCount());
        assertEquals(85.0, saved.getPassRate());
        assertEquals(10, saved.getExcellentCount());
        assertEquals(10.0, saved.getExcellentRate());
        assertEquals("0", saved.getStatus());
        assertNotNull(saved.getStatTime());
        assertEquals(saved.getTotalStudents(), stat.getTotalStudents());
    }

    @Test
    @DisplayName("已有快照时走更新而不是新增")
    void updatesExistingSnapshot()
    {
        AemGradeStatistics existing = new AemGradeStatistics();
        existing.setStatId(9L);
        when(aemGradeStatisticsMapper.aggregateGradeByCourse(COURSE_ID, SEMESTER_ID)).thenReturn(agg());
        when(aemGradeStatisticsMapper.selectByCourseAndSemester(COURSE_ID, SEMESTER_ID)).thenReturn(existing);

        AemGradeStatistics stat = service.aggregateByCourse(COURSE_ID, SEMESTER_ID);

        verify(aemGradeStatisticsMapper).updateAemGradeStatistics(existing);
        verify(aemGradeStatisticsMapper, never()).insertAemGradeStatistics(any());
        assertEquals(9L, stat.getStatId());
        assertEquals(100, stat.getTotalStudents());
    }

    @Test
    @DisplayName("学期批量聚合跳过无课程ID的行并统一批次号")
    void aggregatesBySemester()
    {
        Map<String, Object> noCourse = new LinkedHashMap<>();
        noCourse.put("totalStudents", 3);
        when(aemGradeStatisticsMapper.aggregateGradeBySemester(SEMESTER_ID)).thenReturn(Arrays.asList(agg(), noCourse));
        when(aemGradeStatisticsMapper.selectByCourseAndSemester(any(), any())).thenReturn(null);

        assertEquals(1, service.aggregateBySemester(SEMESTER_ID));

        ArgumentCaptor<AemGradeStatistics> captor = ArgumentCaptor.forClass(AemGradeStatistics.class);
        verify(aemGradeStatisticsMapper).updateAemGradeStatistics(captor.capture());
        assertTrue(captor.getValue().getBatchNo().startsWith("STAT"));
        verify(aemGradeStatisticsMapper).insertAemGradeStatistics(any());
    }

    @Test
    @DisplayName("学期无数据时返回 0")
    void returnsZeroWhenSemesterEmpty()
    {
        when(aemGradeStatisticsMapper.aggregateGradeBySemester(SEMESTER_ID)).thenReturn(null);
        assertEquals(0, service.aggregateBySemester(SEMESTER_ID));

        when(aemGradeStatisticsMapper.aggregateGradeBySemester(SEMESTER_ID)).thenReturn(Collections.emptyList());
        assertEquals(0, service.aggregateBySemester(SEMESTER_ID));
    }

    @Test
    @DisplayName("分布与概览为空时返回空 Map，非空原样返回")
    void handlesDistributionAndOverview()
    {
        when(aemGradeStatisticsMapper.scoreDistribution(COURSE_ID, SEMESTER_ID)).thenReturn(null);
        assertTrue(service.scoreDistribution(COURSE_ID, SEMESTER_ID).isEmpty());

        Map<String, Object> dist = new HashMap<>();
        dist.put("excellent", 3);
        when(aemGradeStatisticsMapper.scoreDistribution(COURSE_ID, SEMESTER_ID)).thenReturn(dist);
        assertSame(dist, service.scoreDistribution(COURSE_ID, SEMESTER_ID));

        when(aemGradeStatisticsMapper.semesterOverview(SEMESTER_ID)).thenReturn(null);
        assertTrue(service.semesterOverview(SEMESTER_ID).isEmpty());
    }

    @Test
    @DisplayName("排名/班级/教师/专业/趋势查询直接委托 Mapper")
    void delegatesDimensionQueries()
    {
        List<Map<String, Object>> rows = Collections.singletonList(new HashMap<>());
        when(aemGradeStatisticsMapper.courseRanking(COURSE_ID, SEMESTER_ID)).thenReturn(rows);
        when(aemGradeStatisticsMapper.statByClass(SEMESTER_ID, COURSE_ID)).thenReturn(rows);
        when(aemGradeStatisticsMapper.statByTeacher(SEMESTER_ID)).thenReturn(rows);
        when(aemGradeStatisticsMapper.statByMajor(SEMESTER_ID)).thenReturn(rows);
        when(aemGradeStatisticsMapper.gradeTrend(COURSE_ID)).thenReturn(rows);

        assertSame(rows, service.courseRanking(COURSE_ID, SEMESTER_ID));
        assertSame(rows, service.statByClass(SEMESTER_ID, COURSE_ID));
        assertSame(rows, service.statByTeacher(SEMESTER_ID));
        assertSame(rows, service.statByMajor(SEMESTER_ID));
        assertSame(rows, service.gradeTrend(COURSE_ID));
    }

    private Map<String, Object> agg()
    {
        Map<String, Object> agg = new LinkedHashMap<>();
        agg.put("courseId", COURSE_ID);
        agg.put("totalStudents", 100);
        agg.put("maxScore", 95.0);
        agg.put("minScore", 40.0);
        agg.put("avgScore", 72.5);
        agg.put("passCount", 85);
        agg.put("failCount", 15);
        agg.put("passRate", 85.0);
        agg.put("excellentCount", 10);
        agg.put("excellentRate", 10.0);
        return agg;
    }
}
