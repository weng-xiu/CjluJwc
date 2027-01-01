package com.yu.dis.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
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

import com.yu.dis.arbitration.ArbitrationPreviewRequest;
import com.yu.dis.arbitration.MasterDataArbiter;
import com.yu.dis.arbitration.MasterDataArbiter.MasterCandidate;
import com.yu.dis.arbitration.MasterDataPriorityPolicy;
import com.yu.dis.domain.DisSourcePriority;
import com.yu.dis.mapper.DisSourcePriorityMapper;

/**
 * 主数据优先级服务测试（G5 覆盖率爬坡 · V6.40 · yu-dis）。
 *
 * <p>「以谁为准」的口径必须可实时调整，锁定：① 增删改后立即用启用配置覆盖内存基线；
 * ② 开启表为空时保留内存基线，避免裁决口径被清空；③ 缺源编码或优先级的脏行跳过；
 * ④ 裁决预演在无候选时给出提示、有候选时标记唯一赢家并回显矩阵；⑤ 赢家为空时不写 winner 行。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DisSourcePriorityServiceImplTest
{
    @Mock
    private DisSourcePriorityMapper disSourcePriorityMapper;

    @Mock
    private MasterDataPriorityPolicy priorityPolicy;

    @Mock
    private MasterDataArbiter masterDataArbiter;

    @InjectMocks
    private DisSourcePriorityServiceImpl service;

    @Test
    @DisplayName("增删改均触发策略重载")
    void mutationsReloadPolicy()
    {
        DisSourcePriority entity = new DisSourcePriority();
        when(disSourcePriorityMapper.insertDisSourcePriority(any())).thenReturn(1);
        when(disSourcePriorityMapper.updateDisSourcePriority(any())).thenReturn(1);
        when(disSourcePriorityMapper.deleteDisSourcePriorityByPriorityIds(any())).thenReturn(2);
        when(disSourcePriorityMapper.selectEnabledList()).thenReturn(Collections.emptyList());

        assertEquals(1, service.insertDisSourcePriority(entity));
        assertNotNull(entity.getCreateTime());

        assertEquals(1, service.updateDisSourcePriority(entity));
        assertNotNull(entity.getUpdateTime());

        assertEquals(2, service.deleteDisSourcePriorityByPriorityIds(new Long[] { 1L, 2L }));
        verify(disSourcePriorityMapper, org.mockito.Mockito.times(3)).selectEnabledList();
    }

    @Test
    @DisplayName("查询直接委托 Mapper")
    void delegatesQueries()
    {
        DisSourcePriority entity = new DisSourcePriority();
        when(disSourcePriorityMapper.selectDisSourcePriorityByPriorityId(1L)).thenReturn(entity);
        when(disSourcePriorityMapper.selectDisSourcePriorityList(any()))
                .thenReturn(Collections.singletonList(entity));

        assertSame(entity, service.selectDisSourcePriorityByPriorityId(1L));
        assertEquals(1, service.selectDisSourcePriorityList(new DisSourcePriority()).size());
    }

    @Nested
    @DisplayName("策略重载")
    class Reload
    {
        @Test
        @DisplayName("启用表为空时保留内存基线")
        void keepsBaselineWhenEmpty()
        {
            when(disSourcePriorityMapper.selectEnabledList()).thenReturn(null);
            service.reloadPolicy();
            when(disSourcePriorityMapper.selectEnabledList()).thenReturn(new ArrayList<>());
            service.reloadPolicy();

            verify(priorityPolicy, never()).replaceAll(any());
        }

        @Test
        @DisplayName("有效行覆盖基线，脏行跳过")
        void replacesWithValidRows()
        {
            when(disSourcePriorityMapper.selectEnabledList()).thenReturn(Arrays.asList(
                    priority("HR", 1), priority(null, 2), priority("FIN", null), priority("JW", 3)));

            service.reloadPolicy();

            @SuppressWarnings("unchecked")
            ArgumentCaptor<Map<String, Integer>> captor = ArgumentCaptor.forClass(Map.class);
            verify(priorityPolicy).replaceAll(captor.capture());
            assertEquals(2, captor.getValue().size());
            assertEquals(1, captor.getValue().get("HR"));
            assertEquals(3, captor.getValue().get("JW"));
        }
    }

    @Nested
    @DisplayName("裁决预演")
    class Preview
    {
        @Test
        @DisplayName("无请求或无候选时给出提示，不调用裁决器")
        void handlesMissingCandidates()
        {
            Map<String, Integer> matrix = new LinkedHashMap<>();
            matrix.put("HR", 1);
            when(priorityPolicy.snapshot()).thenReturn(matrix);

            Map<String, Object> nullRequest = service.preview(null);
            assertNull(nullRequest.get("businessKey"));
            assertEquals("未提供候选源，无法裁决。", nullRequest.get("note"));

            ArbitrationPreviewRequest empty = new ArbitrationPreviewRequest();
            empty.setBusinessKey("S001");
            Map<String, Object> result = service.preview(empty);
            assertEquals("S001", result.get("businessKey"));
            assertTrue(((List<?>) result.get("candidates")).isEmpty());

            ArbitrationPreviewRequest emptyCandidates = new ArbitrationPreviewRequest();
            emptyCandidates.setBusinessKey("S002");
            emptyCandidates.setCandidates(Collections.emptyList());
            Map<String, Object> emptyResult = service.preview(emptyCandidates);
            assertEquals("未提供候选源，无法裁决。", emptyResult.get("note"));
            verify(masterDataArbiter, never()).pickWinner(any());
        }

        @Test
        @DisplayName("有候选时标记唯一赢家并回显优先级")
        void marksWinner()
        {
            when(priorityPolicy.snapshot()).thenReturn(new LinkedHashMap<String, Integer>());
            when(priorityPolicy.resolvePriority("HR")).thenReturn(1);
            when(priorityPolicy.resolvePriority("FIN")).thenReturn(2);
            // 裁决器返回候选列表中的同一个实例，服务按引用标记 winner
            when(masterDataArbiter.pickWinner(any()))
                    .thenAnswer(invocation -> ((List<MasterCandidate>) invocation.getArgument(0)).get(0));

            ArbitrationPreviewRequest request = new ArbitrationPreviewRequest();
            request.setBusinessKey("S001");
            request.setCandidates(Arrays.asList(candidate("HR", "张三"), candidate("FIN", "李四")));

            Map<String, Object> result = service.preview(request);

            List<?> rows = (List<?>) result.get("candidates");
            assertEquals(2, rows.size());
            assertEquals(true, ((Map<?, ?>) rows.get(0)).get("winner"));
            assertEquals(false, ((Map<?, ?>) rows.get(1)).get("winner"));
            Map<?, ?> win = (Map<?, ?>) result.get("winner");
            assertEquals("HR", win.get("sourceCode"));
            assertEquals(1, win.get("priority"));
            assertEquals("张三", win.get("value"));
            assertTrue(String.valueOf(result.get("note")).contains("权威版本"));
        }

        @Test
        @DisplayName("赢家为空时不写 winner 详情")
        void handlesNoWinner()
        {
            when(priorityPolicy.snapshot()).thenReturn(new LinkedHashMap<String, Integer>());
            when(masterDataArbiter.pickWinner(any())).thenReturn(null);
            ArbitrationPreviewRequest request = new ArbitrationPreviewRequest();
            request.setCandidates(Collections.singletonList(candidate("HR", "张三")));

            Map<String, Object> result = service.preview(request);

            assertNull(result.get("winner"));
            assertFalse(result.containsKey("note"));
        }
    }

    private DisSourcePriority priority(String sourceCode, Integer priority)
    {
        DisSourcePriority entity = new DisSourcePriority();
        entity.setSourceCode(sourceCode);
        entity.setPriority(priority);
        return entity;
    }

    private ArbitrationPreviewRequest.Candidate candidate(String sourceCode, String value)
    {
        ArbitrationPreviewRequest.Candidate candidate = new ArbitrationPreviewRequest.Candidate();
        candidate.setSourceCode(sourceCode);
        candidate.setValue(value);
        candidate.setUpdateTime("2026-12-01 10:00:00");
        return candidate;
    }
}

