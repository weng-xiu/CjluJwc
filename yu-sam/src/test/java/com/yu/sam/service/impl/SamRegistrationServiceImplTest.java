package com.yu.sam.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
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

import com.yu.common.exception.ServiceException;
import com.yu.sam.domain.SamRegistration;
import com.yu.sam.mapper.SamRegistrationMapper;

/**
 * 学期注册服务单元测试（G5 覆盖率爬坡 · V6.55）。
 *
 * <p>纯 Mockito 隔离注册 Mapper，覆盖初始化、批量办理状态机、统计口径与学期兜底。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SamRegistrationServiceImplTest {

    private static final Long SEMESTER_ID = 7L;
    private static final Long REGISTRATION_ID = 1L;

    @Mock
    private SamRegistrationMapper samRegistrationMapper;

    @InjectMocks
    private SamRegistrationServiceImpl service;

    @BeforeEach
    void setUp() {
        when(samRegistrationMapper.insertSamRegistration(any())).thenReturn(1);
        when(samRegistrationMapper.updateSamRegistration(any())).thenReturn(1);
    }

    private SamRegistration registration() {
        SamRegistration registration = new SamRegistration();
        registration.setRegistrationId(REGISTRATION_ID);
        registration.setStudentId(200L);
        registration.setSemesterId(SEMESTER_ID);
        return registration;
    }

    @Test
    @DisplayName("查询与删除直通 Mapper")
    void delegates() {
        when(samRegistrationMapper.selectSamRegistrationByRegistrationId(REGISTRATION_ID))
                .thenReturn(registration());
        when(samRegistrationMapper.selectSamRegistrationList(any()))
                .thenReturn(Collections.singletonList(registration()));
        when(samRegistrationMapper.deleteSamRegistrationByRegistrationIds(any())).thenReturn(2);

        assertNotNull(service.selectSamRegistrationByRegistrationId(REGISTRATION_ID));
        assertEquals(1, service.selectSamRegistrationList(new SamRegistration()).size());
        assertEquals(2, service.deleteSamRegistrationByRegistrationIds(new Long[] { 1L, 2L }));
    }

    @Test
    @DisplayName("新增：创建人取办理人并补创建时间")
    void insert() {
        SamRegistration registration = registration();
        registration.setRegisterBy("admin");

        assertEquals(1, service.insertSamRegistration(registration));

        assertEquals("admin", registration.getCreateBy());
        assertNotNull(registration.getCreateTime());
        verify(samRegistrationMapper).insertSamRegistration(registration);
    }

    @Test
    @DisplayName("修改：刷新更新时间")
    void update() {
        SamRegistration registration = registration();
        assertEquals(1, service.updateSamRegistration(registration));
        assertNotNull(registration.getUpdateTime());
    }

    @Test
    @DisplayName("初始化注册：指定学期直用；为空取当前学期；无学期拒绝")
    void initRegistration() {
        when(samRegistrationMapper.initRegistrationForSemester(SEMESTER_ID, "admin")).thenReturn(3);
        assertEquals(3, service.initRegistration(SEMESTER_ID, "admin"));
        verify(samRegistrationMapper, never()).selectCurrentSemesterId();

        when(samRegistrationMapper.selectCurrentSemesterId()).thenReturn(8L);
        when(samRegistrationMapper.initRegistrationForSemester(8L, "admin")).thenReturn(2);
        assertEquals(2, service.initRegistration(null, "admin"));

        when(samRegistrationMapper.selectCurrentSemesterId()).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.initRegistration(null, "admin"));
    }

    @Test
    @DisplayName("批量办理：未选记录、非法状态、延迟无原因均拒绝")
    void batchRegisterValidation() {
        assertThrows(ServiceException.class, () -> service.batchRegister(null, "1", null, "admin"));
        assertThrows(ServiceException.class, () -> service.batchRegister(new Long[0], "1", null, "admin"));
        assertThrows(ServiceException.class, () -> service.batchRegister(new Long[] { 1L }, null, null, "admin"));
        assertThrows(ServiceException.class, () -> service.batchRegister(new Long[] { 1L }, "3", null, "admin"));
        assertThrows(ServiceException.class, () -> service.batchRegister(new Long[] { 1L }, "2", "  ", "admin"));
    }

    @Test
    @DisplayName("批量办理：已注册写报到时间并清空延迟原因，缺失记录跳过")
    void batchRegisterSuccess() {
        when(samRegistrationMapper.selectSamRegistrationByRegistrationId(1L)).thenReturn(registration());
        when(samRegistrationMapper.selectSamRegistrationByRegistrationId(2L)).thenReturn(null);

        assertEquals(1, service.batchRegister(new Long[] { 1L, 2L }, "1", null, "admin"));

        ArgumentCaptor<SamRegistration> captor = ArgumentCaptor.forClass(SamRegistration.class);
        verify(samRegistrationMapper, times(1)).updateSamRegistration(captor.capture());
        SamRegistration update = captor.getValue();
        assertEquals("1", update.getRegisterStatus());
        assertEquals("admin", update.getRegisterBy());
        assertEquals("0", update.getChannel());
        assertEquals("", update.getDeferReason());
        assertNotNull(update.getRegisterTime());
    }

    @Test
    @DisplayName("批量办理：延迟注册写入延迟原因")
    void batchRegisterDeferred() {
        when(samRegistrationMapper.selectSamRegistrationByRegistrationId(1L)).thenReturn(registration());

        assertEquals(1, service.batchRegister(new Long[] { 1L }, "2", "因病延迟", "admin"));

        ArgumentCaptor<SamRegistration> captor = ArgumentCaptor.forClass(SamRegistration.class);
        verify(samRegistrationMapper).updateSamRegistration(captor.capture());
        assertEquals("2", captor.getValue().getRegisterStatus());
        assertEquals("因病延迟", captor.getValue().getDeferReason());
    }

    @Test
    @DisplayName("批量办理：撤销未注册时原因可选，空值归一为空串")
    void batchRegisterCancelled() {
        when(samRegistrationMapper.selectSamRegistrationByRegistrationId(1L)).thenReturn(registration());
        when(samRegistrationMapper.selectSamRegistrationByRegistrationId(2L)).thenReturn(registration());

        service.batchRegister(new Long[] { 1L, 2L }, "0", "手动撤销", "admin");
        service.batchRegister(new Long[] { 1L }, "0", null, "admin");

        ArgumentCaptor<SamRegistration> captor = ArgumentCaptor.forClass(SamRegistration.class);
        verify(samRegistrationMapper, times(3)).updateSamRegistration(captor.capture());
        assertEquals("手动撤销", captor.getAllValues().get(0).getDeferReason());
        assertEquals("", captor.getAllValues().get(2).getDeferReason());
    }

    @Test
    @DisplayName("统计总览：学期为空取当前学期，计算报到率并回填学期 ID")
    void statOverview() {
        when(samRegistrationMapper.selectCurrentSemesterId()).thenReturn(SEMESTER_ID);
        Map<String, Object> stat = new HashMap<>();
        stat.put("total", 10);
        stat.put("registered", "8");
        when(samRegistrationMapper.statOverview(SEMESTER_ID)).thenReturn(stat);

        Map<String, Object> result = service.statOverview(null);

        assertEquals(new BigDecimal("80.00"), result.get("registerRate"));
        assertEquals(SEMESTER_ID, result.get("semesterId"));
    }

    @Test
    @DisplayName("统计总览：总数为 0 或统计为空时报到率为 0")
    void statOverviewZeroAndNull() {
        when(samRegistrationMapper.statOverview(SEMESTER_ID)).thenReturn(null);
        Map<String, Object> empty = service.statOverview(SEMESTER_ID);
        assertEquals(0, ((BigDecimal) empty.get("registerRate")).compareTo(BigDecimal.ZERO));
        assertEquals(SEMESTER_ID, empty.get("semesterId"));

        Map<String, Object> zero = new HashMap<>();
        zero.put("total", 0);
        zero.put("registered", 0);
        when(samRegistrationMapper.statOverview(SEMESTER_ID)).thenReturn(zero);
        assertEquals(0, ((BigDecimal) service.statOverview(SEMESTER_ID).get("registerRate")).compareTo(BigDecimal.ZERO));
    }

    @Test
    @DisplayName("统计总览：非法数字按 0 处理，比例四舍五入两位")
    void statOverviewInvalidNumber() {
        Map<String, Object> stat = new HashMap<>();
        stat.put("total", "3");
        stat.put("registered", "abc");
        when(samRegistrationMapper.statOverview(SEMESTER_ID)).thenReturn(stat);

        Map<String, Object> result = service.statOverview(SEMESTER_ID);
        assertEquals(new BigDecimal("0.00"), result.get("registerRate"));

        stat.put("registered", 1);
        assertEquals(new BigDecimal("33.33"), service.statOverview(SEMESTER_ID).get("registerRate"));
    }

    @Test
    @DisplayName("按学院统计：无学期返回空列表，有学期直通 Mapper")
    void statByDept() {
        when(samRegistrationMapper.selectCurrentSemesterId()).thenReturn(null);
        assertTrue(service.statByDept(null).isEmpty());

        when(samRegistrationMapper.selectCurrentSemesterId()).thenReturn(8L);
        when(samRegistrationMapper.statByDept(8L)).thenReturn(Collections.singletonList(Collections.singletonMap("dept", "计算机")));
        when(samRegistrationMapper.statByDept(9L)).thenReturn(Collections.singletonList(Collections.singletonMap("dept", "外语")));
        assertEquals(1, service.statByDept(null).size());
        assertEquals(1, service.statByDept(9L).size());
        verify(samRegistrationMapper).statByDept(9L);
    }

    @Test
    @DisplayName("当前学期查询直通 Mapper")
    void currentSemester() {
        when(samRegistrationMapper.selectCurrentSemesterId()).thenReturn(SEMESTER_ID);
        assertEquals(SEMESTER_ID, service.getCurrentSemesterId());
    }
}
