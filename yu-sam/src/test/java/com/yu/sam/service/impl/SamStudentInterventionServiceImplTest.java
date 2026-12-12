package com.yu.sam.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.sam.domain.SamStudentIntervention;
import com.yu.sam.mapper.SamStudentInterventionMapper;

/**
 * 学生干预闭环服务单元测试（G5 覆盖率爬坡 · V6.54）。
 *
 * <p>纯 Mockito 隔离干预 Mapper，覆盖列表/详情指标装配、效果预览、新增修改删除与空值兜底。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SamStudentInterventionServiceImplTest {

    private static final Long STUDENT_ID = 200L;
    private static final Long BASELINE_SEMESTER = 7L;
    private static final Long EFFECT_SEMESTER = 8L;

    @Mock
    private SamStudentInterventionMapper interventionMapper;

    @InjectMocks
    private SamStudentInterventionServiceImpl service;

    private SamStudentIntervention record(Long studentId, Long baseline, Long effect) {
        SamStudentIntervention record = new SamStudentIntervention();
        record.setInterventionId(1L);
        record.setStudentId(studentId);
        record.setBaselineSemesterId(baseline);
        record.setEffectSemesterId(effect);
        return record;
    }

    private Map<String, Object> metrics(Object gpa, Object passRate) {
        Map<String, Object> metrics = new HashMap<>();
        metrics.put("gpa", gpa);
        metrics.put("passRate", passRate);
        return metrics;
    }

    @Test
    @DisplayName("列表：null 原样返回；空学生跳过指标装配")
    void selectListBranches() {
        when(interventionMapper.selectInterventionList(any())).thenReturn(null);
        assertNull(service.selectInterventionList(new SamStudentIntervention()));

        SamStudentIntervention noStudent = record(null, BASELINE_SEMESTER, EFFECT_SEMESTER);
        when(interventionMapper.selectInterventionList(any()))
                .thenReturn(Collections.singletonList(noStudent));
        assertEquals(1, service.selectInterventionList(new SamStudentIntervention()).size());
        assertNull(noStudent.getBaselineGpa());
    }

    @Test
    @DisplayName("列表：按基线/效果学期装配 GPA、及格率与差值")
    void selectListEnrich() {
        SamStudentIntervention record = record(STUDENT_ID, BASELINE_SEMESTER, EFFECT_SEMESTER);
        when(interventionMapper.selectInterventionList(any()))
                .thenReturn(Collections.singletonList(record));
        when(interventionMapper.selectSemesterMetrics(STUDENT_ID, BASELINE_SEMESTER))
                .thenReturn(metrics(2.0, 0.5));
        when(interventionMapper.selectSemesterMetrics(STUDENT_ID, EFFECT_SEMESTER))
                .thenReturn(metrics("3.33", "0.75"));

        service.selectInterventionList(new SamStudentIntervention());

        assertEquals(2.0, record.getBaselineGpa());
        assertEquals(3.33, record.getEffectGpa());
        assertEquals(0.5, record.getBaselinePassRate());
        assertEquals(0.75, record.getEffectPassRate());
        assertEquals(1.33, record.getGpaDelta());
        assertEquals(0.25, record.getPassRateDelta());
    }

    @Test
    @DisplayName("列表：仅配置单侧学期时另一侧指标为空、差值为空")
    void selectListSingleSemester() {
        SamStudentIntervention record = record(STUDENT_ID, null, EFFECT_SEMESTER);
        when(interventionMapper.selectInterventionList(any()))
                .thenReturn(Collections.singletonList(record));
        when(interventionMapper.selectSemesterMetrics(STUDENT_ID, EFFECT_SEMESTER))
                .thenReturn(metrics(3.0, 0.8));

        service.selectInterventionList(new SamStudentIntervention());

        assertNull(record.getBaselineGpa());
        assertEquals(3.0, record.getEffectGpa());
        assertNull(record.getGpaDelta());
        assertNull(record.getPassRateDelta());
    }

    @Test
    @DisplayName("详情：null 记录安全返回；正常记录装配指标")
    void selectById() {
        when(interventionMapper.selectInterventionById(1L)).thenReturn(null);
        assertNull(service.selectInterventionById(1L));

        SamStudentIntervention record = record(STUDENT_ID, BASELINE_SEMESTER, EFFECT_SEMESTER);
        when(interventionMapper.selectInterventionById(1L)).thenReturn(record);
        when(interventionMapper.selectSemesterMetrics(STUDENT_ID, BASELINE_SEMESTER))
                .thenReturn(metrics(2.0, 0.5));
        when(interventionMapper.selectSemesterMetrics(STUDENT_ID, EFFECT_SEMESTER))
                .thenReturn(metrics(2.5, 0.6));

        service.selectInterventionById(1L);

        assertEquals(0.5, record.getGpaDelta());
        assertEquals(0.1, record.getPassRateDelta());
    }

    @Test
    @DisplayName("新增/修改/删除：补齐时间戳并直通 Mapper")
    void crud() {
        when(interventionMapper.insertIntervention(any())).thenReturn(1);
        when(interventionMapper.updateIntervention(any())).thenReturn(1);
        when(interventionMapper.deleteInterventionByIds(any())).thenReturn(2);

        SamStudentIntervention insert = new SamStudentIntervention();
        assertEquals(1, service.insertIntervention(insert));
        assertNotNull(insert.getCreateTime());

        SamStudentIntervention update = new SamStudentIntervention();
        assertEquals(1, service.updateIntervention(update));
        assertNotNull(update.getUpdateTime());

        assertEquals(2, service.deleteInterventionByIds(new Long[] { 1L, 2L }));
        verify(interventionMapper).deleteInterventionByIds(any());
    }

    @Test
    @DisplayName("效果预览：学生 ID 为空直接返回不可用")
    void previewWithoutStudent() {
        Map<String, Object> result = service.previewEffect(null, BASELINE_SEMESTER, EFFECT_SEMESTER);

        assertFalse((Boolean) result.get("available"));
        assertNotNull(result.get("note"));
        assertNull(result.get("baseline"));
        assertNull(result.get("effect"));
    }

    @Test
    @DisplayName("效果预览：双学期指标齐备时计算差值")
    void previewWithBothSemesters() {
        when(interventionMapper.selectSemesterMetrics(STUDENT_ID, BASELINE_SEMESTER))
                .thenReturn(metrics(2.0, 0.5));
        when(interventionMapper.selectSemesterMetrics(STUDENT_ID, EFFECT_SEMESTER))
                .thenReturn(metrics(3.33, 0.75));

        Map<String, Object> result = service.previewEffect(STUDENT_ID, BASELINE_SEMESTER, EFFECT_SEMESTER);

        assertTrue((Boolean) result.get("available"));
        assertEquals(1.33, result.get("gpaDelta"));
        assertEquals(0.25, result.get("passRateDelta"));
        assertNotNull(result.get("baseline"));
        assertNotNull(result.get("effect"));
    }

    @Test
    @DisplayName("效果预览：未选学期时对应侧为空且差值不可算")
    void previewWithMissingSemester() {
        when(interventionMapper.selectSemesterMetrics(STUDENT_ID, EFFECT_SEMESTER))
                .thenReturn(metrics(3.0, 0.8));

        Map<String, Object> result = service.previewEffect(STUDENT_ID, null, EFFECT_SEMESTER);

        assertTrue((Boolean) result.get("available"));
        assertNull(result.get("baseline"));
        assertNull(result.get("gpaDelta"));
        assertNull(result.get("passRateDelta"));
    }

    @Test
    @DisplayName("效果预览：两学期均未选或指标为空时不可用")
    void previewUnavailable() {
        Map<String, Object> result = service.previewEffect(STUDENT_ID, null, null);
        assertFalse((Boolean) result.get("available"));

        when(interventionMapper.selectSemesterMetrics(STUDENT_ID, BASELINE_SEMESTER)).thenReturn(null);
        when(interventionMapper.selectSemesterMetrics(STUDENT_ID, EFFECT_SEMESTER)).thenReturn(null);
        assertFalse((Boolean) service.previewEffect(STUDENT_ID, BASELINE_SEMESTER, EFFECT_SEMESTER).get("available"));
    }

    @Test
    @DisplayName("指标解析：数字/字符串均可转 Double，缺字段返回空")
    void metricsParsingAndRounding() {
        SamStudentIntervention record = record(STUDENT_ID, BASELINE_SEMESTER, EFFECT_SEMESTER);
        when(interventionMapper.selectInterventionList(any()))
                .thenReturn(Arrays.asList(record));
        Map<String, Object> baseline = new HashMap<>();
        baseline.put("gpa", 2.0);
        Map<String, Object> effect = new HashMap<>();
        effect.put("gpa", "3.333");
        when(interventionMapper.selectSemesterMetrics(STUDENT_ID, BASELINE_SEMESTER)).thenReturn(baseline);
        when(interventionMapper.selectSemesterMetrics(STUDENT_ID, EFFECT_SEMESTER)).thenReturn(effect);

        service.selectInterventionList(new SamStudentIntervention());

        assertEquals(3.333, record.getEffectGpa());
        assertEquals(1.33, record.getGpaDelta());
        assertNull(record.getBaselinePassRate());
        assertNull(record.getPassRateDelta());
    }
}
