package com.yu.quartz.task;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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

import com.yu.sam.service.impl.AcademicWarningEngine;

/**
 * 学业预警定时任务测试（G5 覆盖率爬坡 · V6.29 · yu-quartz）。
 *
 * <p>薄封装任务 Bean：{@code generateWarnings(semesterId)} 仅把学期 ID 透传给
 * {@link AcademicWarningEngine#generateWarningsBatch(Long)}，异常不在任务内捕获
 * （由 AbstractQuartzJob 统一记录）。本测试锁定学期 ID 原样透传的委托契约。纯 Mockito。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AcademicWarningTaskTest
{
    @Mock
    private AcademicWarningEngine academicWarningEngine;

    @InjectMocks
    private AcademicWarningTask academicWarningTask;

    @Test
    @DisplayName("generateWarnings：学期 ID 原样透传给预警引擎批量生成")
    void generateWarnings_delegatesWithSemesterId()
    {
        Map<String, Object> result = new HashMap<>();
        result.put("generated", 5);
        when(academicWarningEngine.generateWarningsBatch(1L)).thenReturn(result);

        academicWarningTask.generateWarnings(1L);

        verify(academicWarningEngine).generateWarningsBatch(1L);
    }

    @Test
    @DisplayName("generateWarnings：引擎返回空结果时任务正常完成、不外抛")
    void generateWarnings_emptyResult_completes()
    {
        when(academicWarningEngine.generateWarningsBatch(2L)).thenReturn(new HashMap<>());

        academicWarningTask.generateWarnings(2L);

        verify(academicWarningEngine).generateWarningsBatch(2L);
    }
}
