package com.yu.sam.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.common.exception.ServiceException;
import com.yu.sam.domain.SamGraduationReview;
import com.yu.sam.mapper.SamGraduationReviewMapper;
import com.yu.sam.mapper.SamWarningDataMapper;

/**
 * 毕业资格审核单元测试（S1 接线 / S2 判定修正）。
 * 使用 Mockito 隔离数据库，覆盖核心判定分支。
 */
@ExtendWith(MockitoExtension.class)
class SamGraduationReviewServiceImplTest {

    @Mock
    private SamGraduationReviewMapper samGraduationReviewMapper;

    @Mock
    private SamWarningDataMapper samWarningDataMapper;

    @InjectMocks
    private SamGraduationReviewServiceImpl service;

    private SamGraduationReview legacyPassBase() {
        // 旧口径：required 取自已修学分之和，与 earned 相等 → 学分恒达标
        when(samWarningDataMapper.selectStudentEarnedCredits(eq(1L), isNull())).thenReturn(200.0);
        when(samWarningDataMapper.selectStudentRequiredCredits(eq(1L), isNull())).thenReturn(200.0);
        when(samWarningDataMapper.selectStudentFailCourseCount(eq(1L), isNull())).thenReturn(0);
        when(samWarningDataMapper.selectPlanIdByStudent(eq(1L))).thenReturn(null);
        return null;
    }

    @Test
    @DisplayName("S1/旧口径：全部条件满足应自动审核通过并落库")
    void autoReview_legacyAllPass() {
        ReflectionTestUtils.setField(service, "usePlanCredit", false);
        legacyPassBase();
        // 英语/体育：属性与关键字均无课程 → 0 未通过
        when(samWarningDataMapper.countCoursesByCourseCategory(eq(1L), isNull(), any())).thenReturn(0);
        when(samWarningDataMapper.countCoursesByNameKeyword(eq(1L), isNull(), any())).thenReturn(0);

        SamGraduationReview r = service.autoReview(1L);

        assertEquals("1", r.getReviewStatus(), "全部合格应为通过");
        assertEquals("1", r.getIsCreditQualified());
        assertEquals("1", r.getIsCourseQualified());
        assertEquals("1", r.getIsEnglishQualified());
        assertEquals("1", r.getIsPeQualified());
        assertTrue(r.getReviewOpinion().contains("旧口径"), "应记录口径来源");
        verify(samGraduationReviewMapper, times(1)).insertSamGraduationReview(any(SamGraduationReview.class));
    }

    @Test
    @DisplayName("S2：启用培养方案口径且应修学分>已修学分应判定不通过")
    void autoReview_planCreditNotReach() {
        ReflectionTestUtils.setField(service, "usePlanCredit", true);
        when(samWarningDataMapper.selectStudentEarnedCredits(eq(1L), isNull())).thenReturn(150.0);
        when(samWarningDataMapper.selectPlanIdByStudent(eq(1L))).thenReturn(9L);
        when(samWarningDataMapper.selectPlanRequiredCredits(eq(9L))).thenReturn(300.0);
        when(samWarningDataMapper.selectStudentFailCourseCount(eq(1L), isNull())).thenReturn(0);
        when(samWarningDataMapper.selectPlanCreditSections(eq(9L))).thenReturn(null);
        when(samWarningDataMapper.countCoursesByCourseCategory(eq(1L), isNull(), any())).thenReturn(0);
        when(samWarningDataMapper.countCoursesByNameKeyword(eq(1L), isNull(), any())).thenReturn(0);

        SamGraduationReview r = service.autoReview(1L);

        assertEquals("0", r.getIsCreditQualified(), "已修150<方案300，学分不达标");
        assertEquals("2", r.getReviewStatus());
        assertEquals(300.0, r.getRequiredCredits(), 0.001);
        assertTrue(r.getReviewOpinion().contains("培养方案"), "应记录培养方案来源");
    }

    @Test
    @DisplayName("S2：英语课程属性标记优先于关键字判定")
    void autoReview_englishByAttributeMarker() {
        ReflectionTestUtils.setField(service, "usePlanCredit", false);
        when(samWarningDataMapper.selectStudentEarnedCredits(eq(1L), isNull())).thenReturn(200.0);
        when(samWarningDataMapper.selectStudentRequiredCredits(eq(1L), isNull())).thenReturn(200.0);
        when(samWarningDataMapper.selectStudentFailCourseCount(eq(1L), isNull())).thenReturn(0);
        when(samWarningDataMapper.selectPlanIdByStudent(eq(1L))).thenReturn(null);
        // 英语：属性标记存在(2门)且其中1门不及格；体育：无课程
        when(samWarningDataMapper.countCoursesByCourseCategory(eq(1L), isNull(), eq("FOREIGN_LANGUAGE"))).thenReturn(2);
        when(samWarningDataMapper.countFailByCourseCategory(eq(1L), isNull(), eq("FOREIGN_LANGUAGE"))).thenReturn(1);
        when(samWarningDataMapper.countCoursesByCourseCategory(eq(1L), isNull(), eq("PE"))).thenReturn(0);
        when(samWarningDataMapper.countCoursesByNameKeyword(eq(1L), isNull(), eq("体育"))).thenReturn(0);

        SamGraduationReview r = service.autoReview(1L);

        assertEquals("0", r.getIsEnglishQualified(), "属性标记命中1门不及格，英语不合格");
        assertEquals("1", r.getIsPeQualified());
        assertEquals("2", r.getReviewStatus());
        // 英语走属性，不应再走关键字
        verify(samWarningDataMapper, times(0)).countFailByCourseNameKeyword(eq(1L), isNull(), eq("英语"));
    }

