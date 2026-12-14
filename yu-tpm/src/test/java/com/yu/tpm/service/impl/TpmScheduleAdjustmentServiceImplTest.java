package com.yu.tpm.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.AfterEach;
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
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.exception.ServiceException;
import com.yu.system.domain.SysTodo;
import com.yu.system.service.impl.SysMessageServiceImpl;
import com.yu.system.service.impl.SysTodoServiceImpl;
import com.yu.system.service.impl.SysUserServiceImpl;
import com.yu.tpm.domain.TpmSchedule;
import com.yu.tpm.domain.TpmScheduleAdjustment;
import com.yu.tpm.mapper.TpmScheduleAdjustmentMapper;
import com.yu.tpm.mapper.TpmScheduleMapper;

/**
 * 调停课申请服务单元测试（G5 覆盖率爬坡 · V6.59）。
 *
 * <p>纯 Mockito 隔离调停课/排课 Mapper、消息待办服务与事件发布器，
 * 覆盖待审默认值、撤销/审批/驳回状态机、排课回写与冲突检测、通知降级与待办办结。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TpmScheduleAdjustmentServiceImplTest {

    private static final Long ADJUST_ID = 151L;
    private static final Long SCHEDULE_ID = 71L;

    @Mock
    private TpmScheduleAdjustmentMapper tpmScheduleAdjustmentMapper;

    @Mock
    private TpmScheduleMapper tpmScheduleMapper;

    @Mock
    private SysMessageServiceImpl sysMessageService;

    @Mock
    private SysTodoServiceImpl sysTodoService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private SysUserServiceImpl sysUserService;

    @InjectMocks
    private TpmScheduleAdjustmentServiceImpl service;

    @BeforeEach
    void setUp() {
        SysUser admin = new SysUser();
        admin.setUserId(1L);
        admin.setUserName("admin");
        LoginUser loginUser = new LoginUser();
        loginUser.setUser(admin);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(loginUser, null, Collections.emptyList()));

        when(tpmScheduleAdjustmentMapper.insertTpmScheduleAdjustment(any())).thenReturn(1);
        when(tpmScheduleAdjustmentMapper.updateTpmScheduleAdjustment(any())).thenReturn(1);
        when(tpmScheduleAdjustmentMapper.deleteTpmScheduleAdjustmentByAdjustId(any())).thenReturn(1);
        when(tpmScheduleAdjustmentMapper.deleteTpmScheduleAdjustmentByAdjustIds(any())).thenReturn(2);
        when(tpmScheduleMapper.updateTpmSchedule(any())).thenReturn(1);
        when(sysUserService.selectUserByUserName("admin")).thenReturn(admin);
        when(sysUserService.selectUserByUserName("teacher01")).thenReturn(user(2L, "teacher01"));
        when(sysTodoService.selectTodoList(any())).thenReturn(Collections.emptyList());
        ReflectionTestUtils.setField(service, "adjustApprover", "admin");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private SysUser user(Long userId, String userName) {
        SysUser user = new SysUser();
        user.setUserId(userId);
        user.setUserName(userName);
        return user;
    }

    private TpmScheduleAdjustment adjustment(String status) {
        TpmScheduleAdjustment adjustment = new TpmScheduleAdjustment();
        adjustment.setAdjustId(ADJUST_ID);
        adjustment.setScheduleId(SCHEDULE_ID);
        adjustment.setApproveStatus(status);
        adjustment.setCreateBy("teacher01");
        adjustment.setAdjustType("0");
        return adjustment;
    }

    private TpmSchedule original() {
        TpmSchedule schedule = new TpmSchedule();
        schedule.setScheduleId(SCHEDULE_ID);
        schedule.setClassroomId(101L);
        schedule.setWeekDay(3);
        schedule.setStartPeriod(1);
        schedule.setEndPeriod(2);
        schedule.setStartWeek(1);
        schedule.setEndWeek(16);
        return schedule;
    }

    private TpmSchedule other(Long id, Integer startWeek, Integer endWeek) {
        TpmSchedule schedule = original();
        schedule.setScheduleId(id);
        schedule.setStartWeek(startWeek);
        schedule.setEndWeek(endWeek);
        return schedule;
    }

    @Test
    @DisplayName("详情、列表、修改与删除直通 Mapper")
    void delegates() {
        when(tpmScheduleAdjustmentMapper.selectTpmScheduleAdjustmentByAdjustId(ADJUST_ID))
                .thenReturn(adjustment("0"));
        when(tpmScheduleAdjustmentMapper.selectTpmScheduleAdjustmentList(any()))
                .thenReturn(Collections.singletonList(adjustment("0")));

        assertEquals(ADJUST_ID, service.selectTpmScheduleAdjustmentByAdjustId(ADJUST_ID).getAdjustId());
        assertEquals(1, service.selectTpmScheduleAdjustmentList(new TpmScheduleAdjustment()).size());

        TpmScheduleAdjustment update = adjustment("0");
        assertEquals(1, service.updateTpmScheduleAdjustment(update));
        assertNotNull(update.getUpdateTime());

        assertEquals(1, service.deleteTpmScheduleAdjustmentByAdjustId(ADJUST_ID));
        assertEquals(2, service.deleteTpmScheduleAdjustmentByAdjustIds(new Long[] { 1L, 2L }));
    }

    @Test
    @DisplayName("新增：状态为空默认待审并推送审批待办与消息")
    void insertDefaultsAndNotify() {
        TpmScheduleAdjustment adjustment = adjustment(null);

        assertEquals(1, service.insertTpmScheduleAdjustment(adjustment));

        assertEquals("0", adjustment.getApproveStatus());
        assertNotNull(adjustment.getCreateTime());
        verify(eventPublisher, times(2)).publishEvent(any(Object.class));
    }

    @Test
    @DisplayName("新增：空白状态同样归一为待审")
    void insertBlankStatus() {
        TpmScheduleAdjustment adjustment = adjustment("   ");
        service.insertTpmScheduleAdjustment(adjustment);
        assertEquals("0", adjustment.getApproveStatus());
    }

    @Test
    @DisplayName("新增：显式非待审状态不推送待办")
    void insertExplicitStatus() {
        TpmScheduleAdjustment adjustment = adjustment("1");

        service.insertTpmScheduleAdjustment(adjustment);

        verify(eventPublisher, never()).publishEvent(any(Object.class));
    }

    @Test
    @DisplayName("新增：待办推送异常不阻断主流程")
    void insertNotifySwallowed() {
        doThrow(new RuntimeException("事件总线不可用")).when(eventPublisher).publishEvent(any(Object.class));

        assertEquals(1, service.insertTpmScheduleAdjustment(adjustment(null)));
    }

    @Test
    @DisplayName("新增：审批人未配置或无法解析时不推送")
    void insertWithoutApprover() {
        ReflectionTestUtils.setField(service, "adjustApprover", null);

        assertEquals(1, service.insertTpmScheduleAdjustment(adjustment(null)));
        verify(eventPublisher, never()).publishEvent(any(Object.class));
    }

    @Test
    @DisplayName("撤销：不存在或非待审拒绝")
    void cancelValidation() {
        when(tpmScheduleAdjustmentMapper.selectTpmScheduleAdjustmentByAdjustId(ADJUST_ID)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.cancelByApplicant(ADJUST_ID, "teacher01"));

        when(tpmScheduleAdjustmentMapper.selectTpmScheduleAdjustmentByAdjustId(ADJUST_ID))
                .thenReturn(adjustment("1"));
        assertThrows(ServiceException.class, () -> service.cancelByApplicant(ADJUST_ID, "teacher01"));
    }

    @Test
    @DisplayName("撤销：待审申请置为已撤销并办结待办")
    void cancelSuccess() {
        when(tpmScheduleAdjustmentMapper.selectTpmScheduleAdjustmentByAdjustId(ADJUST_ID))
                .thenReturn(adjustment("0"));

        assertEquals(1, service.cancelByApplicant(ADJUST_ID, "teacher01"));

        ArgumentCaptor<TpmScheduleAdjustment> captor = ArgumentCaptor.forClass(TpmScheduleAdjustment.class);
        verify(tpmScheduleAdjustmentMapper).updateTpmScheduleAdjustment(captor.capture());
        assertEquals("3", captor.getValue().getApproveStatus());
        assertEquals("teacher01", captor.getValue().getApproveBy());
        assertEquals("申请人撤销", captor.getValue().getApproveComment());
        assertNotNull(captor.getValue().getApproveTime());
        verify(sysTodoService).selectTodoList(any());
    }

    @Test
    @DisplayName("审批：不存在或非待审拒绝")
    void approveValidation() {
        when(tpmScheduleAdjustmentMapper.selectTpmScheduleAdjustmentByAdjustId(ADJUST_ID)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.approve(ADJUST_ID, "同意"));

        when(tpmScheduleAdjustmentMapper.selectTpmScheduleAdjustmentByAdjustId(ADJUST_ID))
                .thenReturn(adjustment("2"));
        assertThrows(ServiceException.class, () -> service.approve(ADJUST_ID, "同意"));
    }

    @Test
    @DisplayName("审批：无调课字段时只更新审批状态并通知申请人")
    void approveWithoutScheduleChange() {
        when(tpmScheduleAdjustmentMapper.selectTpmScheduleAdjustmentByAdjustId(ADJUST_ID))
                .thenReturn(adjustment("0"));

        service.approve(ADJUST_ID, "同意调课");

        verify(tpmScheduleMapper, never()).selectTpmScheduleByScheduleId(any());
        verify(tpmScheduleMapper, never()).updateTpmSchedule(any());

        ArgumentCaptor<TpmScheduleAdjustment> captor = ArgumentCaptor.forClass(TpmScheduleAdjustment.class);
        verify(tpmScheduleAdjustmentMapper).updateTpmScheduleAdjustment(captor.capture());
        assertEquals("1", captor.getValue().getApproveStatus());
        assertEquals("admin", captor.getValue().getApproveBy());
        assertEquals("同意调课", captor.getValue().getApproveComment());
        verify(eventPublisher).publishEvent(any(Object.class));
    }

    @Test
    @DisplayName("审批：新教室/星期/节次全部回写排课")
    void approveWritebackAllFields() {
        TpmScheduleAdjustment adjustment = adjustment("0");
        adjustment.setNewClassroomId(202L);
        adjustment.setNewWeekDay(5);
        adjustment.setNewStartPeriod(3);
        adjustment.setNewEndPeriod(4);
        when(tpmScheduleAdjustmentMapper.selectTpmScheduleAdjustmentByAdjustId(ADJUST_ID))
                .thenReturn(adjustment);
        when(tpmScheduleMapper.selectTpmScheduleByScheduleId(SCHEDULE_ID)).thenReturn(original());
        when(tpmScheduleMapper.selectByClassroomAndTime(any(), any(), any(), any())).thenReturn(null);

        service.approve(ADJUST_ID, null);

        ArgumentCaptor<TpmSchedule> captor = ArgumentCaptor.forClass(TpmSchedule.class);
        verify(tpmScheduleMapper).updateTpmSchedule(captor.capture());
        assertEquals(SCHEDULE_ID, captor.getValue().getScheduleId());
        assertEquals(202L, captor.getValue().getClassroomId());
        assertEquals(Integer.valueOf(5), captor.getValue().getWeekDay());
        assertEquals(Integer.valueOf(3), captor.getValue().getStartPeriod());
        assertEquals(Integer.valueOf(4), captor.getValue().getEndPeriod());
    }

    @Test
    @DisplayName("审批：忽略自身记录且周次不重叠时放行")
    void approveConflictSkipsSelfAndNonOverlap() {
        TpmScheduleAdjustment adjustment = adjustment("0");
        adjustment.setNewWeekDay(4);
        when(tpmScheduleAdjustmentMapper.selectTpmScheduleAdjustmentByAdjustId(ADJUST_ID))
                .thenReturn(adjustment);
        when(tpmScheduleMapper.selectTpmScheduleByScheduleId(SCHEDULE_ID)).thenReturn(original());
        when(tpmScheduleMapper.selectByClassroomAndTime(any(), any(), any(), any()))
                .thenReturn(Arrays.asList(original(), other(99L, 20, 30)));

        service.approve(ADJUST_ID, "同意");

        ArgumentCaptor<TpmSchedule> captor = ArgumentCaptor.forClass(TpmSchedule.class);
        verify(tpmScheduleMapper).updateTpmSchedule(captor.capture());
        assertEquals(Integer.valueOf(4), captor.getValue().getWeekDay());
    }

    @Test
    @DisplayName("审批：新教室与其他排课周次重叠时拒绝")
    void approveConflictThrows() {
        TpmScheduleAdjustment adjustment = adjustment("0");
        adjustment.setNewClassroomId(202L);
        when(tpmScheduleAdjustmentMapper.selectTpmScheduleAdjustmentByAdjustId(ADJUST_ID))
                .thenReturn(adjustment);
        when(tpmScheduleMapper.selectTpmScheduleByScheduleId(SCHEDULE_ID)).thenReturn(original());
        when(tpmScheduleMapper.selectByClassroomAndTime(any(), any(), any(), any()))
                .thenReturn(Collections.singletonList(other(99L, 1, 16)));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.approve(ADJUST_ID, "同意"));
        assertTrue(ex.getMessage().contains("冲突"));
        verify(tpmScheduleMapper, never()).updateTpmSchedule(any());
    }

    @Test
    @DisplayName("审批：原排课缺失时拒绝回写")
    void approveOriginalMissing() {
        TpmScheduleAdjustment adjustment = adjustment("0");
        adjustment.setNewWeekDay(4);
        when(tpmScheduleAdjustmentMapper.selectTpmScheduleAdjustmentByAdjustId(ADJUST_ID))
                .thenReturn(adjustment);
        when(tpmScheduleMapper.selectTpmScheduleByScheduleId(SCHEDULE_ID)).thenReturn(null);

        assertThrows(ServiceException.class, () -> service.approve(ADJUST_ID, "同意"));
    }

    @Test
    @DisplayName("审批：原排课周次为空时按 1-20 周兜底判冲突")
    void approveConflictUsesWeekDefaults() {
        TpmSchedule noWeeks = original();
        noWeeks.setStartWeek(null);
        noWeeks.setEndWeek(null);
        TpmScheduleAdjustment adjustment = adjustment("0");
        adjustment.setNewClassroomId(202L);
        when(tpmScheduleAdjustmentMapper.selectTpmScheduleAdjustmentByAdjustId(ADJUST_ID))
                .thenReturn(adjustment);
        when(tpmScheduleMapper.selectTpmScheduleByScheduleId(SCHEDULE_ID)).thenReturn(noWeeks);
        when(tpmScheduleMapper.selectByClassroomAndTime(any(), any(), any(), any()))
                .thenReturn(Collections.singletonList(other(99L, null, null)));

        assertThrows(ServiceException.class, () -> service.approve(ADJUST_ID, "同意"));
    }

    @Test
    @DisplayName("驳回：不存在或非待审拒绝，成功置为驳回并通知")
    void reject() {
        when(tpmScheduleAdjustmentMapper.selectTpmScheduleAdjustmentByAdjustId(ADJUST_ID)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.reject(ADJUST_ID, null));

        when(tpmScheduleAdjustmentMapper.selectTpmScheduleAdjustmentByAdjustId(ADJUST_ID))
                .thenReturn(adjustment("1"));
        assertThrows(ServiceException.class, () -> service.reject(ADJUST_ID, null));

        when(tpmScheduleAdjustmentMapper.selectTpmScheduleAdjustmentByAdjustId(ADJUST_ID))
                .thenReturn(adjustment("0"));
        service.reject(ADJUST_ID, "课程冲突");

        ArgumentCaptor<TpmScheduleAdjustment> captor = ArgumentCaptor.forClass(TpmScheduleAdjustment.class);
        verify(tpmScheduleAdjustmentMapper).updateTpmScheduleAdjustment(captor.capture());
        assertEquals("2", captor.getValue().getApproveStatus());
        assertEquals("课程冲突", captor.getValue().getApproveComment());
        verify(eventPublisher).publishEvent(any(Object.class));
    }

    @Test
    @DisplayName("通知：创建人为空时回落申请人，申请人为空则不推送")
    void notifyApplicantFallbacks() {
        TpmScheduleAdjustment withApplicant = adjustment("0");
        withApplicant.setCreateBy(null);
        withApplicant.setApplicant("teacher01");
        when(tpmScheduleAdjustmentMapper.selectTpmScheduleAdjustmentByAdjustId(ADJUST_ID))
                .thenReturn(withApplicant);
        service.reject(ADJUST_ID, null);
        verify(eventPublisher).publishEvent(any(Object.class));

        TpmScheduleAdjustment noReceiver = adjustment("0");
        noReceiver.setCreateBy(null);
        noReceiver.setApplicant(null);
        when(tpmScheduleAdjustmentMapper.selectTpmScheduleAdjustmentByAdjustId(ADJUST_ID))
                .thenReturn(noReceiver);
        service.reject(ADJUST_ID, null);
    }

    @Test
    @DisplayName("待办办结：匹配业务ID才办结，列表为空时跳过")
    void completeTodos() {
        SysTodo matched = new SysTodo();
        matched.setTodoId(1L);
        matched.setReceiverId(2L);
        matched.setBusinessId(ADJUST_ID);
        SysTodo unrelated = new SysTodo();
        unrelated.setTodoId(2L);
        unrelated.setReceiverId(2L);
        unrelated.setBusinessId(999L);
        when(sysTodoService.selectTodoList(any())).thenReturn(Arrays.asList(matched, unrelated));
        when(tpmScheduleAdjustmentMapper.selectTpmScheduleAdjustmentByAdjustId(ADJUST_ID))
                .thenReturn(adjustment("0"));

        service.reject(ADJUST_ID, null);

        verify(sysTodoService).completeTodo(1L, 2L);
        verify(sysTodoService, never()).completeTodo(2L, 2L);

        when(sysTodoService.selectTodoList(any())).thenReturn(null);
        service.reject(ADJUST_ID, null);
    }

    @Test
    @DisplayName("通知与待办异常均被吞掉，不影响审批主流程")
    void notificationFailuresSwallowed() {
        when(tpmScheduleAdjustmentMapper.selectTpmScheduleAdjustmentByAdjustId(ADJUST_ID))
                .thenReturn(adjustment("0"));
        doThrow(new RuntimeException("事件失败")).when(eventPublisher).publishEvent(any(Object.class));
        when(sysTodoService.selectTodoList(any())).thenThrow(new RuntimeException("待办失败"));

        service.approve(ADJUST_ID, "同意");

        ArgumentCaptor<TpmScheduleAdjustment> captor = ArgumentCaptor.forClass(TpmScheduleAdjustment.class);
        verify(tpmScheduleAdjustmentMapper).updateTpmScheduleAdjustment(captor.capture());
        assertEquals("1", captor.getValue().getApproveStatus());
    }

    @Test
    @DisplayName("审批：仅调整开始节次时只回写该字段")
    void approveOnlyStartPeriod() {
        TpmScheduleAdjustment adjustment = adjustment("0");
        adjustment.setNewStartPeriod(5);
        when(tpmScheduleAdjustmentMapper.selectTpmScheduleAdjustmentByAdjustId(ADJUST_ID))
                .thenReturn(adjustment);
        when(tpmScheduleMapper.selectTpmScheduleByScheduleId(SCHEDULE_ID)).thenReturn(original());

        service.approve(ADJUST_ID, null);

        ArgumentCaptor<TpmSchedule> captor = ArgumentCaptor.forClass(TpmSchedule.class);
        verify(tpmScheduleMapper).updateTpmSchedule(captor.capture());
        assertEquals(Integer.valueOf(5), captor.getValue().getStartPeriod());
        assertNull(captor.getValue().getWeekDay());
        assertNull(captor.getValue().getEndPeriod());
    }

    @Test
    @DisplayName("审批：仅调整结束节次时只回写该字段")
    void approveOnlyEndPeriod() {
        TpmScheduleAdjustment adjustment = adjustment("0");
        adjustment.setNewEndPeriod(6);
        when(tpmScheduleAdjustmentMapper.selectTpmScheduleAdjustmentByAdjustId(ADJUST_ID))
                .thenReturn(adjustment);
        when(tpmScheduleMapper.selectTpmScheduleByScheduleId(SCHEDULE_ID)).thenReturn(original());

        service.approve(ADJUST_ID, null);

        ArgumentCaptor<TpmSchedule> captor = ArgumentCaptor.forClass(TpmSchedule.class);
        verify(tpmScheduleMapper).updateTpmSchedule(captor.capture());
        assertEquals(Integer.valueOf(6), captor.getValue().getEndPeriod());
    }

    @Test
    @DisplayName("审批：新教室冲突列表仅命中自身时跳过并放行")
    void approveConflictListSkipsSelf() {
        TpmScheduleAdjustment adjustment = adjustment("0");
        adjustment.setNewClassroomId(202L);
        when(tpmScheduleAdjustmentMapper.selectTpmScheduleAdjustmentByAdjustId(ADJUST_ID))
                .thenReturn(adjustment);
        when(tpmScheduleMapper.selectTpmScheduleByScheduleId(SCHEDULE_ID)).thenReturn(original());
        when(tpmScheduleMapper.selectByClassroomAndTime(any(), any(), any(), any()))
                .thenReturn(Arrays.asList(original(), other(99L, 20, 30)));

        service.approve(ADJUST_ID, null);

        ArgumentCaptor<TpmSchedule> captor = ArgumentCaptor.forClass(TpmSchedule.class);
        verify(tpmScheduleMapper).updateTpmSchedule(captor.capture());
        assertEquals(202L, captor.getValue().getClassroomId());
    }

    @Test
    @DisplayName("新增：审批人解析为空或异常时不推送")
    void insertApproverUnresolved() {
        when(sysUserService.selectUserByUserName("admin")).thenReturn(null);
        assertEquals(1, service.insertTpmScheduleAdjustment(adjustment(null)));
        verify(eventPublisher, never()).publishEvent(any(Object.class));

        when(sysUserService.selectUserByUserName("admin")).thenThrow(new RuntimeException("用户服务异常"));
        assertEquals(1, service.insertTpmScheduleAdjustment(adjustment(null)));
    }
}
