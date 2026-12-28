package com.yu.sam.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Date;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.sam.domain.SamDegreeConfig;
import com.yu.sam.domain.SamDegreeReview;
import com.yu.sam.domain.SamThesis;
import com.yu.sam.mapper.SamDegreeReviewMapper;
import com.yu.sam.mapper.SamThesisMapper;
import com.yu.sam.mapper.SamWarningDataMapper;
import com.yu.sam.service.impl.SamDegreeConfigServiceImpl;

/**
 * 学位资格审核单元测试（S3：审核条件全部来自后台可配置的学位授予条件配置）。
 */
@ExtendWith(MockitoExtension.class)
class SamDegreeReviewServiceImplTest {

    @Mock
    private SamDegreeReviewMapper samDegreeReviewMapper;

    @Mock
    private SamWarningDataMapper samWarningDataMapper;

    @Mock
    private SamThesisMapper samThesisMapper;

    @Mock
    private SamDegreeConfigServiceImpl samDegreeConfigService;

    @InjectMocks
    private SamDegreeReviewServiceImpl service;

    /** 构造生效配置：GPA 阈值可指定，学位课程/外语/论文分项均要求且数据可满足。 */
    private SamDegreeConfig config(double gpaThreshold) {
        SamDegreeConfig cfg = new SamDegreeConfig();
        cfg.setConfigName("测试配置");
        cfg.setGpaThreshold(gpaThreshold);
        cfg.setRequireDegreeCourse("1");
        cfg.setRequireForeignLanguage("1");
        cfg.setRequireThesis("1");
        cfg.setRequireAchievement("0");
        return cfg;
    }

    /** 构造已归档且判定合格的论文记录，满足 requireThesis=1 的分项校验。 */
    private SamThesis qualifiedArchivedThesis() {
        SamThesis thesis = new SamThesis();
        thesis.setTopicName("测试论文");
        thesis.setTotalScore(85.0);
        thesis.setIsQualified("1");
        thesis.setArchiveTime(new Date());
        return thesis;
    }

    @Test
    @DisplayName("S3：GPA达标且各分项满足配置要求应审核通过")
    void autoReview_pass() {
        when(samDegreeConfigService.resolveEffective()).thenReturn(config(2.0));
        when(samWarningDataMapper.selectStudentGpa(eq(1L), isNull())).thenReturn(3.2);
        when(samWarningDataMapper.countDegreeCourseFail(eq(1L), isNull())).thenReturn(0);
        when(samWarningDataMapper.countFailByCourseNameKeyword(eq(1L), isNull(), eq("英语"))).thenReturn(0);
        when(samThesisMapper.selectLatestByStudentId(eq(1L))).thenReturn(qualifiedArchivedThesis());

        SamDegreeReview r = service.autoReview(1L);

        assertEquals("1", r.getReviewStatus());
        assertEquals("1", r.getIsGpaQualified());
        assertEquals("1", r.getIsDegreeCourseQualified());
        assertEquals("1", r.getIsThesisQualified());
        verify(samDegreeReviewMapper, times(1)).insertSamDegreeReview(any());
    }

    @Test
    @DisplayName("S3：GPA低于配置阈值应判定不通过且意见体现阈值")
    void autoReview_gpaBelowConfigurableThreshold() {
        when(samDegreeConfigService.resolveEffective()).thenReturn(config(2.5));
        when(samWarningDataMapper.selectStudentGpa(eq(1L), isNull())).thenReturn(2.2);
        when(samWarningDataMapper.countDegreeCourseFail(eq(1L), isNull())).thenReturn(0);
        when(samWarningDataMapper.countFailByCourseNameKeyword(eq(1L), isNull(), eq("英语"))).thenReturn(0);
        when(samThesisMapper.selectLatestByStudentId(eq(1L))).thenReturn(qualifiedArchivedThesis());

        SamDegreeReview r = service.autoReview(1L);

        assertEquals("0", r.getIsGpaQualified(), "2.2 < 阈值2.5 应不合格");
        assertEquals("2", r.getReviewStatus());
        assertTrue(r.getReviewOpinion().contains("2.5"), "意见应体现配置阈值");
    }

    @Test
    @DisplayName("S3：要求论文但无已归档合格论文应不通过并给出原因")
    void autoReview_thesisMissingRejects() {
        when(samDegreeConfigService.resolveEffective()).thenReturn(config(2.0));
        when(samWarningDataMapper.selectStudentGpa(eq(1L), isNull())).thenReturn(3.5);
        when(samWarningDataMapper.countDegreeCourseFail(eq(1L), isNull())).thenReturn(0);
        when(samWarningDataMapper.countFailByCourseNameKeyword(eq(1L), isNull(), eq("英语"))).thenReturn(0);
        when(samThesisMapper.selectLatestByStudentId(eq(1L))).thenReturn(null);

        SamDegreeReview r = service.autoReview(1L);

        assertEquals("0", r.getIsThesisQualified());
        assertEquals("2", r.getReviewStatus());
        assertTrue(r.getReviewOpinion().contains("无毕业论文"), "意见应说明缺少论文档案");
    }