    @Test
    @DisplayName("S2：属性未治理时英语降级为课程名关键字")
    void autoReview_englishFallbackKeyword() {
        ReflectionTestUtils.setField(service, "usePlanCredit", false);
        when(samWarningDataMapper.selectStudentEarnedCredits(eq(1L), isNull())).thenReturn(200.0);
        when(samWarningDataMapper.selectStudentRequiredCredits(eq(1L), isNull())).thenReturn(200.0);
        when(samWarningDataMapper.selectStudentFailCourseCount(eq(1L), isNull())).thenReturn(0);
        when(samWarningDataMapper.selectPlanIdByStudent(eq(1L))).thenReturn(null);
        // 英语：无属性标记但有名字含英语的课程且不及格
        when(samWarningDataMapper.countCoursesByCourseCategory(eq(1L), isNull(), eq("FOREIGN_LANGUAGE"))).thenReturn(0);
        when(samWarningDataMapper.countCoursesByNameKeyword(eq(1L), isNull(), eq("英语"))).thenReturn(3);
        when(samWarningDataMapper.countFailByCourseNameKeyword(eq(1L), isNull(), eq("英语"))).thenReturn(1);
        when(samWarningDataMapper.countCoursesByCourseCategory(eq(1L), isNull(), eq("PE"))).thenReturn(0);
        when(samWarningDataMapper.countCoursesByNameKeyword(eq(1L), isNull(), eq("体育"))).thenReturn(0);

        SamGraduationReview r = service.autoReview(1L);

        assertEquals("0", r.getIsEnglishQualified(), "降级关键字命中不及格，英语不合格");
        assertEquals("2", r.getReviewStatus());
    }

    @Test
    @DisplayName("S1：批量审核汇总通过/不通过计数")
    void batchAutoReview_counts() {
        ReflectionTestUtils.setField(service, "usePlanCredit", false);
        // 学生1 通过
        when(samWarningDataMapper.selectStudentEarnedCredits(eq(1L), isNull())).thenReturn(200.0);
        when(samWarningDataMapper.selectStudentRequiredCredits(eq(1L), isNull())).thenReturn(200.0);
        // 学生2 学分不达标（属性/关键字均无课程）
        when(samWarningDataMapper.selectStudentEarnedCredits(eq(2L), isNull())).thenReturn(50.0);
        when(samWarningDataMapper.selectStudentRequiredCredits(eq(2L), isNull())).thenReturn(200.0);
        when(samWarningDataMapper.selectStudentFailCourseCount(any(), isNull())).thenReturn(0);
        when(samWarningDataMapper.selectPlanIdByStudent(any())).thenReturn(null);
        when(samWarningDataMapper.countCoursesByCourseCategory(any(), isNull(), any())).thenReturn(0);
        when(samWarningDataMapper.countCoursesByNameKeyword(any(), isNull(), any())).thenReturn(0);

        List<Long> ids = Arrays.asList(1L, 2L);
        Map<String, Object> result = service.batchAutoReview(ids);

        assertEquals(2, result.get("total"));
        assertEquals(1, result.get("passed"));
        assertEquals(1, result.get("rejected"));
        verify(samGraduationReviewMapper, times(2)).insertSamGraduationReview(any());
    }

    @Test
    @DisplayName("S1：批量审核null列表安全返回空汇总")
    void batchAutoReview_nullSafe() {
        Map<String, Object> result = service.batchAutoReview(null);
        assertNotNull(result);
        assertEquals(0, result.get("total"));
    }

