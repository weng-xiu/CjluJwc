package com.yu.tpm.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.tpm.mapper.TpmTextbookStatMapper;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TpmTextbookStatServiceImplTest {

    @Mock
    private TpmTextbookStatMapper tpmTextbookStatMapper;

    @InjectMocks
    private TpmTextbookStatServiceImpl service;

    @Test
    @DisplayName("汇总：按学期统计教材种类、选用、征订与领用指标")
    void summary() {
        when(tpmTextbookStatMapper.countTextbooks()).thenReturn(12);
        when(tpmTextbookStatMapper.countSelections(10L, null)).thenReturn(8);
        when(tpmTextbookStatMapper.countSelections(10L, "3")).thenReturn(5);
        when(tpmTextbookStatMapper.sumOrderCount(10L)).thenReturn(300);
        when(tpmTextbookStatMapper.sumReceiveQuantity(10L)).thenReturn(120);

        Map<String, Object> result = service.summary(10L);
        assertEquals(12, result.get("textbookCount"));
        assertEquals(8, result.get("selectionCount"));
        assertEquals(5, result.get("effectiveSelectionCount"));
        assertEquals(300, result.get("orderTotal"));
        assertEquals(120, result.get("receiveTotal"));
    }

    @Test
    @DisplayName("未选用课程清单直通 Mapper，可为空")
    void unusedCourses() {
        List<Map<String, Object>> rows = Collections.singletonList(Collections.singletonMap("courseCode", "CS101"));
        when(tpmTextbookStatMapper.selectUnusedCourses(null)).thenReturn(rows);
        when(tpmTextbookStatMapper.selectUnusedCourses(10L)).thenReturn(Collections.emptyList());
        assertEquals(1, service.listUnusedCourses(null).size());
        assertEquals(0, service.listUnusedCourses(10L).size());
    }
}
