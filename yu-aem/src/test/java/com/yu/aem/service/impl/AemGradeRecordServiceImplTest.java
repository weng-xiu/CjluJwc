package com.yu.aem.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.aem.domain.AemGradeRecord;
import com.yu.aem.domain.AemGradeReview;
import com.yu.aem.domain.AemGpaAlgorithmConfig;
import com.yu.aem.mapper.AemGpaAlgorithmConfigMapper;
import com.yu.aem.mapper.AemGradeRecordMapper;
import com.yu.aem.mapper.AemGradeReviewMapper;
import com.yu.aem.service.impl.AemGradeWeightServiceImpl;
import com.yu.aem.strategy.ChinaStandardGpaStrategy;
import com.yu.aem.strategy.GpaStrategyFactory;
import com.yu.common.exception.ServiceException;
import com.yu.system.service.impl.DataChangeAuditServiceImpl;

/**
 * 成绩记录服务测试（G5 覆盖率爬坡 · V6.36 · yu-aem）。
 *
 * <p>成绩单是教务最核心的数据，锁定：① 录入口径（0-100 三列校验、默认未提交、已复核/已提交/已锁定不可直接改）；
 * ② 更新成功且旧值有差异才写字段级流水，影响 0 行不写；③ 删除级联清理复核子表；
 * ④ GPA 按「学分加权、跳过空分与零学分、无有效学分返回 0」计算，算法码为空回落默认配置、配置缺失回落 CN_STANDARD、
 * 算法不存在明确报错；⑤ 批量重算只处理有总分记录；⑥ 提交/审核/解锁空入参拒绝，审核通过锁 2、驳回置 3。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AemGradeRecordServiceImplTest
{
    private static final Long GRADE_ID = 400L;

    private static final Long STUDENT_ID = 500L;

    private static final Long SEMESTER_ID = 2L;

    @Mock
    private AemGradeRecordMapper aemGradeRecordMapper;

    @Mock
    private AemGradeReviewMapper aemGradeReviewMapper;

    @Mock
    private AemGpaAlgorithmConfigMapper aemGpaAlgorithmConfigMapper;

    @Mock
    private GpaStrategyFactory gpaStrategyFactory;

    @Mock
    private AemGradeWeightServiceImpl aemGradeWeightService;

    @Mock
    private DataChangeAuditServiceImpl dataChangeAuditService;

    @InjectMocks
    private AemGradeRecordServiceImpl service;

    @BeforeEach
    void setUp()
    {
        ReflectionTestUtils.setField(service, "entryEnabled", false);
        when(gpaStrategyFactory.getStrategy("CN_STANDARD")).thenReturn(new ChinaStandardGpaStrategy());
    }

    @Test
    @DisplayName("查询与详情：详情聚合复核记录，缺失返回 null")
    void queriesAndDetail()
    {
        AemGradeRecord record = record(90D, 3.0);
        when(aemGradeRecordMapper.selectAemGradeRecordByGradeId(GRADE_ID)).thenReturn(record);
        List<AemGradeReview> reviews = Collections.singletonList(new AemGradeReview());
        when(aemGradeReviewMapper.selectAemGradeReviewList(any())).thenReturn(reviews);
        when(aemGradeRecordMapper.selectAemGradeRecordList(any())).thenReturn(Collections.singletonList(record));
        when(aemGradeRecordMapper.selectAemGradeRecordListForPortal(any())).thenReturn(Collections.singletonList(record));

        assertSame(record, service.selectAemGradeRecordByGradeId(GRADE_ID));
        assertSame(reviews, service.selectAemGradeRecordDetail(GRADE_ID).getReviews());
        assertEquals(1, service.selectAemGradeRecordList(new AemGradeRecord()).size());
        assertEquals(1, service.selectAemGradeRecordListForPortal(new AemGradeRecord()).size());

        when(aemGradeRecordMapper.selectAemGradeRecordByGradeId(GRADE_ID)).thenReturn(null);
        assertNull(service.selectAemGradeRecordDetail(GRADE_ID));
    }

    @Nested
    @DisplayName("录入与修改")
    class InsertAndUpdate
    {
        @Test
        @DisplayName("三类分数越界分别拒绝")
        void rejectsOutOfRangeScores()
        {
            assertThrows(ServiceException.class, () -> service.insertAemGradeRecord(record(null, 1.0, 101D)));
            assertThrows(ServiceException.class, () -> service.insertAemGradeRecord(record(null, 100D, -1D)));
            assertThrows(ServiceException.class, () -> service.insertAemGradeRecord(record(-0.5, null, null)));
            verify(aemGradeRecordMapper, never()).insertAemGradeRecord(any());
        }

        @Test
        @DisplayName("新增默认未提交并写入创建时间")
        void insertsWithDefaults()
        {
            AemGradeRecord record = record(90D, 3.0);
            when(aemGradeRecordMapper.insertAemGradeRecord(any())).thenReturn(1);

            assertEquals(1, service.insertAemGradeRecord(record));

            assertEquals("0", record.getSubmitStatus());
            assertNotNull(record.getCreateTime());
        }

        @Test
        @DisplayName("已复核、已提交、已锁定的成绩不允许直接修改")
        void rejectsLockedRecords()
        {
            AemGradeRecord reviewed = record(90D, 3.0);
            reviewed.setIsReviewed("1");
            when(aemGradeRecordMapper.selectAemGradeRecordByGradeId(GRADE_ID)).thenReturn(reviewed);
            assertThrows(ServiceException.class, () -> service.updateAemGradeRecord(record(95D, 3.0)));

            for (String status : Arrays.asList("1", "2"))
            {
                AemGradeRecord locked = record(90D, 3.0);
                locked.setSubmitStatus(status);
                when(aemGradeRecordMapper.selectAemGradeRecordByGradeId(GRADE_ID)).thenReturn(locked);
                assertThrows(ServiceException.class, () -> service.updateAemGradeRecord(record(95D, 3.0)));
            }
        }

        @Test
        @DisplayName("修改成功且旧值有差异时写字段级流水")
        void updatesAndAuditsDiff()
        {
            AemGradeRecord existing = record(85D, 3.0);
            when(aemGradeRecordMapper.selectAemGradeRecordByGradeId(GRADE_ID)).thenReturn(existing);
            when(aemGradeRecordMapper.updateAemGradeRecord(any())).thenReturn(1);
            AemGradeRecord incoming = record(90D, 3.0);

            assertEquals(1, service.updateAemGradeRecord(incoming));

            assertNotNull(incoming.getUpdateTime());
            verify(dataChangeAuditService).recordDiff(eq("aem_grade_record"), eq("成绩记录"), eq(String.valueOf(GRADE_ID)), any());
        }

        @Test
        @DisplayName("更新影响 0 行时不写流水")
        void skipsAuditWhenNoRows()
        {
            when(aemGradeRecordMapper.selectAemGradeRecordByGradeId(GRADE_ID)).thenReturn(record(85D, 3.0));
            when(aemGradeRecordMapper.updateAemGradeRecord(any())).thenReturn(0);

            service.updateAemGradeRecord(record(90D, 3.0));

            verify(dataChangeAuditService, never()).recordDiff(anyString(), anyString(), anyString(), any());
        }

        @Test
        @DisplayName("删除级联清理复核子表")
        void deletesCascade()
        {
            when(aemGradeRecordMapper.deleteAemGradeRecordByGradeId(GRADE_ID)).thenReturn(1);
            when(aemGradeRecordMapper.deleteAemGradeRecordByGradeIds(any())).thenReturn(2);

            assertEquals(1, service.deleteAemGradeRecordByGradeId(GRADE_ID));
            assertEquals(2, service.deleteAemGradeRecordByGradeIds(new Long[] { GRADE_ID, 401L }));

            verify(aemGradeReviewMapper, org.mockito.Mockito.times(3)).deleteByGradeId(any());
        }
    }

    @Nested
    @DisplayName("GPA 计算")
    class Gpa
    {
        @Test
        @DisplayName("按学分加权，跳过空分与零学分，无有效学分返回 0")
        void calculatesWeightedGpa()
        {
            List<AemGradeRecord> records = new ArrayList<>();
            records.add(line(90D, 2.0));
            records.add(line(80D, 3.0));
            records.add(line(null, 3.0));
            records.add(line(70D, 0D));
            when(aemGradeRecordMapper.selectByStudentAndSemester(STUDENT_ID, SEMESTER_ID)).thenReturn(records);

            // 90→4.0×2、80→3.0×3，合计 17/5=3.40
            assertEquals(3.40, service.calculateStudentGpa(STUDENT_ID, SEMESTER_ID, "CN_STANDARD"));
        }

        @Test
        @DisplayName("无有效学分时返回 0")
        void returnsZeroWithoutCredits()
        {
            when(aemGradeRecordMapper.selectByStudentAndSemester(STUDENT_ID, SEMESTER_ID))
                    .thenReturn(new ArrayList<>());

            assertEquals(0.00, service.calculateStudentGpa(STUDENT_ID, SEMESTER_ID, "CN_STANDARD"));
        }

        @Test
        @DisplayName("算法码为空回落默认配置，配置缺失回落 CN_STANDARD")
        void fallsBackToDefaultAlgorithm()
        {
            when(aemGradeRecordMapper.selectByStudentAndSemester(STUDENT_ID, SEMESTER_ID))
                    .thenReturn(Collections.singletonList(line(90D, 1.0)));

            AemGpaAlgorithmConfig config = new AemGpaAlgorithmConfig();
            config.setAlgorithmCode("CN_STANDARD");
            when(aemGpaAlgorithmConfigMapper.selectDefaultAlgorithm()).thenReturn(config);
            assertEquals(4.00, service.calculateStudentGpa(STUDENT_ID, SEMESTER_ID, ""));

            when(aemGpaAlgorithmConfigMapper.selectDefaultAlgorithm()).thenReturn(null);
            assertEquals(4.00, service.calculateStudentGpa(STUDENT_ID, SEMESTER_ID, null));
        }

        @Test
        @DisplayName("算法不存在时明确报错")
        void rejectsUnknownAlgorithm()
        {
            when(gpaStrategyFactory.getStrategy("UNKNOWN")).thenReturn(null);

            ServiceException ex = assertThrows(ServiceException.class,
                    () -> service.calculateStudentGpa(STUDENT_ID, SEMESTER_ID, "UNKNOWN"));
            assertTrue(ex.getMessage().contains("GPA算法不存在"));
        }

        @Test
        @DisplayName("批量重算只处理有总分记录并回写绩点与等级")
        void recalculatesBatch()
        {
            AemGradeRecord scored = record(90D, 3.0);
            AemGradeRecord empty = record(null, 3.0);
            when(aemGradeRecordMapper.selectBySemester(SEMESTER_ID)).thenReturn(Arrays.asList(scored, empty));

            service.batchRecalculateGpa(SEMESTER_ID, "CN_STANDARD");

            ArgumentCaptor<List<AemGradeRecord>> captor = ArgumentCaptor.forClass(List.class);
            verify(aemGradeRecordMapper).updateGradePointBatch(captor.capture());
            assertEquals(4.0, captor.getValue().get(0).getGradePoint());
            assertEquals("优秀", captor.getValue().get(0).getGradeLevel());
            assertNull(captor.getValue().get(1).getGradePoint());
        }

        @Test
        @DisplayName("学期无成绩时批量重算直接返回")
        void skipsEmptyBatch()
        {
            when(aemGradeRecordMapper.selectBySemester(SEMESTER_ID)).thenReturn(null);

            service.batchRecalculateGpa(SEMESTER_ID, "CN_STANDARD");

            verify(aemGradeRecordMapper, never()).updateGradePointBatch(any());
        }
    }

    @Nested
    @DisplayName("提交/审核/解锁")
    class Workflow
    {
        @Test
        @DisplayName("空入参分别拒绝")
        void rejectsEmptyIds()
        {
            assertThrows(ServiceException.class, () -> service.submitGrade(new Long[0], "admin"));
            assertThrows(ServiceException.class, () -> service.auditGrade(null, true, "admin"));
            assertThrows(ServiceException.class, () -> service.unlockGrade(new Long[0], "admin"));
        }

        @Test
        @DisplayName("提交与解锁按批委托")
        void submitsAndUnlocks()
        {
            Long[] ids = { 1L, 2L };
            when(aemGradeRecordMapper.submitGradeBatch(any(), anyString(), any())).thenReturn(2);
            when(aemGradeRecordMapper.unlockGradeBatch(any(), anyString(), any())).thenReturn(2);

            assertEquals(2, service.submitGrade(ids, "admin"));
            assertEquals(2, service.unlockGrade(ids, "admin"));
        }

        @Test
        @DisplayName("审核通过锁 2、驳回置 3")
        void auditsWithTargetStatus()
        {
            Long[] ids = { 1L };
            when(aemGradeRecordMapper.auditGradeBatch(any(), anyString(), anyString(), any())).thenReturn(1);

            service.auditGrade(ids, true, "admin");
            service.auditGrade(ids, false, "admin");

            ArgumentCaptor<String> target = ArgumentCaptor.forClass(String.class);
            verify(aemGradeRecordMapper, org.mockito.Mockito.times(2))
                    .auditGradeBatch(any(), target.capture(), anyString(), any());
            assertEquals(Arrays.asList("2", "3"), target.getAllValues());
        }
    }

    private AemGradeRecord record(Double totalScore, Double credit)
    {
        return record(null, null, totalScore, credit);
    }

    private AemGradeRecord record(Double regularScore, Double examScore, Double totalScore)
    {
        return record(regularScore, examScore, totalScore, 3.0);
    }

    private AemGradeRecord record(Double regularScore, Double examScore, Double totalScore, Double credit)
    {
        AemGradeRecord record = new AemGradeRecord();
        record.setGradeId(GRADE_ID);
        record.setStudentId(STUDENT_ID);
        record.setSemesterId(SEMESTER_ID);
        record.setRegularScore(regularScore);
        record.setExamScore(examScore);
        record.setTotalScore(totalScore);
        record.setCredit(credit);
        return record;
    }

    private AemGradeRecord line(Double totalScore, Double credit)
    {
        AemGradeRecord record = new AemGradeRecord();
        record.setStudentId(STUDENT_ID);
        record.setTotalScore(totalScore);
        record.setCredit(credit);
        return record;
    }
}