    @Test
    @DisplayName("S2：启用方案且方案有学分结构时，审核意见附分项达成")
    void autoReview_sectionBreakdownInOpinion() {
        ReflectionTestUtils.setField(service, "usePlanCredit", true);
        when(samWarningDataMapper.selectStudentEarnedCredits(eq(1L), isNull())).thenReturn(160.0);
        when(samWarningDataMapper.selectPlanIdByStudent(eq(1L))).thenReturn(9L);
        when(samWarningDataMapper.selectPlanRequiredCredits(eq(9L))).thenReturn(160.0);
        when(samWarningDataMapper.selectStudentFailCourseCount(eq(1L), isNull())).thenReturn(0);
        when(samWarningDataMapper.countCoursesByCourseCategory(eq(1L), isNull(), any())).thenReturn(0);
        when(samWarningDataMapper.countCoursesByNameKeyword(eq(1L), isNull(), any())).thenReturn(0);
        Map<String, Object> section = new HashMap<>();
        section.put("creditType", "GENERAL");
        section.put("creditTypeName", "通识教育");
        section.put("requiredCredit", 60.0);
        when(samWarningDataMapper.selectPlanCreditSections(eq(9L))).thenReturn(Arrays.asList(section));
        when(samWarningDataMapper.sumEarnedCreditByCourseCategory(eq(1L), isNull(), eq("GENERAL"))).thenReturn(60.0);

        SamGraduationReview r = service.autoReview(1L);

        assertEquals("1", r.getReviewStatus());
        assertTrue(r.getReviewOpinion().contains("通识教育:60.0/60.0✓"), "应附分项达成明细");
    }

    @Test
    @DisplayName("F2：按版审核—应修取快照总学分，学分达标且附快照分项定格比对")
    void autoReviewBySnapshot_passWithFrozenRequirement() {
        Map<String, Object> snap = new HashMap<>();
        snap.put("planId", 9L);
        snap.put("version", "V1");
        snap.put("totalCredit", 160.0);
        snap.put("creditStructureJson",
                "[{\"creditType\":\"GENERAL\",\"creditTypeName\":\"通识\",\"requiredCredit\":60.0,\"minCredit\":50.0}]");
        when(samWarningDataMapper.selectPlanSnapshotForReview(eq(99L))).thenReturn(snap);
        when(samWarningDataMapper.selectStudentEarnedCredits(eq(1L), isNull())).thenReturn(160.0);
        when(samWarningDataMapper.selectStudentFailCourseCount(eq(1L), isNull())).thenReturn(0);
        when(samWarningDataMapper.countCoursesByCourseCategory(eq(1L), isNull(), any())).thenReturn(0);
        when(samWarningDataMapper.countCoursesByNameKeyword(eq(1L), isNull(), any())).thenReturn(0);
        when(samWarningDataMapper.sumEarnedCreditByCourseCategory(eq(1L), isNull(), eq("GENERAL"))).thenReturn(60.0);

        SamGraduationReview r = service.autoReviewBySnapshot(1L, 99L);

        assertEquals("1", r.getReviewStatus());
        assertEquals("1", r.getIsCreditQualified());
        assertEquals(160.0, r.getRequiredCredits(), 0.001);
        assertTrue(r.getReviewOpinion().contains("版本快照(snapshotId=99, version=V1)"), "应标注快照来源");
        assertTrue(r.getReviewOpinion().contains("通识:60.0/60.0✓"), "应按快照定格分项比对");
        verify(samGraduationReviewMapper, times(1)).insertSamGraduationReview(any(SamGraduationReview.class));
    }

    @Test
    @DisplayName("F2：按版审核—总学分为空时回退汇总快照分项要求学分，学分不达标则不通过")
    void autoReviewBySnapshot_fallbackSumAndFail() {
        Map<String, Object> snap = new HashMap<>();
        snap.put("planId", 9L);
        snap.put("version", "V2");
        snap.put("totalCredit", null);
        snap.put("creditStructureJson",
                "[{\"creditType\":\"GENERAL\",\"creditTypeName\":\"通识\",\"requiredCredit\":100.0}]");
        when(samWarningDataMapper.selectPlanSnapshotForReview(eq(98L))).thenReturn(snap);
        when(samWarningDataMapper.selectStudentEarnedCredits(eq(1L), isNull())).thenReturn(80.0);
        when(samWarningDataMapper.selectStudentFailCourseCount(eq(1L), isNull())).thenReturn(0);
        when(samWarningDataMapper.countCoursesByCourseCategory(eq(1L), isNull(), any())).thenReturn(0);
        when(samWarningDataMapper.countCoursesByNameKeyword(eq(1L), isNull(), any())).thenReturn(0);
        when(samWarningDataMapper.sumEarnedCreditByCourseCategory(eq(1L), isNull(), eq("GENERAL"))).thenReturn(80.0);

        SamGraduationReview r = service.autoReviewBySnapshot(1L, 98L);

        assertEquals("2", r.getReviewStatus());
        assertEquals("0", r.getIsCreditQualified());
        assertEquals(100.0, r.getRequiredCredits(), 0.001, "总学分为空时应汇总分项要求学分");
        assertTrue(r.getReviewOpinion().contains("学分不达标(80.0/100.0)"), "应给出学分差距");
    }

