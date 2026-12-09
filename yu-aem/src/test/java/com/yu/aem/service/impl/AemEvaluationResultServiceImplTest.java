package com.yu.aem.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.aem.domain.AemEvaluationResult;
import com.yu.aem.mapper.AemEvaluationResultMapper;

/**
 * 评教结果服务测试（G5 覆盖率爬坡 · V6.36 · yu-aem）。
 *
 * <p>锁定聚合口径：① 只统计 status='0'（有效）评教记录；② 无数据时返回 totalCount=0 与提示；
 * ③ 总分为空的记录不计入 validCount，也不参与平均/最高/最低；④ 平均分四舍五入保留 2 位；⑤ 无有效分数时不输出 maxScore/minScore。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AemEvaluationResultServiceImplTest
{
    @Mock
    private AemEvaluationResultMapper aemEvaluationResultMapper;

    @InjectMocks
    private AemEvaluationResultServiceImpl service;

    @Test
    @DisplayName("基础 CRUD 委托 Mapper，新增/修改写入时间戳")
    void delegatesCrud()
    {
        AemEvaluationResult result = new AemEvaluationResult();
        when(aemEvaluationResultMapper.selectAemEvaluationResultByResultId(1L)).thenReturn(result);
        when(aemEvaluationResultMapper.selectAemEvaluationResultList(any())).thenReturn(Collections.singletonList(result));
        when(aemEvaluationResultMapper.insertAemEvaluationResult(any())).thenReturn(1);
        when(aemEvaluationResultMapper.updateAemEvaluationResult(any())).thenReturn(1);
        when(aemEvaluationResultMapper.deleteAemEvaluationResultByResultId(1L)).thenReturn(1);
        when(aemEvaluationResultMapper.deleteAemEvaluationResultByResultIds(any())).thenReturn(2);

        assertSame(result, service.selectAemEvaluationResultByResultId(1L));
        assertEquals(1, service.selectAemEvaluationResultList(new AemEvaluationResult()).size());
        assertEquals(1, service.insertAemEvaluationResult(result));
        assertEquals(1, service.updateAemEvaluationResult(result));
        assertEquals(1, service.deleteAemEvaluationResultByResultId(1L));
        assertEquals(2, service.deleteAemEvaluationResultByResultIds(new Long[] { 1L, 2L }));
        assertNotNull(result.getCreateTime());
        assertNotNull(result.getUpdateTime());
    }

    @Test
    @DisplayName("无评教数据时返回零计数与提示")
    void aggregatesWithoutData()
    {
        when(aemEvaluationResultMapper.selectAemEvaluationResultList(any())).thenReturn(null);

        Map<String, Object> result = service.aggregateByTeacher(8L, 3L);

        assertEquals(0, result.get("totalCount"));
        assertEquals("无评教数据", result.get("message"));

        when(aemEvaluationResultMapper.selectAemEvaluationResultList(any())).thenReturn(new ArrayList<>());
        assertEquals(0, service.aggregateByTeacher(8L, 3L).get("totalCount"));
    }

    @Test
    @DisplayName("聚合仅统计有效状态，空分记录不计入均分与极值")
    void aggregatesScores()
    {
        List<AemEvaluationResult> rows = Arrays.asList(
                score(90.0), score(85.0), score(80.0), score(null));
        when(aemEvaluationResultMapper.selectAemEvaluationResultList(any())).thenReturn(rows);

        Map<String, Object> result = service.aggregateByTeacher(8L, 3L);

        ArgumentCaptor<AemEvaluationResult> query = ArgumentCaptor.forClass(AemEvaluationResult.class);
        verify(aemEvaluationResultMapper).selectAemEvaluationResultList(query.capture());
        assertEquals("0", query.getValue().getStatus());
        assertEquals(8L, query.getValue().getTeacherId());
        assertEquals(3L, query.getValue().getCourseId());

        assertEquals(4, result.get("totalCount"));
        assertEquals(3, result.get("validCount"));
        assertEquals(85.0, result.get("avgScore"));
        assertEquals(90.0, result.get("maxScore"));
        assertEquals(80.0, result.get("minScore"));
        assertTrue(String.valueOf(result.get("message")).contains("共4条"));
    }

    @Test
    @DisplayName("全部记录无总分时均分为 0 且不输出极值")
    void aggregatesWithoutValidScores()
    {
        when(aemEvaluationResultMapper.selectAemEvaluationResultList(any()))
                .thenReturn(Arrays.asList(score(null), score(null)));

        Map<String, Object> result = service.aggregateByTeacher(8L, 3L);

        assertEquals(2, result.get("totalCount"));
        assertEquals(0, result.get("validCount"));
        assertEquals(0.0, result.get("avgScore"));
        assertFalse(result.containsKey("maxScore"));
        assertFalse(result.containsKey("minScore"));
    }

    @Test
    @DisplayName("平均分四舍五入保留两位小数")
    void roundsAverage()
    {
        when(aemEvaluationResultMapper.selectAemEvaluationResultList(any()))
                .thenReturn(Arrays.asList(score(90.0), score(80.0), score(80.0)));

        assertEquals(83.33, service.aggregateByTeacher(8L, 3L).get("avgScore"));
    }

    private AemEvaluationResult score(Double totalScore)
    {
        AemEvaluationResult result = new AemEvaluationResult();
        result.setTotalScore(totalScore);
        return result;
    }
}
