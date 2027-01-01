package com.yu.portal.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.portal.mapper.PortalAiMapper;
import com.yu.system.facade.SystemCollaborationFacade;
import com.yu.tpm.domain.TpmCourseOffering;
import com.yu.tpm.domain.TpmSelectionEnrollment;
import com.yu.tpm.domain.TpmSelectionRound;
import com.yu.tpm.facade.TpmPortalFacade;

/**
 * 门户 AI 选课推荐支撑类测试（V8.36 · yu-portal）。
 *
 * <p>直接调用 {@link PortalAiRecommendSupport#recommend}，锁定此前未覆盖的「信号缺数据」分支：
 * 候选全部无课程号（批量查询走空集合短路）、培养方案不匹配、模块要求为 0 或已达成、
 * 建议学期为 0、评教低于全校均值、容量为 0、冲突校验返回 null、已修读学期为 0 的文案兜底。
 * 全部依赖 Mock，不连库。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PortalAiRecommendSupportTest
{
    private static final Long STUDENT_ID = 101L;

    private static final Long MAJOR_ID = 5L;

    private static final Long PLAN_ID = 66L;

    private static final Long ROUND_ID = 1L;

    @Mock
    private PortalAiMapper portalAiMapper;

    @Mock
    private TpmPortalFacade roundService;

    @Mock
    private TpmPortalFacade offeringService;

    @Mock
    private TpmPortalFacade enrollmentService;

    @Mock
    private SystemCollaborationFacade configService;

    @BeforeEach
    void setUp()
    {
        when(portalAiMapper.selectCourseInfoByIds(any())).thenReturn(new ArrayList<>());
        when(portalAiMapper.selectPlanModuleRequire(anyLong())).thenReturn(new ArrayList<>());
        when(portalAiMapper.selectStudentEarnedByCategory(anyLong())).thenReturn(new ArrayList<>());
        when(portalAiMapper.selectCourseEvalStat(any())).thenReturn(new ArrayList<>());
        when(portalAiMapper.selectEvalGlobalAvg()).thenReturn(null);
        when(portalAiMapper.selectStudentSemesterProgress(anyLong())).thenReturn(null);
        when(enrollmentService.selectTpmSelectionEnrollmentList(any())).thenReturn(new ArrayList<>());
        when(enrollmentService.checkSelectionConflicts(anyLong(), anyLong(), anyLong()))
                .thenReturn(new ArrayList<>());

        TpmSelectionRound round = new TpmSelectionRound();
        round.setRoundId(ROUND_ID);
        round.setSemesterId(99L);
        round.setRoundName("2026 秋季第一轮");
        round.setRoundStatus("1");
        round.setMaxCoursesPerStudent(5);
        when(roundService.selectTpmSelectionRoundList(any()))
                .thenReturn(new ArrayList<>(Collections.singletonList(round)));
        when(portalAiMapper.selectStudentProfile(STUDENT_ID)).thenReturn(profile(MAJOR_ID));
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

    private static Map<String, Object> profile(Long majorId)
    {
        return map("studentId", STUDENT_ID, "majorId", majorId, "enrollmentYear", 2023,
                "majorName", "计算机科学与技术", "className", "计科2301");
    }

    private static TpmCourseOffering offering(Long offeringId, Long courseId, String name, Double credit,
            Integer maxStudents, Integer enrolled)
    {
        TpmCourseOffering o = new TpmCourseOffering();
        o.setOfferingId(offeringId);
        o.setCourseId(courseId);
        o.setCourseName(name);
        o.setCourseCode("C" + offeringId);
        o.setCredit(credit);
        o.setMaxStudents(maxStudents);
        o.setEnrolledCount(enrolled);
        o.setTeacherName("教师" + offeringId);
        return o;
    }

    private Map<String, Object> recommend()
    {
        return PortalAiRecommendSupport.recommend(portalAiMapper, roundService, offeringService,
                enrollmentService, configService, STUDENT_ID);
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> items(Map<String, Object> result)
    {
        return (List<Map<String, Object>>) result.get("items");
    }

    @Test
    @DisplayName("候选全部无课程号：课程信息与评教批量查询走空集合短路，打分为空并给默认理由")
    void allCandidatesWithoutCourseId()
    {
        when(offeringService.selectTpmCourseOfferingListForPortal(any()))
                .thenReturn(Arrays.asList(offering(40L, null, "无课程号课程", null, null, null)));

        Map<String, Object> r = recommend();

        assertEquals(true, r.get("available"));
        assertEquals(1, items(r).size());
        Map<String, Object> item = items(r).get(0);
        assertNull(item.get("score"), "无任何信号参与打分时分数为空");
        assertEquals(Collections.singletonList("本轮已确认开课且与本人已选课程无冲突"), item.get("reasons"),
                "学分缺失时默认理由只剩一条");
        assertNull(item.get("courseCategory"));
        assertNull(item.get("semesterOrder"));
        assertTrue(String.valueOf(r.get("signalNote")).contains("培养方案"),
                "未配置培养方案时给出信号不参与评分的说明");
    }

    @Test
    @DisplayName("课程不在本人培养方案内、模块要求为 0、建议学期为 0：只保留容量信号")
    void planMismatchAndZeroRequirement()
    {
        when(portalAiMapper.selectPublishedPlan(MAJOR_ID))
                .thenReturn(map("planId", PLAN_ID, "planName", "2023级培养方案", "totalCredits", 160d));
        when(portalAiMapper.selectCourseInfoByIds(any())).thenReturn(Collections.singletonList(
                map("courseId", 600L, "planId", 77L, "courseCategory", "MAJOR", "semesterOrder", 0d)));
        when(portalAiMapper.selectPlanModuleRequire(PLAN_ID)).thenReturn(Collections.singletonList(
                map("creditType", "MAJOR", "creditTypeName", "专业", "requiredCredit", 0d)));
        when(offeringService.selectTpmCourseOfferingListForPortal(any()))
                .thenReturn(Arrays.asList(offering(60L, 600L, "操作系统", 2d, 50, 5)));

        Map<String, Object> r = recommend();

        Map<String, Object> item = items(r).get(0);
        assertFalse(((List<?>) item.get("reasons")).contains("本人专业培养方案内课程"), "方案不匹配不应出现方案理由");
        assertEquals(2, ((List<?>) item.get("signals")).size(), "方案不匹配信号与容量信号参与打分");
        assertEquals("PLAN", ((Map<?, ?>) ((List<?>) item.get("signals")).get(0)).get("code"));
        assertEquals(0d, ((Number) ((Map<?, ?>) ((List<?>) item.get("signals")).get(0)).get("value")).doubleValue());
        assertEquals("CAPACITY", ((Map<?, ?>) ((List<?>) item.get("signals")).get(1)).get("code"));
        assertTrue(String.valueOf(r.get("signalNote")).contains("2023级培养方案"));
    }

    @Test
    @DisplayName("模块学分已达标且评教低于全校均值、容量未配置：不产生缺口与质量理由")
    void gapZeroAndEvalBelowGlobalAndNoCapacity()
    {
        when(portalAiMapper.selectPublishedPlan(MAJOR_ID))
                .thenReturn(map("planId", PLAN_ID, "planName", "2023级培养方案", "totalCredits", 160d));
        when(portalAiMapper.selectCourseInfoByIds(any())).thenReturn(Collections.singletonList(
                map("courseId", 700L, "planId", PLAN_ID, "courseCategory", "GENERAL", "semesterOrder", 5d)));
        when(portalAiMapper.selectPlanModuleRequire(PLAN_ID)).thenReturn(Collections.singletonList(
                map("creditType", "GENERAL", "creditTypeName", "通识", "requiredCredit", 40d)));
        when(portalAiMapper.selectStudentEarnedByCategory(STUDENT_ID)).thenReturn(Collections.singletonList(
                map("creditType", "GENERAL", "earnedCredit", 40d)));
        when(portalAiMapper.selectCourseEvalStat(any())).thenReturn(Collections.singletonList(
                map("courseId", 700L, "avgScore", 70d, "evalCount", 8)));
        when(portalAiMapper.selectEvalGlobalAvg()).thenReturn(map("globalAvgScore", 80d));
        when(portalAiMapper.selectStudentSemesterProgress(STUDENT_ID)).thenReturn(map("studiedSemesters", 3d));
        when(offeringService.selectTpmCourseOfferingListForPortal(any()))
                .thenReturn(Arrays.asList(offering(70L, 700L, "大学语文", 2d, 0, 0)));

        Map<String, Object> r = recommend();

        List<?> reasons = (List<?>) items(r).get(0).get("reasons");
        assertTrue(reasons.contains("本人专业培养方案内课程"));
        assertFalse(reasons.stream().anyMatch(x -> String.valueOf(x).contains("模块学分")),
                "模块已达标不应出现补学分理由");
        assertFalse(reasons.contains("评教分高于全校均值"));
        assertFalse(reasons.stream().anyMatch(x -> String.valueOf(x).contains("剩余容量")),
                "容量为 0 时容量信号不参与打分");
        assertEquals(4, ((List<?>) items(r).get(0).get("signals")).size());
        assertTrue(String.valueOf(r.get("signalNote")).contains("已修读 3 个学期"));
    }

    @Test
    @DisplayName("冲突校验返回 null 视为无冲突；已修读学期为 0 时进度按第 1 学期估算")
    void nullConflictAndZeroStudiedSemesters()
    {
        when(portalAiMapper.selectStudentSemesterProgress(STUDENT_ID)).thenReturn(map("studiedSemesters", 0d));
        when(offeringService.selectTpmCourseOfferingListForPortal(any()))
                .thenReturn(Arrays.asList(offering(80L, 800L, "线性代数", 3d, 60, 6)));
        when(enrollmentService.checkSelectionConflicts(STUDENT_ID, 80L, ROUND_ID)).thenReturn(null);

        Map<String, Object> r = recommend();

        assertEquals(1, items(r).size(), "冲突校验返回 null 不能当成有冲突");
        assertTrue(((List<?>) r.get("excluded")).isEmpty());
        assertTrue(String.valueOf(r.get("signalNote")).contains("第 1 学期"));
    }

    @Test
    @DisplayName("已选课程无教学班号时不计学分，门数上限为空时剩余门数为 null")
    void enrollmentWithoutOfferingIdAndOpenCourseLimit()
    {
        TpmSelectionRound round = new TpmSelectionRound();
        round.setRoundId(ROUND_ID);
        round.setSemesterId(99L);
        round.setRoundStatus("1");
        when(roundService.selectTpmSelectionRoundList(any()))
                .thenReturn(new ArrayList<>(Collections.singletonList(round)));
        TpmSelectionEnrollment e = new TpmSelectionEnrollment();
        e.setStudentId(STUDENT_ID);
        e.setRoundId(ROUND_ID);
        e.setResultStatus("1");
        when(enrollmentService.selectTpmSelectionEnrollmentList(any()))
                .thenReturn(new ArrayList<>(Collections.singletonList(e)));
        when(offeringService.selectTpmCourseOfferingListForPortal(any()))
                .thenReturn(Arrays.asList(offering(90L, 900L, "离散数学", 3d, 60, 6)));

        Map<String, Object> r = recommend();

        Map<?, ?> quota = (Map<?, ?>) r.get("quota");
        assertEquals(0, quota.get("selectedCourses"));
        assertEquals(0d, ((Number) quota.get("selectedCredit")).doubleValue(), 1e-9);
        assertNull(quota.get("remainingCourses"), "门数不限时剩余门数为空");
        assertEquals(1, items(r).size());
    }

    @Test
    @DisplayName("开课列表为 null 时按空候选处理，返回可用但无推荐项")
    void nullOfferingList()
    {
        when(offeringService.selectTpmCourseOfferingListForPortal(any())).thenReturn(null);

        Map<String, Object> r = recommend();

        assertEquals(true, r.get("available"));
        assertTrue(items(r).isEmpty());
        assertTrue(String.valueOf(r.get("note")).contains("暂无新的推荐候选"));
    }
}