    @Test
    @DisplayName("F2：按版审核—快照不存在应报错，不落库")
    void autoReviewBySnapshot_missingSnapshot() {
        when(samWarningDataMapper.selectPlanSnapshotForReview(eq(7L))).thenReturn(null);

        assertThrows(ServiceException.class, () -> service.autoReviewBySnapshot(1L, 7L));
        verify(samGraduationReviewMapper, times(0)).insertSamGraduationReview(any());
    }

    @Test
    @DisplayName("F2：按版复核联动—透传学生所属方案快照清单，无快照时返回空列表而非 null")
    void planSnapshotsForStudent_delegatesAndNullSafe() {
        Map<String, Object> row = new HashMap<>();
        row.put("snapshotId", 5L);
        row.put("version", "V1");
        when(samWarningDataMapper.selectSnapshotsByStudent(eq(1L))).thenReturn(Arrays.asList(row));
        assertEquals(1, service.planSnapshotsForStudent(1L).size());

        when(samWarningDataMapper.selectSnapshotsByStudent(eq(2L))).thenReturn(null);
        assertNotNull(service.planSnapshotsForStudent(2L));
        assertTrue(service.planSnapshotsForStudent(2L).isEmpty());
    }

    @Test
    @DisplayName("CRUD 委托：查询透传，新增/修改自动补时间戳")
    void crudDelegation_setsTimestamps() {
        SamGraduationReview q = new SamGraduationReview();
        when(samGraduationReviewMapper.selectSamGraduationReviewByReviewId(1L)).thenReturn(q);
        when(samGraduationReviewMapper.selectSamGraduationReviewList(q)).thenReturn(Arrays.asList(q));
        when(samGraduationReviewMapper.insertSamGraduationReview(q)).thenReturn(1);
        when(samGraduationReviewMapper.updateSamGraduationReview(q)).thenReturn(1);
        when(samGraduationReviewMapper.deleteSamGraduationReviewByReviewId(1L)).thenReturn(1);
        when(samGraduationReviewMapper.deleteSamGraduationReviewByReviewIds(any())).thenReturn(2);

        assertSame(q, service.selectSamGraduationReviewByReviewId(1L));
        assertEquals(1, service.selectSamGraduationReviewList(q).size());
        assertEquals(1, service.insertSamGraduationReview(q));
        assertNotNull(q.getCreateTime());
        assertEquals(1, service.updateSamGraduationReview(q));
        assertNotNull(q.getUpdateTime());
        assertEquals(1, service.deleteSamGraduationReviewByReviewId(1L));
        assertEquals(2, service.deleteSamGraduationReviewByReviewIds(new Long[] {1L, 2L}));
    }

    @Test
    @DisplayName("未通过汇总：空学分按0计，不及格与英语/体育未通过分项写入意见")
    void autoReview_nullCreditsAndFailureItemsInOpinion() {
        ReflectionTestUtils.setField(service, "usePlanCredit", false);
        when(samWarningDataMapper.selectStudentEarnedCredits(eq(1L), isNull())).thenReturn(null);
        when(samWarningDataMapper.selectStudentRequiredCredits(eq(1L), isNull())).thenReturn(null);
        when(samWarningDataMapper.selectStudentFailCourseCount(eq(1L), isNull())).thenReturn(2);
        when(samWarningDataMapper.selectPlanIdByStudent(eq(1L))).thenReturn(null);
        when(samWarningDataMapper.countCoursesByCourseCategory(eq(1L), isNull(), eq("FOREIGN_LANGUAGE"))).thenReturn(1);
        when(samWarningDataMapper.countFailByCourseCategory(eq(1L), isNull(), eq("FOREIGN_LANGUAGE"))).thenReturn(1);
        when(samWarningDataMapper.countCoursesByCourseCategory(eq(1L), isNull(), eq("PE"))).thenReturn(0);
        when(samWarningDataMapper.countCoursesByNameKeyword(eq(1L), isNull(), eq("体育"))).thenReturn(2);
        when(samWarningDataMapper.countFailByCourseNameKeyword(eq(1L), isNull(), eq("体育"))).thenReturn(1);

        SamGraduationReview r = service.autoReview(1L);

        assertEquals(0.0, r.getTotalCreditsEarned(), 0.001);
        assertEquals(0.0, r.getRequiredCredits(), 0.001);
        assertEquals("1", r.getIsCreditQualified(), "0/0 视为学分达标");
        assertEquals("0", r.getIsCourseQualified());
        assertEquals("0", r.getIsEnglishQualified());
        assertEquals("0", r.getIsPeQualified());
        assertEquals("2", r.getReviewStatus());
        assertTrue(r.getReviewOpinion().contains("有2门不及格课程"));
        assertTrue(r.getReviewOpinion().contains("英语课程未通过"));
        assertTrue(r.getReviewOpinion().contains("体育课程未通过"));
        verify(samGraduationReviewMapper, times(1)).insertSamGraduationReview(r);
    }

