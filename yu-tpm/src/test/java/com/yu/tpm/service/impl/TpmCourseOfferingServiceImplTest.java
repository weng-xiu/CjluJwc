package com.yu.tpm.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.common.exception.ServiceException;
import com.yu.tpm.domain.TpmCourseLibrary;
import com.yu.tpm.domain.TpmCourseOffering;
import com.yu.tpm.domain.TpmSchedule;
import com.yu.tpm.domain.dto.BatchOfferingRequest;
import com.yu.tpm.mapper.TpmCourseLibraryMapper;
import com.yu.tpm.mapper.TpmCourseOfferingMapper;
import com.yu.tpm.mapper.TpmScheduleMapper;
import com.yu.tpm.mapper.TpmSelectionEnrollmentMapper;
import com.yu.tpm.plan.OfferingGenerationResult;
import com.yu.tpm.plan.OfferingPlanGenerator;

/**
 * 开课计划服务单元测试（G5 覆盖率爬坡 · V6.58）。
 *
 * <p>纯 Mockito 隔离开课/排课/名单/课程库 Mapper 与计划生成器，覆盖删除前校验、
 * 确认/取消状态与批量生成的参数兜底与幂等开关。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TpmCourseOfferingServiceImplTest {

    private static final Long OFFERING_ID = 111L;
    private static final Long PLAN_ID = 121L;
    private static final Long SEMESTER_ID = 131L;

    @Mock
    private TpmCourseOfferingMapper tpmCourseOfferingMapper;

    @Mock
    private TpmScheduleMapper tpmScheduleMapper;

    @Mock
    private TpmSelectionEnrollmentMapper tpmSelectionEnrollmentMapper;

    @Mock
    private TpmCourseLibraryMapper tpmCourseLibraryMapper;

    @Mock
    private OfferingPlanGenerator offeringPlanGenerator;

    @InjectMocks
    private TpmCourseOfferingServiceImpl service;

    @BeforeEach
    void setUp() {
        when(tpmCourseOfferingMapper.insertTpmCourseOffering(any())).thenReturn(1);
        when(tpmCourseOfferingMapper.updateTpmCourseOffering(any())).thenReturn(1);
        when(tpmCourseOfferingMapper.deleteTpmCourseOfferingByOfferingId(any())).thenReturn(1);
        when(tpmCourseOfferingMapper.deleteTpmCourseOfferingByOfferingIds(any())).thenReturn(2);
        ReflectionTestUtils.setField(service, "defaultCapacity", 30);
    }

    private TpmCourseOffering offering() {
        TpmCourseOffering offering = new TpmCourseOffering();
        offering.setOfferingId(OFFERING_ID);
        return offering;
    }

    private BatchOfferingRequest request() {
        BatchOfferingRequest request = new BatchOfferingRequest();
        request.setPlanId(PLAN_ID);
        request.setSemesterId(SEMESTER_ID);
        return request;
    }

    private OfferingGenerationResult resultWithOne() {
        OfferingGenerationResult result = new OfferingGenerationResult();
        result.add(offering());
        result.incrementSkippedExisting();
        result.incrementTeacherAssigned();
        return result;
    }

    @Test
    @DisplayName("详情、列表与门户列表查询直通 Mapper")
    void queries() {
        when(tpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId(OFFERING_ID)).thenReturn(offering());
        when(tpmCourseOfferingMapper.selectTpmCourseOfferingList(any()))
                .thenReturn(Collections.singletonList(offering()));
        when(tpmCourseOfferingMapper.selectTpmCourseOfferingListForPortal(any()))
                .thenReturn(Collections.singletonList(offering()));

        assertEquals(OFFERING_ID, service.selectTpmCourseOfferingByOfferingId(OFFERING_ID).getOfferingId());
        assertEquals(1, service.selectTpmCourseOfferingList(new TpmCourseOffering()).size());
        assertEquals(1, service.selectTpmCourseOfferingListForPortal(new TpmCourseOffering()).size());
    }

    @Test
    @DisplayName("新增与修改补齐时间戳")
    void insertAndUpdate() {
        TpmCourseOffering insert = offering();
        assertEquals(1, service.insertTpmCourseOffering(insert));
        assertNotNull(insert.getCreateTime());

        TpmCourseOffering update = offering();
        assertEquals(1, service.updateTpmCourseOffering(update));
        assertNotNull(update.getUpdateTime());
    }

    @Test
    @DisplayName("单条删除：存在排课或选课记录时拒绝，均无时落库")
    void deleteSingle() {
        when(tpmScheduleMapper.selectByOfferingIds(any()))
                .thenReturn(Collections.singletonList(new TpmSchedule()));
        assertTrue(assertThrows(ServiceException.class,
                () -> service.deleteTpmCourseOfferingByOfferingId(OFFERING_ID))
                .getMessage().contains("排课记录"));

        when(tpmScheduleMapper.selectByOfferingIds(any())).thenReturn(null);
        when(tpmSelectionEnrollmentMapper.selectCountByOffering(OFFERING_ID)).thenReturn(3);
        assertTrue(assertThrows(ServiceException.class,
                () -> service.deleteTpmCourseOfferingByOfferingId(OFFERING_ID))
                .getMessage().contains("选课记录"));

        when(tpmSelectionEnrollmentMapper.selectCountByOffering(OFFERING_ID)).thenReturn(0);
        assertEquals(1, service.deleteTpmCourseOfferingByOfferingId(OFFERING_ID));

        when(tpmScheduleMapper.selectByOfferingIds(any())).thenReturn(Collections.emptyList());
        assertEquals(1, service.deleteTpmCourseOfferingByOfferingId(OFFERING_ID));
    }

    @Test
    @DisplayName("批量删除：空数组直接落库，任一开课被占用即拒绝")
    void deleteBatch() {
        assertEquals(2, service.deleteTpmCourseOfferingByOfferingIds(null));

        when(tpmScheduleMapper.selectByOfferingIds(any())).thenReturn(null);
        when(tpmSelectionEnrollmentMapper.selectCountByOffering(anyLong())).thenReturn(0);
        assertEquals(2, service.deleteTpmCourseOfferingByOfferingIds(new Long[] { 1L, 2L }));

        when(tpmSelectionEnrollmentMapper.selectCountByOffering(OFFERING_ID)).thenReturn(1);
        assertThrows(ServiceException.class,
                () -> service.deleteTpmCourseOfferingByOfferingIds(new Long[] { OFFERING_ID }));
    }

    @Test
    @DisplayName("确认与取消：分别写入 1 / 2 状态与更新时间")
    void confirmAndCancel() {
        assertEquals(1, service.confirmOffering(OFFERING_ID));
        assertEquals(1, service.cancelOffering(OFFERING_ID));

        ArgumentCaptor<TpmCourseOffering> captor = ArgumentCaptor.forClass(TpmCourseOffering.class);
        verify(tpmCourseOfferingMapper, org.mockito.Mockito.times(2)).updateTpmCourseOffering(captor.capture());
        assertEquals("1", captor.getAllValues().get(0).getOfferingStatus());
        assertEquals("2", captor.getAllValues().get(1).getOfferingStatus());
        assertNotNull(captor.getAllValues().get(0).getUpdateTime());
    }

    @Test
    @DisplayName("批量生成：请求为空、方案或学期缺失拒绝")
    void batchValidation() {
        assertThrows(ServiceException.class, () -> service.batchGenerateOfferings(null));

        BatchOfferingRequest noPlan = request();
        noPlan.setPlanId(null);
        assertThrows(ServiceException.class, () -> service.batchGenerateOfferings(noPlan));

        BatchOfferingRequest noSemester = request();
        noSemester.setSemesterId(null);
        assertThrows(ServiceException.class, () -> service.batchGenerateOfferings(noSemester));
    }

    @Test
    @DisplayName("批量生成：方案无课程时返回扫描数与提示")
    void batchNoCourses() {
        when(tpmCourseLibraryMapper.selectPlanCourses(PLAN_ID, null)).thenReturn(null);
        Map<String, Object> nullResult = service.batchGenerateOfferings(request());
        assertEquals(0, nullResult.get("scanned"));
        assertEquals(0, nullResult.get("generated"));
        assertTrue(String.valueOf(nullResult.get("message")).contains("未找到可生成课程"));

        when(tpmCourseLibraryMapper.selectPlanCourses(PLAN_ID, null)).thenReturn(Collections.emptyList());
        assertEquals(0, service.batchGenerateOfferings(request()).get("scanned"));
        verify(offeringPlanGenerator, never()).generate(any(), any(), any(), any(), any(), anyInt(), anyInt(), anyBoolean());
    }

    @Test
    @DisplayName("批量生成：默认容量与班数兜底，幂等开关为真时查询已存在课程")
    void batchDefaults() {
        when(tpmCourseLibraryMapper.selectPlanCourses(PLAN_ID, null))
                .thenReturn(Collections.singletonList(new TpmCourseLibrary()));
        when(tpmCourseOfferingMapper.selectActiveCourseIdsBySemester(SEMESTER_ID))
                .thenReturn(Collections.singletonList(1L));
        when(tpmCourseOfferingMapper.selectTeacherPool(null)).thenReturn(Arrays.asList(7L, 8L));
        when(offeringPlanGenerator.generate(any(), any(), any(), any(), any(), anyInt(), anyInt(), anyBoolean()))
                .thenReturn(resultWithOne());

        Map<String, Object> result = service.batchGenerateOfferings(request());

        assertEquals(1, result.get("scanned"));
        assertEquals(1, result.get("generated"));
        assertEquals(30, result.get("capacity"));
        assertEquals(1, result.get("classCount"));
        assertEquals(2, result.get("teacherPoolSize"));
        assertTrue(String.valueOf(result.get("message")).contains("新增1门"));
        verify(tpmCourseOfferingMapper).batchInsertTpmCourseOffering(any());
    }

    @Test
    @DisplayName("批量生成：显式容量班数优先，跳过已存在时不查历史课程")
    void batchExplicitParameters() {
        BatchOfferingRequest request = request();
        request.setDefaultCapacity(50);
        request.setClassCount(2);
        request.setSkipExisting(false);
        when(tpmCourseLibraryMapper.selectPlanCourses(PLAN_ID, null))
                .thenReturn(Collections.singletonList(new TpmCourseLibrary()));
        when(tpmCourseOfferingMapper.selectTeacherPool(null)).thenReturn(null);
        when(offeringPlanGenerator.generate(any(), any(), any(), any(), any(), anyInt(), anyInt(), anyBoolean()))
                .thenReturn(new OfferingGenerationResult());

        Map<String, Object> result = service.batchGenerateOfferings(request);

        assertEquals(50, result.get("capacity"));
        assertEquals(2, result.get("classCount"));
        assertEquals(0, result.get("teacherPoolSize"));
        verify(tpmCourseOfferingMapper, never()).selectActiveCourseIdsBySemester(any());
        verify(tpmCourseOfferingMapper, never()).batchInsertTpmCourseOffering(any());
    }

    @Test
    @DisplayName("批量生成：幂等开关为空时按跳过已存在处理")
    void batchSkipExistingNull() {
        BatchOfferingRequest request = request();
        request.setSkipExisting(null);
        when(tpmCourseLibraryMapper.selectPlanCourses(PLAN_ID, null))
                .thenReturn(Collections.singletonList(new TpmCourseLibrary()));
        when(tpmCourseOfferingMapper.selectActiveCourseIdsBySemester(SEMESTER_ID))
                .thenReturn(Collections.emptyList());
        when(offeringPlanGenerator.generate(any(), any(), any(), any(), any(), anyInt(), anyInt(), anyBoolean()))
                .thenReturn(new OfferingGenerationResult());

        service.batchGenerateOfferings(request);

        verify(tpmCourseOfferingMapper).selectActiveCourseIdsBySemester(SEMESTER_ID);
    }
}