    @Test
    @DisplayName("S3：预审试算不落库")
    void simulateReview_doesNotPersist() {
        when(samDegreeConfigService.resolveEffective()).thenReturn(config(2.0));
        when(samWarningDataMapper.selectStudentGpa(eq(1L), isNull())).thenReturn(3.0);
        when(samWarningDataMapper.countDegreeCourseFail(eq(1L), isNull())).thenReturn(0);
        when(samWarningDataMapper.countFailByCourseNameKeyword(eq(1L), isNull(), eq("英语"))).thenReturn(0);
        when(samThesisMapper.selectLatestByStudentId(eq(1L))).thenReturn(qualifiedArchivedThesis());

        SamDegreeReview r = service.simulateReview(1L);

        assertEquals("1", r.getReviewStatus());
        verify(samDegreeReviewMapper, times(0)).insertSamDegreeReview(any());
    }

    @Test
    @DisplayName("S3：批量审核汇总通过/不通过计数")
    void batchAutoReview_counts() {
        when(samDegreeConfigService.resolveEffective()).thenReturn(config(2.0));
        when(samWarningDataMapper.selectStudentGpa(eq(1L), isNull())).thenReturn(3.0);
        when(samWarningDataMapper.selectStudentGpa(eq(2L), isNull())).thenReturn(1.0);
        when(samWarningDataMapper.countDegreeCourseFail(any(), isNull())).thenReturn(0);
        when(samWarningDataMapper.countFailByCourseNameKeyword(any(), isNull(), eq("英语"))).thenReturn(0);
        when(samThesisMapper.selectLatestByStudentId(any())).thenReturn(qualifiedArchivedThesis());

        Map<String, Object> result = service.batchAutoReview(Arrays.asList(1L, 2L));

        assertEquals(2, result.get("total"));
        assertEquals(1, result.get("passed"));
        assertEquals(1, result.get("rejected"));
        verify(samDegreeReviewMapper, times(2)).insertSamDegreeReview(any());
    }

    @Test
    @DisplayName("CRUD 委托：查询透传，新增/修改自动补时间戳")
    void crudDelegation_setsTimestamps() {
        SamDegreeReview q = new SamDegreeReview();
        when(samDegreeReviewMapper.selectSamDegreeReviewByReviewId(1L)).thenReturn(q);
        when(samDegreeReviewMapper.selectSamDegreeReviewList(q)).thenReturn(Arrays.asList(q));
        when(samDegreeReviewMapper.insertSamDegreeReview(q)).thenReturn(1);
        when(samDegreeReviewMapper.updateSamDegreeReview(q)).thenReturn(1);
        when(samDegreeReviewMapper.deleteSamDegreeReviewByReviewId(1L)).thenReturn(1);
        when(samDegreeReviewMapper.deleteSamDegreeReviewByReviewIds(any())).thenReturn(2);

        assertTrue(service.selectSamDegreeReviewByReviewId(1L) == q);
        assertEquals(1, service.selectSamDegreeReviewList(q).size());
        assertEquals(1, service.insertSamDegreeReview(q));
        assertTrue(q.getCreateTime() != null);
        assertEquals(1, service.updateSamDegreeReview(q));
        assertTrue(q.getUpdateTime() != null);
        assertEquals(1, service.deleteSamDegreeReviewByReviewId(1L));
        assertEquals(2, service.deleteSamDegreeReviewByReviewIds(new Long[] {1L, 2L}));
    }

    @Test
    @DisplayName("S3：GPA为空且论文未归档时按未达标处理并给出具体原因")
    void autoReview_gpaNullAndThesisUnarchived() {
        SamDegreeConfig cfg = config(2.0);
        cfg.setRequireDegreeCourse("0");
        cfg.setRequireForeignLanguage("0");
        SamThesis thesis = new SamThesis();
        thesis.setTopicName("毕业论文A");
        when(samDegreeConfigService.resolveEffective()).thenReturn(cfg);
        when(samWarningDataMapper.selectStudentGpa(eq(1L), isNull())).thenReturn(null);
        when(samThesisMapper.selectLatestByStudentId(eq(1L))).thenReturn(thesis);

        SamDegreeReview r = service.autoReview(1L);

        assertEquals(0.0, r.getGpa(), 0.001);
        assertEquals("0", r.getIsGpaQualified());
        assertEquals("1", r.getIsDegreeCourseQualified(), "未要求学位课程时视为合格");
        assertEquals("0", r.getIsThesisQualified());
        assertEquals("2", r.getReviewStatus());
        assertTrue(r.getReviewOpinion().contains("GPA=无，未达到2.0要求"));
        assertTrue(r.getReviewOpinion().contains("尚未完成成绩归档"));
    }