    @Test
    @DisplayName("方案口径降级：方案未配置应修学分时回退已修学分之和")
    void autoReview_planCreditFallbackWhenPlanUnconfigured() {
        ReflectionTestUtils.setField(service, "usePlanCredit", true);
        when(samWarningDataMapper.selectStudentEarnedCredits(eq(1L), isNull())).thenReturn(100.0);
        when(samWarningDataMapper.selectPlanIdByStudent(eq(1L))).thenReturn(9L);
        when(samWarningDataMapper.selectPlanRequiredCredits(eq(9L))).thenReturn(null);
        when(samWarningDataMapper.selectStudentRequiredCredits(eq(1L), isNull())).thenReturn(120.0);
        when(samWarningDataMapper.selectStudentFailCourseCount(eq(1L), isNull())).thenReturn(0);
        when(samWarningDataMapper.countCoursesByCourseCategory(eq(1L), isNull(), any())).thenReturn(0);
        when(samWarningDataMapper.countCoursesByNameKeyword(eq(1L), isNull(), any())).thenReturn(0);
        when(samWarningDataMapper.selectPlanCreditSections(eq(9L))).thenReturn(null);

        SamGraduationReview r = service.autoReview(1L);

        assertEquals("0", r.getIsCreditQualified());
        assertTrue(r.getReviewOpinion().contains("降级-已修学分之和(方案未配置应修学分)"));
    }

    @Test
    @DisplayName("方案口径降级：无匹配培养方案时回退已修学分之和")
    void autoReview_planCreditFallbackWhenNoPlan() {
        ReflectionTestUtils.setField(service, "usePlanCredit", true);
        when(samWarningDataMapper.selectStudentEarnedCredits(eq(1L), isNull())).thenReturn(100.0);
        when(samWarningDataMapper.selectStudentRequiredCredits(eq(1L), isNull())).thenReturn(100.0);
        when(samWarningDataMapper.selectStudentFailCourseCount(eq(1L), isNull())).thenReturn(0);
        when(samWarningDataMapper.selectPlanIdByStudent(eq(1L))).thenReturn(null);
        when(samWarningDataMapper.countCoursesByCourseCategory(eq(1L), isNull(), any())).thenReturn(0);
        when(samWarningDataMapper.countCoursesByNameKeyword(eq(1L), isNull(), any())).thenReturn(0);

        SamGraduationReview r = service.autoReview(1L);

        assertEquals("1", r.getReviewStatus());
        assertTrue(r.getReviewOpinion().contains("降级-已修学分之和(无匹配方案)"));
    }

    @Test
    @DisplayName("英语/体育降级：属性与关键字查询均为空时视为无该项要求")
    void autoReview_nullTaggedAndKeywordCountsTreatedAsZero() {
        ReflectionTestUtils.setField(service, "usePlanCredit", false);
        when(samWarningDataMapper.selectStudentEarnedCredits(eq(1L), isNull())).thenReturn(100.0);
        when(samWarningDataMapper.selectStudentRequiredCredits(eq(1L), isNull())).thenReturn(100.0);
        when(samWarningDataMapper.selectStudentFailCourseCount(eq(1L), isNull())).thenReturn(null);
        when(samWarningDataMapper.selectPlanIdByStudent(eq(1L))).thenReturn(null);
        when(samWarningDataMapper.countCoursesByCourseCategory(eq(1L), isNull(), any())).thenReturn(null);
        when(samWarningDataMapper.countCoursesByNameKeyword(eq(1L), isNull(), any())).thenReturn(null);

        SamGraduationReview r = service.autoReview(1L);

        assertEquals("1", r.getReviewStatus());
        assertEquals("1", r.getIsCourseQualified());
        assertEquals("1", r.getIsEnglishQualified());
        assertEquals("1", r.getIsPeQualified());
    }

    @Test
    @DisplayName("按版审核：快照未提供应修学分时判无法判定且不标注版本")
    void autoReviewBySnapshot_noCreditRequirement() {
        Map<String, Object> snap = new HashMap<>();
        snap.put("version", null);
        snap.put("totalCredit", null);
        snap.put("creditStructureJson", null);
        when(samWarningDataMapper.selectPlanSnapshotForReview(eq(95L))).thenReturn(snap);
        when(samWarningDataMapper.selectStudentEarnedCredits(eq(1L), isNull())).thenReturn(null);
        when(samWarningDataMapper.selectStudentFailCourseCount(eq(1L), isNull())).thenReturn(null);
        when(samWarningDataMapper.countCoursesByCourseCategory(eq(1L), isNull(), any())).thenReturn(null);
        when(samWarningDataMapper.countCoursesByNameKeyword(eq(1L), isNull(), any())).thenReturn(null);

        SamGraduationReview r = service.autoReviewBySnapshot(1L, 95L);

        assertEquals(0.0, r.getRequiredCredits(), 0.001);
        assertEquals("0", r.getIsCreditQualified());
        assertEquals("2", r.getReviewStatus());
        assertTrue(r.getReviewOpinion().contains("快照未提供应修学分"));
        assertTrue(r.getReviewOpinion().contains("snapshotId=95"));
        assertFalse(r.getReviewOpinion().contains("version="));
    }

