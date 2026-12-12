package com.yu.sam.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.common.exception.ServiceException;
import com.yu.sam.domain.SamProcedureStep;
import com.yu.sam.mapper.SamProcedureStepMapper;

/**
 * 离校环节配置服务单元测试（G5 覆盖率爬坡 · V6.57）。
 *
 * <p>纯 Mockito 隔离环节 Mapper，覆盖默认值补齐、编码唯一性校验与增删改委托。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SamProcedureStepServiceImplTest {

    private static final Long STEP_ID = 21L;

    @Mock
    private SamProcedureStepMapper samProcedureStepMapper;

    @InjectMocks
    private SamProcedureStepServiceImpl service;

    @BeforeEach
    void setUp() {
        when(samProcedureStepMapper.insertSamProcedureStep(any())).thenReturn(1);
        when(samProcedureStepMapper.updateSamProcedureStep(any())).thenReturn(1);
        when(samProcedureStepMapper.deleteSamProcedureStepByStepIds(any())).thenReturn(2);
    }

    private SamProcedureStep step() {
        SamProcedureStep step = new SamProcedureStep();
        step.setStepId(STEP_ID);
        step.setStepKey("LIB_RETURN");
        return step;
    }

    @Test
    @DisplayName("详情、列表与批量删除直通 Mapper")
    void delegates() {
        when(samProcedureStepMapper.selectSamProcedureStepByStepId(STEP_ID)).thenReturn(step());
        when(samProcedureStepMapper.selectSamProcedureStepList(any()))
                .thenReturn(Collections.singletonList(step()));

        assertEquals("LIB_RETURN", service.selectSamProcedureStepByStepId(STEP_ID).getStepKey());
        assertEquals(1, service.selectSamProcedureStepList(new SamProcedureStep()).size());
        assertEquals(2, service.deleteSamProcedureStepByStepIds(new Long[] { 1L, 2L }));
    }

    @Test
    @DisplayName("新增：必填/自动核验/状态默认值补齐并写创建时间")
    void insertDefaults() {
        SamProcedureStep step = step();
        when(samProcedureStepMapper.countByStepKey(eq("LIB_RETURN"), isNull())).thenReturn(0);

        assertEquals(1, service.insertSamProcedureStep(step));

        assertEquals("1", step.getRequiredFlag());
        assertEquals("NONE", step.getAutoCheckType());
        assertEquals("0", step.getStatus());
        assertNotNull(step.getCreateTime());
        verify(samProcedureStepMapper).insertSamProcedureStep(step);
    }

    @Test
    @DisplayName("新增：显式配置保持原值")
    void insertExplicitValues() {
        SamProcedureStep step = step();
        step.setRequiredFlag("0");
        step.setAutoCheckType("FEE");
        step.setStatus("1");
        when(samProcedureStepMapper.countByStepKey(eq("LIB_RETURN"), isNull())).thenReturn(0);

        service.insertSamProcedureStep(step);

        assertEquals("0", step.getRequiredFlag());
        assertEquals("FEE", step.getAutoCheckType());
        assertEquals("1", step.getStatus());
    }

    @Test
    @DisplayName("新增：环节编码重复拒绝")
    void insertDuplicateStepKey() {
        SamProcedureStep step = step();
        when(samProcedureStepMapper.countByStepKey(eq("LIB_RETURN"), isNull())).thenReturn(1);

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.insertSamProcedureStep(step));
        assertTrue(ex.getMessage().contains("LIB_RETURN"));
        verify(samProcedureStepMapper, never()).insertSamProcedureStep(any());
    }

    @Test
    @DisplayName("修改：未传编码时不校验唯一性，仅刷新更新时间")
    void updateWithoutStepKey() {
        SamProcedureStep step = step();
        step.setStepKey(null);

        assertEquals(1, service.updateSamProcedureStep(step));

        assertNotNull(step.getUpdateTime());
        verify(samProcedureStepMapper, never()).countByStepKey(any(), any());
    }

    @Test
    @DisplayName("修改：编码未被占用时放行")
    void updateUniqueStepKey() {
        SamProcedureStep step = step();
        when(samProcedureStepMapper.countByStepKey("LIB_RETURN", STEP_ID)).thenReturn(0);

        assertEquals(1, service.updateSamProcedureStep(step));
        assertNotNull(step.getUpdateTime());
    }

    @Test
    @DisplayName("修改：编码被其他环节占用拒绝")
    void updateOccupiedStepKey() {
        SamProcedureStep step = step();
        when(samProcedureStepMapper.countByStepKey("LIB_RETURN", STEP_ID)).thenReturn(1);

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.updateSamProcedureStep(step));
        assertTrue(ex.getMessage().contains("已被其他环节占用"));
    }
}
