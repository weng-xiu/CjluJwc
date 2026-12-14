package com.yu.portal.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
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

import com.yu.portal.mapper.PortalAiMapper;
import com.yu.system.service.impl.SysConfigServiceImpl;
import com.yu.tpm.domain.TpmCourseOffering;
import com.yu.tpm.domain.TpmSelectionEnrollment;
import com.yu.tpm.domain.TpmSelectionRound;
import com.yu.tpm.domain.dto.ConflictWarning;
import com.yu.tpm.service.impl.TpmCourseOfferingServiceImpl;
import com.yu.tpm.service.impl.TpmSelectionEnrollmentServiceImpl;
import com.yu.tpm.service.impl.TpmSelectionRoundServiceImpl;

/**
 * 门户 AI 分析服务覆盖率测试（G5 覆盖率爬坡 · V6.42 · yu-portal）。
 *
 * <p>只新增测试、不改生产代码，按「硬约束复用 + 多信号加权」的口径逐条锁定
 * {@link PortalAiServiceImpl} 的两条主链路：</p>
 * <p>选课推荐：① 无学籍/无进行中轮次直接不可用；② 候选为空、门数或学分已达上限的短路说明；
 * ③ 五类打分信号（方案匹配/模块缺口/修读进度/评教水平/容量余量）全部命中与全部缺失；
 * ④ 冲突候选进「未推荐原因」而不进推荐项；⑤ TOP-N 截断与 rank、配置项缺省与非法值降级；
 * ⑥ 候选上限 40 条的保护阈值。</p>
 * <p>学业画像：① 无学籍不可用；② 六维画像在「数据齐全」与「全无数据」两端的取值与文案；
 * ③ 模块达成率、最短板模块、预警扣分、修读积极性（有轮次/无轮次）的分支；
 * ④ 建议生成的四类分支与「各维度均达标」时的兜底文案。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PortalAiServiceImplCoverageTest
{
    private static final Long STUDENT_ID = 101L;

    private static final Long MAJOR_ID = 5L;

    private static final Long PLAN_ID = 66L;

    private static final Long ROUND_ID = 1L;

    @Mock
    private PortalAiMapper portalAiMapper;

    @Mock
    private TpmSelectionRoundServiceImpl tpmSelectionRoundService;

    @Mock
    private TpmCourseOfferingServiceImpl tpmCourseOfferingService;

    @Mock
    private TpmSelectionEnrollmentServiceImpl tpmSelectionEnrollmentService;

    @Mock
    private SysConfigServiceImpl configService;

    @InjectMocks
    private PortalAiServiceImpl service;

    @BeforeEach
    void setUp()
    {
        when(portalAiMapper.selectCourseInfoByIds(any())).thenReturn(new ArrayList<>());
        when(portalAiMapper.selectPlanModuleRequire(anyLong())).thenReturn(new ArrayList<>());
        when(portalAiMapper.selectStudentEarnedByCategory(anyLong())).thenReturn(new ArrayList<>());
        when(portalAiMapper.selectCourseEvalStat(any())).thenReturn(new ArrayList<>());
        when(portalAiMapper.selectEvalGlobalAvg()).thenReturn(null);
        when(portalAiMapper.selectStudentSemesterProgress(anyLong())).thenReturn(null);
        when(tpmSelectionEnrollmentService.selectTpmSelectionEnrollmentList(any())).thenReturn(new ArrayList<>());
        when(tpmSelectionEnrollmentService.checkSelectionConflicts(anyLong(), anyLong(), anyLong()))
                .thenReturn(new ArrayList<>());
    }

    /** 构造可变有序 Map，便于按列名拼装聚合查询结果 */
    private static Map<String, Object> map(Object... kv)
    {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2)
        {
            m.put(String.valueOf(kv[i]), kv[i + 1]);
        }
        return m;
    }

    private static Map<String, Object> profile()
    {
        return map("studentId", STUDENT_ID, "majorId", MAJOR_ID, "enrollmentYear", 2023,
                "majorName", "计算机科学与技术", "className", "计科2301");
    }

    private static TpmSelectionRound round(Integer maxCourses)
    {
        TpmSelectionRound r = new TpmSelectionRound();
        r.setRoundId(ROUND_ID);
        r.setSemesterId(99L);
        r.setRoundName("2026 秋季第一轮");
        r.setRoundStatus("1");
        r.setMaxCoursesPerStudent(maxCourses);
        return r;
    }

    private static TpmCourseOffering offering(Long offeringId, Long courseId, String name, Double credit,
            Integer maxStudents, Integer enrolled)
    {
        TpmCourseOffering o = new TpmCourseOffering();
        o.setOfferingId(offeringId);
        o.setCourseId(courseId);
        o.setCourseName(name);
        o.setCourseCode("C" + courseId);
        o.setCredit(credit);
        o.setMaxStudents(maxStudents);
        o.setEnrolledCount(enrolled);
        o.setTeacherName("教师" + offeringId);
        return o;
    }

    private static TpmSelectionEnrollment enrollment(Long offeringId, String resultStatus)
    {
        TpmSelectionEnrollment e = new TpmSelectionEnrollment();
        e.setStudentId(STUDENT_ID);
        e.setRoundId(ROUND_ID);
        e.setCourseOfferingId(offeringId);
        e.setResultStatus(resultStatus);
        return e;
    }

    private void stubRound(TpmSelectionRound round)
    {
        when(tpmSelectionRoundService.selectTpmSelectionRoundList(any()))
                .thenReturn(round == null ? new ArrayList<>() : new ArrayList<>(Collections.singletonList(round)));
    }

    private void stubOfferings(TpmCourseOffering... offerings)
    {
        when(tpmCourseOfferingService.selectTpmCourseOfferingListForPortal(any()))
                .thenReturn(offerings == null ? null : new ArrayList<>(Arrays.asList(offerings)));
    }

    private void stubEnrollments(TpmSelectionEnrollment... enrollments)
    {
        when(tpmSelectionEnrollmentService.selectTpmSelectionEnrollmentList(any()))
                .thenReturn(enrollments == null ? null : new ArrayList<>(Arrays.asList(enrollments)));
    }

    @Nested
    @DisplayName("选课推荐")
    class Recommend
    {
        @Test
        @DisplayName("无学籍 / 无进行中轮次：返回不可用且给出原因")
        void unavailableWhenNoProfileOrNoRound()
        {
            Map<String, Object> noProfile = service.recommendCourses(null);
            assertEquals(false, noProfile.get("available"));
            assertNull(noProfile.get("studentId"));
            assertTrue(String.valueOf(noProfile.get("note")).contains("学籍"));

            when(portalAiMapper.selectStudentProfile(STUDENT_ID)).thenReturn(null);
            assertEquals(false, service.recommendCourses(STUDENT_ID).get("available"));

            when(portalAiMapper.selectStudentProfile(STUDENT_ID)).thenReturn(profile());
            stubRound(null);
            Map<String, Object> noRound = service.recommendCourses(STUDENT_ID);
            assertEquals(false, noRound.get("available"));
            assertTrue(String.valueOf(noRound.get("note")).contains("选课轮次"));
        }

        @Test
        @DisplayName("候选为空：全部已确认开课均在本人清单中")
        void emptyCandidates()
        {
            when(portalAiMapper.selectStudentProfile(STUDENT_ID)).thenReturn(profile());
            stubRound(round(4));
            stubOfferings(offering(20L, 200L, "高等数学", 3d, 60, 10));
            stubEnrollments(enrollment(20L, "1"));

            Map<String, Object> r = service.recommendCourses(STUDENT_ID);

            assertEquals(true, r.get("available"));
            assertTrue(((List<?>) r.get("items")).isEmpty());
            assertTrue(String.valueOf(r.get("note")).contains("暂无新的推荐候选"));
            assertEquals(1, ((Map<?, ?>) r.get("quota")).get("selectedCourses"));
            assertEquals(3, ((Map<?, ?>) r.get("quota")).get("remainingCourses"));
            assertEquals(3d, ((Number) ((Map<?, ?>) r.get("quota")).get("selectedCredit")).doubleValue(), 1e-9);
        }

        @Test
        @DisplayName("门数或学分已达上限：给出上限提示且不推荐")
        void quotaExhausted()
        {
            when(portalAiMapper.selectStudentProfile(STUDENT_ID)).thenReturn(profile());
            stubOfferings(offering(20L, 200L, "高等数学", 3d, 60, 10), offering(30L, 300L, "大学物理", 3d, 60, 10));
            stubEnrollments(enrollment(20L, "1"));

            // 门数上限 1 且已选 1 门
            stubRound(round(1));
            Map<String, Object> byCourses = service.recommendCourses(STUDENT_ID);
            assertTrue(((List<?>) byCourses.get("items")).isEmpty());
            assertTrue(String.valueOf(byCourses.get("note")).contains("已达上限"));

            // 门数不限，但学分上限配置为 2，已选 3 学分
            stubRound(round(null));
            when(configService.selectConfigByKey("ai.recommend.maxCredits")).thenReturn("2");
            Map<String, Object> byCredits = service.recommendCourses(STUDENT_ID);
            assertTrue(((List<?>) byCredits.get("items")).isEmpty());
            assertTrue(String.valueOf(byCredits.get("note")).contains("已达上限"));
            assertEquals(2d, ((Number) ((Map<?, ?>) byCredits.get("quota")).get("maxCredits")).doubleValue(), 1e-9);
        }

        @Test
        @DisplayName("五类信号全部命中：分数、理由、信号明细与配额齐备")
        void fullSignals()
        {
            when(portalAiMapper.selectStudentProfile(STUDENT_ID)).thenReturn(profile());
            stubRound(round(5));
            when(portalAiMapper.selectPublishedPlan(MAJOR_ID))
                    .thenReturn(map("planId", PLAN_ID, "planName", "2023级培养方案", "totalCredits", 160d));
            when(portalAiMapper.selectCourseInfoByIds(any())).thenReturn(Arrays.asList(
                    map("courseId", 200L, "planId", PLAN_ID, "courseCategory", "GENERAL", "semesterOrder", 3d),
                    map("courseId", 300L, "planId", 77L, "courseCategory", "MAJOR", "semesterOrder", 3d),
                    map("courseId", 500L, "planId", PLAN_ID, "courseCategory", "MAJOR", "semesterOrder", 3d)));
            when(portalAiMapper.selectPlanModuleRequire(PLAN_ID)).thenReturn(Arrays.asList(
                    map("creditType", "GENERAL", "creditTypeName", "通识", "requiredCredit", 40d, "courseCount", 8),
                    map("creditType", "MAJOR", "creditTypeName", "", "requiredCredit", 60d, "courseCount", 12)));
            when(portalAiMapper.selectStudentEarnedByCategory(STUDENT_ID))
                    .thenReturn(Collections.singletonList(map("creditType", "GENERAL", "earnedCredit", 10d)));
            when(portalAiMapper.selectCourseEvalStat(any()))
                    .thenReturn(Collections.singletonList(map("courseId", 500L, "avgScore", 90d, "evalCount", 12)));
            when(portalAiMapper.selectEvalGlobalAvg()).thenReturn(map("globalAvgScore", 80d));
            when(portalAiMapper.selectStudentSemesterProgress(STUDENT_ID)).thenReturn(map("studiedSemesters", 2d));

            // 已选 20（课程 200）；21 与已选同课程应被跳过；30 冲突；50 五类信号全命中；40 信息全缺
            stubOfferings(offering(20L, 200L, "高等数学", 3d, 60, 10),
                    offering(21L, 200L, "高等数学(另一班)", 3d, 60, 10),
                    offering(30L, 300L, "大学物理", 3d, 60, 59),
                    offering(50L, 500L, "数据结构", 4d, 60, 10),
                    offering(40L, null, "无课程号课程", null, null, null));
            stubEnrollments(enrollment(20L, "1"), enrollment(99L, "2"));
            when(tpmSelectionEnrollmentService.checkSelectionConflicts(STUDENT_ID, 30L, ROUND_ID))
                    .thenReturn(Collections.singletonList(new ConflictWarning("TIME_CONFLICT", "与已选课程时间冲突")));

            Map<String, Object> r = service.recommendCourses(STUDENT_ID);

            assertEquals(true, r.get("available"));
            assertEquals("2026 秋季第一轮", ((Map<?, ?>) r.get("round")).get("roundName"));
            Map<?, ?> quota = (Map<?, ?>) r.get("quota");
            assertEquals(5, quota.get("maxCourses"));
            assertEquals(1, quota.get("selectedCourses"));
            assertEquals(4, quota.get("remainingCourses"));
            assertEquals(27d, ((Number) quota.get("remainingCredit")).doubleValue(), 1e-9);

            List<?> selected = (List<?>) r.get("selected");
            assertEquals(1, selected.size());
            assertEquals(200L, ((Map<?, ?>) selected.get(0)).get("courseId"));

            List<?> items = (List<?>) r.get("items");
            assertEquals(2, items.size());
            Map<?, ?> first = (Map<?, ?>) items.get(0);
            assertEquals(1, first.get("rank"));
            assertEquals(500L, first.get("courseId"));
            assertNotNull(first.get("score"));
            assertEquals(5, ((List<?>) first.get("signals")).size());
            List<?> reasons = (List<?>) first.get("reasons");
            assertTrue(reasons.contains("本人专业培养方案内课程"));
            assertTrue(reasons.contains("可补「MAJOR」模块学分 60 分"));
            assertTrue(reasons.contains("与当前修读进度一致"));
            assertTrue(reasons.contains("评教分高于全校均值"));

            Map<?, ?> blank = (Map<?, ?>) items.get(1);
            assertEquals(40L, blank.get("offeringId"));
            assertNull(blank.get("score"));
            assertEquals(Collections.singletonList("本轮已确认开课且与本人已选课程无冲突"), blank.get("reasons"));

            List<?> excluded = (List<?>) r.get("excluded");
            assertEquals(1, excluded.size());
            assertEquals("与已选课程时间冲突", ((List<?>) ((Map<?, ?>) excluded.get(0)).get("reasons")).get(0));
            assertTrue(String.valueOf(r.get("signalNote")).contains("2023级培养方案"));
            assertTrue(String.valueOf(r.get("signalNote")).contains("全校评教均分 80"));
            assertTrue(String.valueOf(r.get("signalNote")).contains("已修读 2 个学期"));
        }

        @Test
        @DisplayName("候选全部冲突：推荐项为空并给出「未推荐原因」提示")
        void allConflicting()
        {
            when(portalAiMapper.selectStudentProfile(STUDENT_ID)).thenReturn(profile());
            stubRound(round(4));
            stubOfferings(offering(20L, 200L, "高等数学", 3d, 60, 10), offering(30L, 300L, "大学物理", 3d, 60, 10));
            when(tpmSelectionEnrollmentService.checkSelectionConflicts(anyLong(), anyLong(), anyLong()))
                    .thenReturn(Collections.singletonList(new ConflictWarning("COURSE_FULL", "课程已满")));

            Map<String, Object> r = service.recommendCourses(STUDENT_ID);

            assertTrue(((List<?>) r.get("items")).isEmpty());
            assertEquals(2, ((List<?>) r.get("excluded")).size());
            assertTrue(String.valueOf(r.get("note")).contains("未推荐原因"));
        }

        @Test
        @DisplayName("TOP-N 截断与候选上限 40 条")
        @SuppressWarnings("unchecked")
        void topNAndCandidateCap()
        {
            when(portalAiMapper.selectStudentProfile(STUDENT_ID)).thenReturn(profile());
            stubRound(round(60));
            when(configService.selectConfigByKey("ai.recommend.topN")).thenReturn(" 3 ");
            List<TpmCourseOffering> many = new ArrayList<>();
            for (long i = 1; i <= 45; i++)
            {
                many.add(offering(i, 1000L + i, "课程" + i, 2d, 50, 5));
            }
            when(tpmCourseOfferingService.selectTpmCourseOfferingListForPortal(any())).thenReturn(many);

            Map<String, Object> r = service.recommendCourses(STUDENT_ID);

            assertEquals(3, ((List<?>) r.get("items")).size());
            assertEquals(3, ((Map<?, ?>) ((List<?>) r.get("items")).get(2)).get("rank"));
            verify(tpmSelectionEnrollmentService, times(40)).checkSelectionConflicts(anyLong(), anyLong(), anyLong());
        }

        @Test
        @DisplayName("配置项非法与缺失：降级为默认值，非法数值按缺数据跳过")
        void invalidConfigAndNumericNoise()
        {
            Map<String, Object> noisyProfile = profile();
            noisyProfile.put("majorId", "N/A");
            when(portalAiMapper.selectStudentProfile(STUDENT_ID)).thenReturn(noisyProfile);
            when(portalAiMapper.selectPublishedPlan(isNull())).thenReturn(null);
            stubRound(round(null));
            when(configService.selectConfigByKey("ai.recommend.topN")).thenReturn("abc");
            when(configService.selectConfigByKey("ai.recommend.maxCredits")).thenReturn("xyz");
            stubOfferings(offering(20L, 200L, "高等数学", 3d, 60, 10));
            when(portalAiMapper.selectCourseInfoByIds(any())).thenReturn(Collections.singletonList(
                    map("courseId", 200L, "planId", PLAN_ID, "courseCategory", "GENERAL", "semesterOrder", "二")));

            Map<String, Object> r = service.recommendCourses(STUDENT_ID);

            verify(portalAiMapper).selectPublishedPlan(isNull());
            assertEquals(30d, ((Number) ((Map<?, ?>) r.get("quota")).get("maxCredits")).doubleValue(), 1e-9);
            assertEquals(1, ((List<?>) r.get("items")).size());
            String signalNote = String.valueOf(r.get("signalNote"));
            assertTrue(signalNote.contains("未找到本人专业的已发布培养方案"), "实际：" + signalNote);
            assertTrue(signalNote.contains("暂无可用的课程评教数据"), "实际：" + signalNote);
            assertTrue(signalNote.contains("按第 1 学期估算"), "实际：" + signalNote);
        }

        @Test
        @DisplayName("开课列表为 null 时按空候选处理")
        void nullOfferingsTreatedAsEmpty()
        {
            when(portalAiMapper.selectStudentProfile(STUDENT_ID)).thenReturn(profile());
            stubRound(round(4));
            stubOfferings((TpmCourseOffering[]) null);
            when(portalAiMapper.selectPublishedPlan(MAJOR_ID)).thenReturn(null);

            Map<String, Object> r = service.recommendCourses(STUDENT_ID);

            assertEquals(true, r.get("available"));
            assertTrue(((List<?>) r.get("items")).isEmpty());
            assertEquals(4, ((Map<?, ?>) r.get("quota")).get("remainingCourses"));
            assertFalse(String.valueOf(r.get("signalNote")).isEmpty());
        }
    }

    @Nested
    @DisplayName("学业画像")
    class Portrait
    {
        @Test
        @DisplayName("无学籍：返回不可用且给出原因")
        void unavailableWhenNoProfile()
        {
            when(portalAiMapper.selectStudentProfile(STUDENT_ID)).thenReturn(null);
            Map<String, Object> r = service.buildPortrait(STUDENT_ID);
            assertEquals(false, r.get("available"));
            assertTrue(String.valueOf(r.get("note")).contains("学业画像"));

            assertFalse((Boolean) service.buildPortrait(null).get("available"));
        }

        @Test
        @DisplayName("数据齐全：六维画像、模块达成率、总分与短板建议")
        void fullPortrait()
        {
            when(portalAiMapper.selectStudentProfile(STUDENT_ID)).thenReturn(profile());
            when(portalAiMapper.selectPublishedPlan(MAJOR_ID))
                    .thenReturn(map("planId", PLAN_ID, "planName", "2023级培养方案", "totalCredits", 160d));
            when(portalAiMapper.selectStudentGradeSummary(STUDENT_ID))
                    .thenReturn(map("avgScore", 85d, "earnedCredit", 100d, "failCount", 2d, "courseCount", 30d));
            when(portalAiMapper.selectPeerGradeSummary(MAJOR_ID, 2023))
                    .thenReturn(map("peerAvgScore", 80d, "peerCount", 120d));
            when(portalAiMapper.selectRecentGrades(STUDENT_ID, 20)).thenReturn(new ArrayList<>());
            when(portalAiMapper.selectStudentWarnings(STUDENT_ID)).thenReturn(new ArrayList<>());
            when(portalAiMapper.selectCategoryScoreStat(STUDENT_ID)).thenReturn(new ArrayList<>());
            when(portalAiMapper.selectStudentSemesterProgress(STUDENT_ID)).thenReturn(map("studiedSemesters", 4d));
            when(portalAiMapper.selectStudentWarningSummary(STUDENT_ID))
                    .thenReturn(map("total", 3d, "unresolved", 1d, "maxLevel", 2d));
            when(portalAiMapper.selectStudentEarnedByCategory(STUDENT_ID)).thenReturn(Arrays.asList(
                    map("creditType", "GENERAL", "earnedCredit", 10d),
                    map("creditType", "MAJOR", "earnedCredit", 60d)));
            when(portalAiMapper.selectPlanModuleRequire(PLAN_ID)).thenReturn(Arrays.asList(
                    map("creditType", "GENERAL", "creditTypeName", "通识", "requiredCredit", 40d, "courseCount", 8),
                    map("creditType", "MAJOR", "creditTypeName", null, "requiredCredit", 60d, "courseCount", 12),
                    map("creditType", "FREE", "creditTypeName", "任选", "requiredCredit", 0d, "courseCount", 0)));
            when(tpmSelectionRoundService.selectTpmSelectionRoundList(any()))
                    .thenReturn(Collections.singletonList(round(5)));
            stubEnrollments(enrollment(20L, "1"), enrollment(30L, "1"), enrollment(40L, "3"));

            Map<String, Object> r = service.buildPortrait(STUDENT_ID);

            assertEquals(true, r.get("available"));
            assertNotNull(r.get("overallScore"));
            List<?> modules = (List<?>) r.get("modules");
            assertEquals(3, modules.size());
            assertEquals(25d, ((Number) ((Map<?, ?>) modules.get(0)).get("rate")).doubleValue(), 1e-9);
            assertNull(((Map<?, ?>) modules.get(2)).get("rate"));

            List<?> dims = (List<?>) r.get("dims");
            assertEquals(6, dims.size());
            assertEquals(85d, ((Number) ((Map<?, ?>) dims.get(0)).get("value")).doubleValue(), 1e-9);
            assertTrue(String.valueOf(((Map<?, ?>) dims.get(0)).get("text")).contains("高于同专业同年级均分 5 分"));
            assertEquals(62.5d, ((Number) ((Map<?, ?>) dims.get(1)).get("value")).doubleValue(), 1e-9);
            assertEquals(25d, ((Number) ((Map<?, ?>) dims.get(2)).get("value")).doubleValue(), 1e-9);
            assertTrue(String.valueOf(((Map<?, ?>) dims.get(2)).get("text")).contains("最短板为「通识」"));
            assertEquals(100d, ((Number) ((Map<?, ?>) dims.get(3)).get("value")).doubleValue(), 1e-9);
            assertEquals(60d, ((Number) ((Map<?, ?>) dims.get(4)).get("value")).doubleValue(), 1e-9);
            assertTrue(String.valueOf(((Map<?, ?>) dims.get(4)).get("text")).contains("最高等级 2"));
            assertEquals(40d, ((Number) ((Map<?, ?>) dims.get(5)).get("value")).doubleValue(), 1e-9);
            assertTrue(String.valueOf(((Map<?, ?>) dims.get(5)).get("text")).contains("退课 1 次"));

            List<?> suggestions = (List<?>) r.get("suggestions");
            assertTrue(suggestions.contains("总学分达成率 62.5%，请按培养方案剩余学分倒排各学期选课门数。"));
            assertTrue(String.valueOf(suggestions).contains("「通识」模块学分完成度最低"));
            assertTrue(String.valueOf(suggestions).contains("本轮选课门数未达上限"));
        }

        @Test
        @DisplayName("全无数据：六维全部标注原因，总分仅由风险维度得出")
        void emptyPortrait()
        {
            when(portalAiMapper.selectStudentProfile(STUDENT_ID)).thenReturn(profile());
            when(portalAiMapper.selectPublishedPlan(MAJOR_ID)).thenReturn(null);
            when(portalAiMapper.selectStudentGradeSummary(STUDENT_ID)).thenReturn(null);
            when(portalAiMapper.selectPeerGradeSummary(anyLong(), any())).thenReturn(null);
            when(portalAiMapper.selectRecentGrades(anyLong(), org.mockito.ArgumentMatchers.anyInt()))
                    .thenReturn(new ArrayList<>());
            when(portalAiMapper.selectStudentWarnings(anyLong())).thenReturn(new ArrayList<>());
            when(portalAiMapper.selectCategoryScoreStat(anyLong())).thenReturn(new ArrayList<>());
            when(portalAiMapper.selectStudentWarningSummary(anyLong())).thenReturn(null);
            when(tpmSelectionRoundService.selectTpmSelectionRoundList(any())).thenReturn(new ArrayList<>());
            stubEnrollments((TpmSelectionEnrollment[]) null);

            Map<String, Object> r = service.buildPortrait(STUDENT_ID);

            List<?> modules = (List<?>) r.get("modules");
            assertTrue(modules.isEmpty());
            List<?> dims = (List<?>) r.get("dims");
            assertEquals(6, dims.size());
            assertNull(((Map<?, ?>) dims.get(0)).get("value"));
            assertNull(((Map<?, ?>) dims.get(1)).get("value"));
            assertNull(((Map<?, ?>) dims.get(2)).get("value"));
            assertNull(((Map<?, ?>) dims.get(3)).get("value"));
            assertEquals(100d, ((Number) ((Map<?, ?>) dims.get(4)).get("value")).doubleValue(), 1e-9);
            assertTrue(String.valueOf(((Map<?, ?>) dims.get(4)).get("text")).contains("无任何学业预警记录"));
            assertNull(((Map<?, ?>) dims.get(5)).get("value"));
            assertTrue(String.valueOf(((Map<?, ?>) dims.get(5)).get("text")).contains("尚无选课记录"));
            assertEquals(100d, ((Number) r.get("overallScore")).doubleValue(), 1e-9);
            assertEquals(Collections.singletonList("各维度表现均达到 80 分以上，保持当前修读节奏即可。"),
                    r.get("suggestions"));
        }

        @Test
        @DisplayName("成绩偏低：低于 60 分与对比样本缺失的文案，且无进行中轮次时按已选门数说明")
        void lowScoreWithoutPeer()
        {
            when(portalAiMapper.selectStudentProfile(STUDENT_ID)).thenReturn(profile());
            when(portalAiMapper.selectPublishedPlan(MAJOR_ID)).thenReturn(null);
            when(portalAiMapper.selectStudentGradeSummary(STUDENT_ID))
                    .thenReturn(map("avgScore", 55d, "earnedCredit", 20d, "failCount", 3d));
            when(portalAiMapper.selectPeerGradeSummary(anyLong(), any())).thenReturn(map("peerAvgScore", null));
            when(portalAiMapper.selectRecentGrades(anyLong(), org.mockito.ArgumentMatchers.anyInt()))
                    .thenReturn(new ArrayList<>());
            when(portalAiMapper.selectStudentWarnings(anyLong())).thenReturn(new ArrayList<>());
            when(portalAiMapper.selectCategoryScoreStat(anyLong())).thenReturn(new ArrayList<>());
            when(portalAiMapper.selectStudentWarningSummary(anyLong()))
                    .thenReturn(map("total", 0d, "unresolved", 0d, "maxLevel", null));
            when(tpmSelectionRoundService.selectTpmSelectionRoundList(any())).thenReturn(new ArrayList<>());
            stubEnrollments(enrollment(20L, "1"));

            Map<String, Object> r = service.buildPortrait(STUDENT_ID);

            List<?> dims = (List<?>) r.get("dims");
            assertTrue(String.valueOf(((Map<?, ?>) dims.get(0)).get("text")).contains("暂无同专业同年级可对比样本"));
            assertTrue(String.valueOf(((Map<?, ?>) dims.get(5)).get("text")).contains("当前无进行中轮次，已选 1 门"));
            List<?> suggestions = (List<?>) r.get("suggestions");
            assertTrue(suggestions.contains("平均成绩低于 60 分，建议优先复核不及格课程并申请重修或补考安排。"));
        }

        @Test
        @DisplayName("各维度均达标但仍有不及格：兜底建议提示重修")
        void allGoodButHasFail()
        {
            when(portalAiMapper.selectStudentProfile(STUDENT_ID)).thenReturn(profile());
            when(portalAiMapper.selectPublishedPlan(MAJOR_ID))
                    .thenReturn(map("totalCredits", 160d, "planName", "方案"));
            when(portalAiMapper.selectStudentGradeSummary(STUDENT_ID))
                    .thenReturn(map("avgScore", 92d, "earnedCredit", 160d, "failCount", 2d));
            when(portalAiMapper.selectPeerGradeSummary(anyLong(), any())).thenReturn(map("peerAvgScore", 85d));
            when(portalAiMapper.selectRecentGrades(anyLong(), org.mockito.ArgumentMatchers.anyInt()))
                    .thenReturn(new ArrayList<>());
            when(portalAiMapper.selectStudentWarnings(anyLong())).thenReturn(new ArrayList<>());
            when(portalAiMapper.selectCategoryScoreStat(anyLong())).thenReturn(new ArrayList<>());
            when(portalAiMapper.selectStudentSemesterProgress(STUDENT_ID)).thenReturn(map("studiedSemesters", 8d));
            when(portalAiMapper.selectStudentWarningSummary(anyLong())).thenReturn(map("total", 0d, "unresolved", 0d));
            when(tpmSelectionRoundService.selectTpmSelectionRoundList(any())).thenReturn(new ArrayList<>());

            Map<String, Object> r = service.buildPortrait(STUDENT_ID);

            // 方案没有 planId 时模块列表为空，但总学分对比仍生效
            assertTrue(((List<?>) r.get("modules")).isEmpty());
            List<?> dims = (List<?>) r.get("dims");
            assertEquals(100d, ((Number) ((Map<?, ?>) dims.get(1)).get("value")).doubleValue(), 1e-9);
            assertTrue(String.valueOf(((Map<?, ?>) dims.get(3)).get("text")).contains("已修 8 个学期"));
            assertEquals(Collections.singletonList("各维度表现均达到 80 分以上，但仍有 2 门不及格课程，请留意重修安排。"),
                    r.get("suggestions"));
        }
    }
}