    @Test
    @DisplayName("按版审核：非法学分结构 JSON 抛出业务异常")
    void autoReviewBySnapshot_invalidJsonThrows() {
        Map<String, Object> snap = new HashMap<>();
        snap.put("totalCredit", null);
        snap.put("creditStructureJson", "not-a-json");
        when(samWarningDataMapper.selectPlanSnapshotForReview(eq(96L))).thenReturn(snap);

        ServiceException e = assertThrows(ServiceException.class,
                () -> service.autoReviewBySnapshot(1L, 96L));
        assertTrue(e.getMessage().contains("学分结构 JSON 解析失败"));
        verify(samGraduationReviewMapper, times(0)).insertSamGraduationReview(any());
    }

    @Test
    @DisplayName("按版审核：分项不达标与课程未通过分项全部写入意见")
    void autoReviewBySnapshot_failureItemsAndSectionDefaults() {
        Map<String, Object> snap = new HashMap<>();
        snap.put("version", "V3");
        snap.put("totalCredit", 100.0);
        snap.put("creditStructureJson",
                "[{\"creditType\":\"GENERAL\",\"requiredCredit\":60.0},"
                        + "{\"creditType\":\"ELECTIVE\",\"creditTypeName\":\"选修\",\"requiredCredit\":20.0}]");
        when(samWarningDataMapper.selectPlanSnapshotForReview(eq(97L))).thenReturn(snap);
        when(samWarningDataMapper.selectStudentEarnedCredits(eq(1L), isNull())).thenReturn(50.0);
        when(samWarningDataMapper.selectStudentFailCourseCount(eq(1L), isNull())).thenReturn(3);
        when(samWarningDataMapper.countCoursesByCourseCategory(eq(1L), isNull(), eq("FOREIGN_LANGUAGE"))).thenReturn(1);
        when(samWarningDataMapper.countFailByCourseCategory(eq(1L), isNull(), eq("FOREIGN_LANGUAGE"))).thenReturn(2);
        when(samWarningDataMapper.countCoursesByCourseCategory(eq(1L), isNull(), eq("PE"))).thenReturn(0);
        when(samWarningDataMapper.countCoursesByNameKeyword(eq(1L), isNull(), eq("体育"))).thenReturn(1);
        when(samWarningDataMapper.countFailByCourseNameKeyword(eq(1L), isNull(), eq("体育"))).thenReturn(1);
        when(samWarningDataMapper.sumEarnedCreditByCourseCategory(eq(1L), isNull(), eq("GENERAL"))).thenReturn(null);
        when(samWarningDataMapper.sumEarnedCreditByCourseCategory(eq(1L), isNull(), eq("ELECTIVE"))).thenReturn(10.0);

        SamGraduationReview r = service.autoReviewBySnapshot(1L, 97L);

        assertEquals(100.0, r.getRequiredCredits(), 0.001);
        assertEquals("0", r.getIsCreditQualified());
        assertEquals("2", r.getReviewStatus());
        String opinion = r.getReviewOpinion();
        assertTrue(opinion.contains("学分不达标(50.0/100.0)"));
        assertTrue(opinion.contains("有3门不及格课程"));
        assertTrue(opinion.contains("英语课程未通过"));
        assertTrue(opinion.contains("体育课程未通过"));
        assertTrue(opinion.contains("分项(按版)：GENERAL:0.0/60.0✗ 选修:10.0/20.0✗"));
    }

