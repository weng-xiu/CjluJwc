package com.yu.aem.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.aem.mapper.AemGradePredictionMapper;

/**
 * 成绩与学业预测服务测试（G5 覆盖率爬坡 · V6.35 · yu-aem）。
 *
 * <p>预测结果会直接影响预警名单，锁定全部确定性算法：① 最小二乘斜率与外推值（含单学期不外推、外推裁剪 0-100）；
 * ② 三维风险分级（低表现/明显下滑/不及格门数）及四档标签与建议；③ 难度指数 = 0.5×(100−均分)+0.3×(100−通过率)+0.2×不及格率
 * 与高/中/低分档、按难度降序；④ 风险看板的四档分布统计；⑤ 非法数值按 0 处理。Mapper 全 Mock。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AemGradePredictionServiceImplTest
{
    private static final Long STUDENT_ID = 500L;

    @Mock
    private AemGradePredictionMapper predictionMapper;

    @InjectMocks
    private AemGradePredictionServiceImpl service;

    @BeforeEach
    void setUp()
    {
        ReflectionTestUtils.setField(service, "lowScoreLine", 60D);
        ReflectionTestUtils.setField(service, "declineSlope", -3.0D);
    }

    @Nested
    @DisplayName("学业风险预测")
    class PredictRisk
    {
        @Test
        @DisplayName("无成绩数据时标记为无数据并给出关注建议")
        void handlesNoData()
        {
            when(predictionMapper.selectStudentBase(STUDENT_ID)).thenReturn(null);
            when(predictionMapper.selectStudentSemesterSeries(STUDENT_ID)).thenReturn(null);

            Map<String, Object> result = service.predictStudentRisk(STUDENT_ID);

            assertEquals("1", result.get("riskLevel"));
            assertEquals("无成绩数据", result.get("riskLabel"));
            assertEquals(0, result.get("semesterCount"));
            assertEquals(0.0, result.get("trendSlope"));
            assertNotNull(result.get("base"));
            assertEquals(4, ((List<?>) result.get("factors")).size());
            assertTrue(!((List<?>) result.get("suggestions")).isEmpty());
        }

        @Test
        @DisplayName("成绩稳步上升：外推裁剪到 100，判定平稳向好")
        void detectsImprovingTrend()
        {
            when(predictionMapper.selectStudentSemesterSeries(STUDENT_ID))
                    .thenReturn(series(mark(60, 0), mark(70, 0), mark(80, 0), mark(90, 0)));

            Map<String, Object> result = service.predictStudentRisk(STUDENT_ID);

            assertEquals(10.0, result.get("trendSlope"));
            assertEquals(100.0, result.get("predictedNextScore"));
            assertEquals(5.0, result.get("predictedNextGpa"));
            assertEquals("0", result.get("riskLevel"));
            assertEquals("平稳向好", result.get("riskLabel"));
            assertEquals(2, ((List<?>) result.get("suggestions")).size());
        }

        @Test
        @DisplayName("明显下滑触发预警并提示排查学习方法")
        void detectsDecliningTrend()
        {
            when(predictionMapper.selectStudentSemesterSeries(STUDENT_ID))
                    .thenReturn(series(mark(85, 0), mark(80, 0), mark(75, 0), mark(70, 0)));

            Map<String, Object> result = service.predictStudentRisk(STUDENT_ID);

            assertEquals(-5.0, result.get("trendSlope"));
            assertEquals(65.0, result.get("predictedNextScore"));
            assertEquals("2", result.get("riskLevel"));
            assertTrue(((List<?>) result.get("suggestions")).size() >= 2);
        }

        @Test
        @DisplayName("最近学期不及格或低于及格线判定高危")
        void detectsHighRisk()
        {
            when(predictionMapper.selectStudentSemesterSeries(STUDENT_ID))
                    .thenReturn(series(mark(70, 0), mark(55, 2)));

            Map<String, Object> result = service.predictStudentRisk(STUDENT_ID);

            assertEquals("3", result.get("riskLevel"));
            assertEquals("高危", result.get("riskLabel"));
            assertEquals(2, ((List<?>) result.get("suggestions")).size());
        }

        @Test
        @DisplayName("累计不及格达 3 门时即使近期成绩正常也判高危")
        void detectsHighRiskByFailCount()
        {
            when(predictionMapper.selectStudentSemesterSeries(STUDENT_ID))
                    .thenReturn(series(mark(90, 0), mark(88, 3)));

            assertEquals("3", service.predictStudentRisk(STUDENT_ID).get("riskLevel"));
        }

        @Test
        @DisplayName("单学期不外推，低均分判定关注")
        void handlesSingleSemester()
        {
            when(predictionMapper.selectStudentSemesterSeries(STUDENT_ID))
                    .thenReturn(series(mark(71, 0)));

            Map<String, Object> result = service.predictStudentRisk(STUDENT_ID);

            assertEquals(0.0, result.get("trendSlope"));
            assertEquals(71.0, result.get("predictedNextScore"));
            assertEquals("1", result.get("riskLevel"));
        }

        @Test
        @DisplayName("非法数值按 0 处理，不中断预测")
        void treatsIllegalNumberAsZero()
        {
            Map<String, Object> bad = new LinkedHashMap<>();
            bad.put("avgScore", "not-a-number");
            bad.put("avgGpa", null);
            bad.put("failCount", "x");
            when(predictionMapper.selectStudentSemesterSeries(STUDENT_ID))
                    .thenReturn(Collections.singletonList(bad));

            Map<String, Object> result = service.predictStudentRisk(STUDENT_ID);

            assertEquals(0.0, result.get("predictedNextScore"));
            assertEquals("3", result.get("riskLevel"));
        }
    }

    @Nested
    @DisplayName("课程难度画像")
    class Difficulty
    {
        @Test
        @DisplayName("无数据返回空列表")
        void returnsEmptyWhenNoRows()
        {
            when(predictionMapper.selectCourseDifficulty(2L)).thenReturn(null);

            assertTrue(service.courseDifficultyProfile(2L).isEmpty());
        }

        @Test
        @DisplayName("难度指数按三项加权计算并分档、降序排列")
        void calculatesIndexAndSorts()
        {
            when(predictionMapper.selectCourseDifficulty(2L)).thenReturn(Arrays.asList(
                    difficultyRow(90D, 95D),
                    difficultyRow(50D, 40D),
                    difficultyRow(70D, 80D)));

            List<Map<String, Object>> profile = service.courseDifficultyProfile(2L);

            assertEquals(3, profile.size());
            // 50 分 / 40% 通过：0.5×50 + 0.3×60 + 0.2×60 = 55 → 高
            assertEquals(55.0, profile.get(0).get("difficultyIndex"));
            assertEquals("高", profile.get(0).get("difficultyLevel"));
            assertEquals(60.0, profile.get(0).get("failRate"));
            // 70 分 / 80% 通过：15 + 6 + 4 = 25 → 低
            assertEquals("低", profile.get(1).get("difficultyLevel"));
            // 90 分 / 95% 通过：5 + 1.5 + 1 = 7.5 → 低
            assertEquals(7.5, profile.get(2).get("difficultyIndex"));
        }

        @Test
        @DisplayName("通过率超过 100 时不叫负的不及格率")
        void clampsFailRate()
        {
            when(predictionMapper.selectCourseDifficulty(2L))
                    .thenReturn(Collections.singletonList(difficultyRow(80D, 120D)));

            assertEquals(0.0, service.courseDifficultyProfile(2L).get(0).get("failRate"));
        }
    }

    @Nested
    @DisplayName("风险看板")
    class RiskBoard
    {
        @Test
        @DisplayName("无数据时分布全零")
        void handlesEmptyBase()
        {
            when(predictionMapper.selectStudentRiskBase(2L, 9L)).thenReturn(null);

            Map<String, Object> board = service.riskBoard(2L, 9L);

            assertEquals(0, board.get("total"));
            Map<?, ?> dist = (Map<?, ?>) board.get("distribution");
            assertEquals(0, dist.get("高危"));
            assertEquals(0, dist.get("平稳"));
        }

        @Test
        @DisplayName("四档按均分/GPA/不及格门数分流并统计")
        void classifiesRows()
        {
            when(predictionMapper.selectStudentRiskBase(2L, 9L)).thenReturn(Arrays.asList(
                    riskRow(90D, 4.0, 0),
                    riskRow(55D, 1.0, 0),
                    riskRow(75D, 1.5, 0),
                    riskRow(80D, 3.0, 1)));

            Map<String, Object> board = service.riskBoard(2L, 9L);

            assertEquals(4, board.get("total"));
            Map<?, ?> dist = (Map<?, ?>) board.get("distribution");
            assertEquals(1, dist.get("高危"));
            assertEquals(2, dist.get("预警"));
            assertEquals(0, dist.get("关注"));
            assertEquals(1, dist.get("平稳"));
            List<?> list = (List<?>) board.get("list");
            assertEquals("3", ((Map<?, ?>) list.get(1)).get("riskLevel"));
        }
    }

    @SafeVarargs
    private final List<Map<String, Object>> series(Map<String, Object>... rows)
    {
        return new ArrayList<>(Arrays.asList(rows));
    }

    private Map<String, Object> mark(double avgScore, int failCount)
    {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("avgScore", avgScore);
        row.put("avgGpa", avgScore / 10.0 - 5.0);
        row.put("failCount", failCount);
        return row;
    }

    private Map<String, Object> difficultyRow(double avgScore, double passRate)
    {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("courseId", 1L);
        row.put("avgScore", avgScore);
        row.put("passRate", passRate);
        return row;
    }

    private Map<String, Object> riskRow(double avgScore, double avgGpa, int failCount)
    {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("studentId", STUDENT_ID);
        row.put("avgScore", avgScore);
        row.put("avgGpa", avgGpa);
        row.put("failCount", failCount);
        return row;
    }
}