    @Test
    @DisplayName("S3：学位课程/外语/论文/学术成果全部分项不通过均写入意见")
    void autoReview_allFailureItemsInOpinion() {
        SamDegreeConfig cfg = config(2.0);
        cfg.setRequireAchievement("1");
        SamThesis thesis = new SamThesis();
        thesis.setTopicName("论文B");
        thesis.setArchiveTime(new Date());
        thesis.setIsQualified("0");
        thesis.setTotalScore(45.0);
        when(samDegreeConfigService.resolveEffective()).thenReturn(cfg);
        when(samWarningDataMapper.selectStudentGpa(eq(1L), isNull())).thenReturn(3.0);
        when(samWarningDataMapper.countDegreeCourseFail(eq(1L), isNull())).thenReturn(2);
        when(samWarningDataMapper.countFailByCourseNameKeyword(eq(1L), isNull(), eq("英语"))).thenReturn(3);
        when(samThesisMapper.selectLatestByStudentId(eq(1L))).thenReturn(thesis);

        SamDegreeReview r = service.autoReview(1L);

        assertEquals("2", r.getReviewStatus());
        String opinion = r.getReviewOpinion();
        assertTrue(opinion.contains("有2门学位课程（必修）未通过"));
        assertTrue(opinion.contains("有3门外语课程未通过"));
        assertTrue(opinion.contains("论文《论文B》总评 45.0 分，结论不合格"));
        assertTrue(opinion.contains("要求学术成果但暂无数据源，需人工确认"));
    }

    @Test
    @DisplayName("S3：不要求论文时无论论文档案如何均视为合格")
    void autoReview_thesisNotRequiredSkipsCheck() {
        SamDegreeConfig cfg = config(2.0);
        cfg.setRequireThesis("0");
        when(samDegreeConfigService.resolveEffective()).thenReturn(cfg);
        when(samWarningDataMapper.selectStudentGpa(eq(1L), isNull())).thenReturn(3.0);
        when(samWarningDataMapper.countDegreeCourseFail(eq(1L), isNull())).thenReturn(0);
        when(samWarningDataMapper.countFailByCourseNameKeyword(eq(1L), isNull(), eq("英语"))).thenReturn(0);
        when(samThesisMapper.selectLatestByStudentId(eq(1L))).thenReturn(null);

        SamDegreeReview r = service.autoReview(1L);

        assertEquals("1", r.getReviewStatus());
        assertEquals("1", r.getIsThesisQualified());
    }

    @Test
    @DisplayName("批量审核：空列表安全返回零汇总")
    void batchAutoReview_nullSafe() {
        Map<String, Object> result = service.batchAutoReview(null);
        assertEquals(0, result.get("total"));
        assertTrue(((java.util.List<?>) result.get("details")).isEmpty());
        verify(samDegreeReviewMapper, times(0)).insertSamDegreeReview(any());
    }

    @Test
    @DisplayName("批量审核：跳过空ID，单个学生异常写入 error 明细")
    void batchAutoReview_skipsNullAndCapturesException() {
        when(samDegreeConfigService.resolveEffective())
                .thenThrow(new RuntimeException("config error"))
                .thenReturn(config(2.0));
        when(samWarningDataMapper.selectStudentGpa(eq(2L), isNull())).thenReturn(3.0);
        when(samWarningDataMapper.countDegreeCourseFail(eq(2L), isNull())).thenReturn(0);
        when(samWarningDataMapper.countFailByCourseNameKeyword(eq(2L), isNull(), eq("英语"))).thenReturn(0);
        when(samThesisMapper.selectLatestByStudentId(eq(2L))).thenReturn(qualifiedArchivedThesis());

        Map<String, Object> result = service.batchAutoReview(Arrays.asList(null, 1L, 2L));

        assertEquals(2, result.get("total"));
        assertEquals(1, result.get("passed"));
        assertEquals(1, result.get("rejected"));
        @SuppressWarnings("unchecked")
        java.util.List<Map<String, Object>> details = (java.util.List<Map<String, Object>>) result.get("details");
        assertEquals(2, details.size());
        assertEquals("error", details.get(0).get("reviewStatus"));
        assertEquals("config error", details.get(0).get("reviewOpinion"));
        assertEquals("1", details.get(1).get("reviewStatus"));
    }
}