    @Test
    @DisplayName("批量审核：跳过空ID，单个学生异常转 error 明细不影响其他学生")
    void batchAutoReview_skipsNullAndCapturesException() {
        ReflectionTestUtils.setField(service, "usePlanCredit", false);
        when(samWarningDataMapper.selectStudentEarnedCredits(eq(1L), isNull()))
                .thenThrow(new RuntimeException("db down"));
        when(samWarningDataMapper.selectStudentEarnedCredits(eq(2L), isNull())).thenReturn(100.0);
        when(samWarningDataMapper.selectStudentRequiredCredits(eq(2L), isNull())).thenReturn(100.0);
        when(samWarningDataMapper.selectStudentFailCourseCount(eq(2L), isNull())).thenReturn(0);
        when(samWarningDataMapper.selectPlanIdByStudent(eq(2L))).thenReturn(null);
        when(samWarningDataMapper.countCoursesByCourseCategory(eq(2L), isNull(), any())).thenReturn(0);
        when(samWarningDataMapper.countCoursesByNameKeyword(eq(2L), isNull(), any())).thenReturn(0);

        Map<String, Object> result = service.batchAutoReview(Arrays.asList(null, 1L, 2L));

        assertEquals(2, result.get("total"));
        assertEquals(1, result.get("passed"));
        assertEquals(1, result.get("rejected"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> details = (List<Map<String, Object>>) result.get("details");
        assertEquals(2, details.size());
        assertEquals("error", details.get(0).get("reviewStatus"));
        assertEquals("db down", details.get(0).get("reviewOpinion"));
        assertEquals("1", details.get(1).get("reviewStatus"));
    }

    @Test
    @DisplayName("毕业预审：全部合格时预计毕业，分项达标无差距")
    void preReview_allQualified() {
        when(samWarningDataMapper.selectStudentEarnedCredits(eq(1L), isNull())).thenReturn(160.0);
        when(samWarningDataMapper.selectStudentFailCourseCount(eq(1L), isNull())).thenReturn(0);
        when(samWarningDataMapper.selectPlanIdByStudent(eq(1L))).thenReturn(9L);
        when(samWarningDataMapper.selectPlanRequiredCredits(eq(9L))).thenReturn(160.0);
        when(samWarningDataMapper.countCoursesByCourseCategory(eq(1L), isNull(), eq("FOREIGN_LANGUAGE"))).thenReturn(1);
        when(samWarningDataMapper.countFailByCourseCategory(eq(1L), isNull(), eq("FOREIGN_LANGUAGE"))).thenReturn(0);
        when(samWarningDataMapper.countCoursesByCourseCategory(eq(1L), isNull(), eq("PE"))).thenReturn(1);
        when(samWarningDataMapper.countFailByCourseCategory(eq(1L), isNull(), eq("PE"))).thenReturn(0);
        Map<String, Object> sec = new HashMap<>();
        sec.put("creditType", "GENERAL");
        sec.put("creditTypeName", "通识");
        sec.put("requiredCredit", 60.0);
        when(samWarningDataMapper.selectPlanCreditSections(eq(9L))).thenReturn(Arrays.asList(sec));
        when(samWarningDataMapper.sumEarnedCreditByCourseCategory(eq(1L), isNull(), eq("GENERAL"))).thenReturn(70.0);

        Map<String, Object> result = service.preReview(1L);

        @SuppressWarnings("unchecked")
        Map<String, Object> summary = (Map<String, Object>) result.get("summary");
        assertEquals(0.0, summary.get("creditGap"));
        assertEquals(100.0, summary.get("creditPercent"));
        assertEquals("培养方案", summary.get("creditSource"));
        assertEquals(Boolean.TRUE, result.get("willGraduate"));
        assertTrue(String.valueOf(result.get("conclusion")).contains("预计满足毕业条件"));
        @SuppressWarnings("unchecked")
        List<String> gaps = (List<String>) result.get("gaps");
        assertTrue(gaps.isEmpty());
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) result.get("items");
        assertEquals(4, items.size());
        // 再次调用保持只读，不写审核表
        verify(samGraduationReviewMapper, times(0)).insertSamGraduationReview(any());
    }

    @Test
    @DisplayName("毕业预审：多项不达标时生成差距清单与分项差距")
    void preReview_gapsAndSectionUnqualified() {
        when(samWarningDataMapper.selectStudentEarnedCredits(eq(1L), isNull())).thenReturn(80.0);
        when(samWarningDataMapper.selectStudentFailCourseCount(eq(1L), isNull())).thenReturn(2);
        when(samWarningDataMapper.selectPlanIdByStudent(eq(1L))).thenReturn(9L);
        when(samWarningDataMapper.selectPlanRequiredCredits(eq(9L))).thenReturn(100.0);
        when(samWarningDataMapper.countCoursesByCourseCategory(eq(1L), isNull(), eq("FOREIGN_LANGUAGE"))).thenReturn(1);
        when(samWarningDataMapper.countFailByCourseCategory(eq(1L), isNull(), eq("FOREIGN_LANGUAGE"))).thenReturn(1);
        when(samWarningDataMapper.countCoursesByCourseCategory(eq(1L), isNull(), eq("PE"))).thenReturn(0);
        when(samWarningDataMapper.countCoursesByNameKeyword(eq(1L), isNull(), eq("体育"))).thenReturn(1);
        when(samWarningDataMapper.countFailByCourseNameKeyword(eq(1L), isNull(), eq("体育"))).thenReturn(1);
        Map<String, Object> sec = new HashMap<>();
        sec.put("creditType", "GENERAL");
        sec.put("requiredCredit", 60.0);
        Map<String, Object> zeroSec = new HashMap<>();
        zeroSec.put("creditType", "X");
        zeroSec.put("creditTypeName", "X类");
        zeroSec.put("requiredCredit", null);
        when(samWarningDataMapper.selectPlanCreditSections(eq(9L))).thenReturn(Arrays.asList(sec, zeroSec));
        when(samWarningDataMapper.sumEarnedCreditByCourseCategory(eq(1L), isNull(), eq("GENERAL"))).thenReturn(null);
        when(samWarningDataMapper.sumEarnedCreditByCourseCategory(eq(1L), isNull(), eq("X"))).thenReturn(null);

        Map<String, Object> result = service.preReview(1L);

        assertEquals(Boolean.FALSE, result.get("willGraduate"));
        assertTrue(String.valueOf(result.get("conclusion")).contains("暂不满足毕业条件"));
        @SuppressWarnings("unchecked")
        List<String> gaps = (List<String>) result.get("gaps");
        assertEquals(5, gaps.size());
        assertTrue(gaps.contains("总学分还差 20.0 学分"));
        assertTrue(gaps.contains("尚有 2 门不及格课程需重修/补考"));
        assertTrue(gaps.contains("英语类课程未全部通过"));
        assertTrue(gaps.contains("体育类课程未全部通过"));
        assertTrue(gaps.contains("GENERAL还差 60.0 学分"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> sections = (List<Map<String, Object>>) result.get("sections");
        assertEquals(2, sections.size());
        assertEquals("GENERAL", sections.get(0).get("creditTypeName"), "缺省名称回退为学分类型");
        assertEquals(Boolean.TRUE, sections.get(1).get("qualified"));
    }

    @Test
    @DisplayName("毕业预审：无培养方案且学分/不及格为空时安全兜底")
    void preReview_noPlanAndNullInputs() {
        when(samWarningDataMapper.selectStudentEarnedCredits(eq(1L), isNull())).thenReturn(null);
        when(samWarningDataMapper.selectStudentFailCourseCount(eq(1L), isNull())).thenReturn(null);
        when(samWarningDataMapper.selectPlanIdByStudent(eq(1L))).thenReturn(null);
        when(samWarningDataMapper.selectStudentRequiredCredits(eq(1L), isNull())).thenReturn(null);
        when(samWarningDataMapper.countCoursesByCourseCategory(eq(1L), isNull(), any())).thenReturn(null);
        when(samWarningDataMapper.countCoursesByNameKeyword(eq(1L), isNull(), any())).thenReturn(null);

        Map<String, Object> result = service.preReview(1L);

        @SuppressWarnings("unchecked")
        Map<String, Object> summary = (Map<String, Object>) result.get("summary");
        assertEquals(0.0, summary.get("earnedCredits"));
        assertEquals(0.0, summary.get("requiredCredits"));
        assertEquals(100.0, summary.get("creditPercent"), "应修为0时进度按100%兜底");
        assertEquals(0, summary.get("failCourseCount"));
        assertEquals("已修学分之和（无匹配培养方案）", summary.get("creditSource"));
        assertEquals(Boolean.TRUE, result.get("willGraduate"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> sections = (List<Map<String, Object>>) result.get("sections");
        assertTrue(sections.isEmpty());
    }

    @Test
    @DisplayName("毕业预审：方案应修未配置时回退，方案分项为空返回空分项")
    void preReview_planFallbackAndNullSections() {
        when(samWarningDataMapper.selectStudentEarnedCredits(eq(1L), isNull())).thenReturn(50.0);
        when(samWarningDataMapper.selectStudentFailCourseCount(eq(1L), isNull())).thenReturn(0);
        when(samWarningDataMapper.selectPlanIdByStudent(eq(1L))).thenReturn(9L);
        when(samWarningDataMapper.selectPlanRequiredCredits(eq(9L))).thenReturn(0.0);
        when(samWarningDataMapper.selectStudentRequiredCredits(eq(1L), isNull())).thenReturn(50.0);
        when(samWarningDataMapper.countCoursesByCourseCategory(eq(1L), isNull(), any())).thenReturn(null);
        when(samWarningDataMapper.countCoursesByNameKeyword(eq(1L), isNull(), any())).thenReturn(null);
        when(samWarningDataMapper.selectPlanCreditSections(eq(9L))).thenReturn(null);

        Map<String, Object> result = service.preReview(1L);

        @SuppressWarnings("unchecked")
        Map<String, Object> summary = (Map<String, Object>) result.get("summary");
        assertEquals("已修学分之和（方案未配置应修学分）", summary.get("creditSource"));
        assertEquals(Boolean.TRUE, result.get("willGraduate"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> sections = (List<Map<String, Object>>) result.get("sections");
        assertTrue(sections.isEmpty());
    }
}
