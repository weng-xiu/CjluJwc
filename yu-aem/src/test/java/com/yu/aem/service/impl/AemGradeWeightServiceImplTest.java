package com.yu.aem.service.impl;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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

import com.yu.aem.domain.AemGradeWeight;
import com.yu.aem.mapper.AemGradeWeightMapper;
import com.yu.common.exception.ServiceException;

/**
 * 成绩权重配置服务测试（G5 覆盖率爬坡 · V6.34 · yu-aem）。
 *
 * <p>权重决定总评成绩，配错等于改分，故锁定三条真实规则：① 平时+考试必须为 100（含 null、负数、超 100）；
 * ② 课程级/类别级/全局三类重复配置必须拦下，但「修改自己」不能误判为重复；
 * ③ resolveRatios 兼容 30/70 与 0.3/0.7 两种录入口径并归一化，无配置或合计非正时回落系统默认 30/70。
 * Mapper 全 Mock，不连库。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AemGradeWeightServiceImplTest
{
    @Mock
    private AemGradeWeightMapper aemGradeWeightMapper;

    @InjectMocks
    private AemGradeWeightServiceImpl service;

    @Test
    @DisplayName("单条查询与列表查询直接委托 Mapper")
    void delegatesQueries()
    {
        AemGradeWeight weight = weight(1L, 100L, null, 30D, 70D);
        List<AemGradeWeight> list = Collections.singletonList(weight);
        when(aemGradeWeightMapper.selectAemGradeWeightByWeightId(1L)).thenReturn(weight);
        when(aemGradeWeightMapper.selectAemGradeWeightList(any())).thenReturn(list);

        assertSame(weight, service.selectAemGradeWeightByWeightId(1L));
        assertSame(list, service.selectAemGradeWeightList(new AemGradeWeight()));
    }

    @Nested
    @DisplayName("保存校验")
    class Validation
    {
        @Test
        @DisplayName("占比合计为 100 时落库并写入创建时间")
        void insertsWhenRatiosSumToHundred()
        {
            AemGradeWeight weight = weight(null, 100L, null, 30D, 70D);
            when(aemGradeWeightMapper.selectAemGradeWeightList(any())).thenReturn(Collections.emptyList());
            when(aemGradeWeightMapper.insertAemGradeWeight(any())).thenReturn(1);

            assertEquals(1, service.insertAemGradeWeight(weight));

            ArgumentCaptor<AemGradeWeight> captor = ArgumentCaptor.forClass(AemGradeWeight.class);
            verify(aemGradeWeightMapper).insertAemGradeWeight(captor.capture());
            assertNotNull(captor.getValue().getCreateTime());
        }

        @Test
        @DisplayName("合计不等于 100、为 null、为负或超 100 一律拒绝")
        void rejectsInvalidRatios()
        {
            assertThrows(ServiceException.class, () -> service.insertAemGradeWeight(weight(null, 1L, null, 30D, 60D)));
            assertThrows(ServiceException.class, () -> service.insertAemGradeWeight(weight(null, 1L, null, null, 70D)));
            assertThrows(ServiceException.class, () -> service.insertAemGradeWeight(weight(null, 1L, null, -10D, 110D)));
            assertThrows(ServiceException.class, () -> service.insertAemGradeWeight(weight(null, 1L, null, 120D, -20D)));
            verify(aemGradeWeightMapper, never()).insertAemGradeWeight(any());
        }

        @Test
        @DisplayName("同课程已存在其他配置时拒绝新增")
        void rejectsDuplicateCourseConfig()
        {
            AemGradeWeight incoming = weight(null, 100L, null, 30D, 70D);
            AemGradeWeight exists = weight(9L, 100L, null, 40D, 60D);
            when(aemGradeWeightMapper.selectAemGradeWeightList(any())).thenReturn(Collections.singletonList(exists));

            ServiceException ex = assertThrows(ServiceException.class, () -> service.insertAemGradeWeight(incoming));
            assertTrue(ex.getMessage().contains("已存在"));
            verify(aemGradeWeightMapper, never()).insertAemGradeWeight(any());
        }

        @Test
        @DisplayName("同类别（课程为空）已存在配置时拒绝新增")
        void rejectsDuplicateCategoryConfig()
        {
            AemGradeWeight incoming = weight(null, null, "必修", 30D, 70D);
            AemGradeWeight exists = weight(9L, null, "必修", 40D, 60D);
            when(aemGradeWeightMapper.selectAemGradeWeightList(any())).thenReturn(Collections.singletonList(exists));

            assertThrows(ServiceException.class, () -> service.insertAemGradeWeight(incoming));
        }

        @Test
        @DisplayName("全局配置（课程与类别均空）重复时拒绝")
        void rejectsDuplicateGlobalConfig()
        {
            AemGradeWeight incoming = weight(null, null, null, 30D, 70D);
            AemGradeWeight exists = weight(9L, null, null, 40D, 60D);
            when(aemGradeWeightMapper.selectAemGradeWeightList(any())).thenReturn(Collections.singletonList(exists));

            assertThrows(ServiceException.class, () -> service.insertAemGradeWeight(incoming));
        }

        @Test
        @DisplayName("修改自己（相同 weightId）不判重复，并写入更新时间")
        void updatesSelfWithoutDuplicate()
        {
            AemGradeWeight incoming = weight(9L, 100L, null, 20D, 80D);
            AemGradeWeight exists = weight(9L, 100L, null, 30D, 70D);
            when(aemGradeWeightMapper.selectAemGradeWeightList(any())).thenReturn(Collections.singletonList(exists));
            when(aemGradeWeightMapper.updateAemGradeWeight(any())).thenReturn(1);

            assertEquals(1, service.updateAemGradeWeight(incoming));

            ArgumentCaptor<AemGradeWeight> captor = ArgumentCaptor.forClass(AemGradeWeight.class);
            verify(aemGradeWeightMapper).updateAemGradeWeight(captor.capture());
            assertNotNull(captor.getValue().getUpdateTime());
        }

        @Test
        @DisplayName("删除按 ID 数组委托 Mapper")
        void deletesByIds()
        {
            Long[] ids = { 1L, 2L };
            when(aemGradeWeightMapper.deleteAemGradeWeightByWeightIds(ids)).thenReturn(2);

            assertEquals(2, service.deleteAemGradeWeightByWeightIds(ids));
        }
    }

    @Nested
    @DisplayName("生效权重解析")
    class ResolveRatios
    {
        @Test
        @DisplayName("无课程上下文时返回系统默认 30/70")
        void returnsDefaultWithoutCourse()
        {
            assertArrayEquals(new double[] { 0.3, 0.7 }, service.resolveRatios(null));
            verify(aemGradeWeightMapper, never()).selectEffectiveWeightByCourseId(any());
        }

        @Test
        @DisplayName("30/70 口径归一化为 0.3/0.7")
        void normalizesPercentInput()
        {
            when(aemGradeWeightMapper.selectEffectiveWeightByCourseId(100L)).thenReturn(row(30D, 70D));

            assertArrayEquals(new double[] { 0.3, 0.7 }, service.resolveRatios(100L));
        }

        @Test
        @DisplayName("0.3/0.7 小数口径同样归一化")
        void normalizesDecimalInput()
        {
            when(aemGradeWeightMapper.selectEffectiveWeightByCourseId(100L)).thenReturn(row(0.3, 0.7));

            assertArrayEquals(new double[] { 0.3, 0.7 }, service.resolveRatios(100L));
        }

        @Test
        @DisplayName("无配置行或字段缺失时回落默认")
        void fallsBackWhenRowIncomplete()
        {
            when(aemGradeWeightMapper.selectEffectiveWeightByCourseId(100L)).thenReturn(null);
            assertArrayEquals(new double[] { 0.3, 0.7 }, service.resolveRatios(100L));

            Map<String, Object> partial = new HashMap<>();
            partial.put("regularRatio", 30D);
            when(aemGradeWeightMapper.selectEffectiveWeightByCourseId(101L)).thenReturn(partial);
            assertArrayEquals(new double[] { 0.3, 0.7 }, service.resolveRatios(101L));
        }

        @Test
        @DisplayName("占比合计非正时回落默认，避免除零")
        void fallsBackWhenSumNotPositive()
        {
            when(aemGradeWeightMapper.selectEffectiveWeightByCourseId(100L)).thenReturn(row(0D, 0D));

            assertArrayEquals(new double[] { 0.3, 0.7 }, service.resolveRatios(100L));
        }

        private Map<String, Object> row(double regular, double exam)
        {
            Map<String, Object> row = new HashMap<>();
            row.put("regularRatio", regular);
            row.put("examRatio", exam);
            return row;
        }
    }

    private AemGradeWeight weight(Long weightId, Long courseId, String category, Double regular, Double exam)
    {
        AemGradeWeight weight = new AemGradeWeight();
        weight.setWeightId(weightId);
        weight.setCourseId(courseId);
        weight.setCourseCategory(category);
        weight.setRegularRatio(regular);
        weight.setExamRatio(exam);
        return weight;
    }
}
