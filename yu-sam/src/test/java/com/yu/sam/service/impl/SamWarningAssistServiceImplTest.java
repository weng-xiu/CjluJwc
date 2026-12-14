package com.yu.sam.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;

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

import com.yu.common.exception.ServiceException;
import com.yu.sam.domain.SamWarning;
import com.yu.sam.domain.SamWarningAssist;
import com.yu.sam.domain.SamWarningAssistRecord;
import com.yu.sam.mapper.SamWarningAssistMapper;
import com.yu.sam.mapper.SamWarningAssistRecordMapper;
import com.yu.sam.service.impl.SamWarningServiceImpl;
import com.yu.system.domain.SysTodo;
import com.yu.system.notify.TodoPushedEvent;
import com.yu.system.service.impl.SysConfigServiceImpl;
import com.yu.system.service.impl.SysNotifyServiceImpl;
import com.yu.system.service.impl.SysTodoServiceImpl;

/**
 * 学业预警帮扶任务服务单元测试（G5 覆盖率爬坡 · V6.49）。
 *
 * <p>纯 Mockito 隔离 Mapper、通知与待办服务，覆盖手工/自动派发、认领、跟踪、完结、
 * 关闭与删除七条链路，以及配置解析与通知异常兜底。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SamWarningAssistServiceImplTest {

    private static final Long ASSIST_ID = 300L;
    private static final Long WARNING_ID = 500L;
    private static final Long HELPER_ID = 9L;

    @Mock
    private SamWarningAssistMapper assistMapper;

    @Mock
    private SamWarningAssistRecordMapper recordMapper;

    @Mock
    private SamWarningServiceImpl samWarningService;

    @Mock
    private SysNotifyServiceImpl sysNotifyService;

    @Mock
    private SysTodoServiceImpl sysTodoService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private SysConfigServiceImpl configService;

    @InjectMocks
    private SamWarningAssistServiceImpl service;

    @BeforeEach
    void setUp() {
        when(configService.selectConfigByKey(anyString())).thenReturn(null);
        when(assistMapper.insertSamWarningAssist(any())).thenReturn(1);
        when(assistMapper.updateSamWarningAssist(any())).thenReturn(1);
        when(recordMapper.insertSamWarningAssistRecord(any())).thenReturn(1);
    }

    private SamWarningAssist assist(String status, Integer followCount) {
        SamWarningAssist assist = new SamWarningAssist();
        assist.setAssistId(ASSIST_ID);
        assist.setWarningId(WARNING_ID);
        assist.setStudentId(200L);
        assist.setStudentName("张三");
        assist.setStudentNo("S001");
        assist.setWarningLevel("1");
        assist.setHelperUserId(HELPER_ID);
        assist.setHelperName("李老师");
        assist.setAssistStatus(status);
        assist.setFollowCount(followCount);
        return assist;
    }

    private SamWarning warning(Long warningId, String level) {
        SamWarning warning = new SamWarning();
        warning.setWarningId(warningId);
        warning.setStudentId(200L);
        warning.setSemesterId(3L);
        warning.setWarningType("1");
        warning.setWarningLevel(level);
        return warning;
    }

    private void cfg(String key, String value) {
        when(configService.selectConfigByKey(key)).thenReturn(value);
    }

    @Test
    @DisplayName("详情：任务不存在不查跟踪记录；存在则装配记录")
    void selectDetail() {
        when(assistMapper.selectSamWarningAssistByAssistId(1L)).thenReturn(null);
        assertNull(service.selectSamWarningAssistByAssistId(1L));
        verify(recordMapper, never()).selectByAssistId(any());

        when(assistMapper.selectSamWarningAssistByAssistId(ASSIST_ID)).thenReturn(assist("0", 0));
        when(recordMapper.selectByAssistId(ASSIST_ID)).thenReturn(Collections.singletonList(new SamWarningAssistRecord()));
        assertNotNull(service.selectSamWarningAssistByAssistId(ASSIST_ID).getRecords());
    }

    @Test
    @DisplayName("列表查询直通 Mapper")
    void selectList() {
        SamWarningAssist query = new SamWarningAssist();
        when(assistMapper.selectSamWarningAssistList(query)).thenReturn(Collections.singletonList(assist("0", 0)));
        assertEquals(1, service.selectSamWarningAssistList(query).size());
    }

    @Test
    @DisplayName("手工派发：补齐默认状态/跟踪次数并推送站内信与待办")
    void dispatchDefaultsAndNotify() {
        SamWarningAssist assist = new SamWarningAssist();
        assist.setAssistId(ASSIST_ID);
        assist.setHelperUserId(HELPER_ID);
        assist.setStudentName("张三");
        assist.setStudentNo("S001");
        assist.setWarningLevel("2");

        assertEquals(1, service.dispatch(assist));

        assertEquals("0", assist.getAssistStatus());
        assertEquals(Integer.valueOf(0), assist.getFollowCount());
        assertNotNull(assist.getCreateTime());
        verify(sysNotifyService).notifyUserSite(eq(HELPER_ID), eq("0"), anyString(), anyString(), eq("warningAssist"), eq(ASSIST_ID));
        verify(eventPublisher).publishEvent(any(TodoPushedEvent.class));
    }

    @Test
    @DisplayName("手工派发：帮扶人为空不通知；通知异常被吞掉不影响落库")
    void dispatchNotifyBranches() {
        SamWarningAssist noHelper = new SamWarningAssist();
        noHelper.setAssistId(ASSIST_ID);
        assertEquals(1, service.dispatch(noHelper));
        verify(sysNotifyService, never()).notifyUserSite(any(), anyString(), anyString(), anyString(), anyString(), any());

        SamWarningAssist withHelper = new SamWarningAssist();
        withHelper.setAssistId(ASSIST_ID);
        withHelper.setHelperUserId(HELPER_ID);
        doThrow(new RuntimeException("notify down")).when(sysNotifyService)
                .notifyUserSite(any(), anyString(), anyString(), anyString(), anyString(), any());
        assertEquals(1, service.dispatch(withHelper));
        verify(eventPublisher, never()).publishEvent(any(TodoPushedEvent.class));
    }

    @Test
    @DisplayName("自动派发：预警为空/无 ID、开关关闭、级别不足、已派发均返回空")
    void autoDispatchGates() {
        assertNull(service.autoDispatch(null, "张三", "S001"));
        assertNull(service.autoDispatch(new SamWarning(), "张三", "S001"));

        cfg("sam.warning.assist.auto", "false");
        assertNull(service.autoDispatch(warning(WARNING_ID, "2"), "张三", "S001"));

        cfg("sam.warning.assist.auto", "true");
        cfg("sam.warning.assist.minLevel", "2");
        assertNull(service.autoDispatch(warning(WARNING_ID, "1"), "张三", "S001"));

        cfg("sam.warning.assist.minLevel", "1");
        SamWarningAssist existing = assist("0", 0);
        when(assistMapper.selectByWarningId(WARNING_ID)).thenReturn(existing);
        assertSame(existing, service.autoDispatch(warning(WARNING_ID, "1"), "张三", "S001"));
        verify(assistMapper, never()).insertSamWarningAssist(any());
    }

    @Test
    @DisplayName("自动派发：配置齐备时建档并推送，帮扶人取配置值且名称去空格")
    void autoDispatchSuccess() {
        cfg("sam.warning.assist.auto", "TRUE");
        cfg("sam.warning.assist.minLevel", "1");
        cfg("sam.warning.assist.helperUserId", "77");
        cfg("sam.warning.assist.helperName", "  李老师  ");
        when(assistMapper.selectByWarningId(WARNING_ID)).thenReturn(null);

        SamWarningAssist result = service.autoDispatch(warning(WARNING_ID, "2"), "张三", "S001");

        assertNotNull(result);
        assertEquals(WARNING_ID, result.getWarningId());
        assertEquals(Long.valueOf(200L), result.getStudentId());
        assertEquals(Long.valueOf(77L), result.getHelperUserId());
        assertEquals("李老师", result.getHelperName());
        assertEquals("0", result.getAssistStatus());
        assertEquals(Integer.valueOf(0), result.getFollowCount());
        assertEquals("system", result.getCreateBy());
        assertNotNull(result.getCreateTime());
        verify(assistMapper).insertSamWarningAssist(result);
        verify(sysNotifyService).notifyUserSite(eq(77L), eq("0"), anyString(), anyString(), eq("warningAssist"), any());
    }

    @Test
    @DisplayName("自动派发：非法配置回退默认值，帮扶人回落超级管理员")
    void autoDispatchConfigFallback() {
        cfg("sam.warning.assist.auto", "true");
        cfg("sam.warning.assist.minLevel", "abc");
        cfg("sam.warning.assist.helperUserId", "not-a-number");
        when(assistMapper.selectByWarningId(WARNING_ID)).thenReturn(null);

        SamWarningAssist result = service.autoDispatch(warning(WARNING_ID, "0"), "张三", "S001");

        assertNull(result);
        verify(assistMapper, never()).insertSamWarningAssist(any());

        cfg("sam.warning.assist.minLevel", "");
        SamWarningAssist success = service.autoDispatch(warning(WARNING_ID, "1"), "张三", "S001");
        assertNotNull(success);
        assertEquals(Long.valueOf(1L), success.getHelperUserId());
        assertNull(success.getHelperName());
    }

    @Test
    @DisplayName("认领：任务不存在或非待认领拒绝")
    void claimValidation() {
        when(assistMapper.selectSamWarningAssistByAssistId(ASSIST_ID)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.claim(ASSIST_ID, HELPER_ID, "李老师"));

        when(assistMapper.selectSamWarningAssistByAssistId(ASSIST_ID)).thenReturn(assist("1", 0));
        assertThrows(ServiceException.class, () -> service.claim(ASSIST_ID, HELPER_ID, "李老师"));
    }

    @Test
    @DisplayName("认领：待认领任务置帮扶中，指定帮扶人时一并覆盖")
    void claimSuccess() {
        when(assistMapper.selectSamWarningAssistByAssistId(ASSIST_ID)).thenReturn(assist("0", 0));
        assertEquals(1, service.claim(ASSIST_ID, 77L, "王老师"));

        ArgumentCaptor<SamWarningAssist> captor = ArgumentCaptor.forClass(SamWarningAssist.class);
        verify(assistMapper).updateSamWarningAssist(captor.capture());
        assertEquals("1", captor.getValue().getAssistStatus());
        assertEquals(Long.valueOf(77L), captor.getValue().getHelperUserId());
        assertEquals("王老师", captor.getValue().getHelperName());
        assertNotNull(captor.getValue().getClaimTime());
        assertNotNull(captor.getValue().getUpdateTime());
    }

    @Test
    @DisplayName("认领：未指定帮扶人时保留原负责人")
    void claimWithoutHelper() {
        when(assistMapper.selectSamWarningAssistByAssistId(ASSIST_ID)).thenReturn(assist("0", 0));
        service.claim(ASSIST_ID, null, null);

        ArgumentCaptor<SamWarningAssist> captor = ArgumentCaptor.forClass(SamWarningAssist.class);
        verify(assistMapper).updateSamWarningAssist(captor.capture());
        assertNull(captor.getValue().getHelperUserId());
        assertNull(captor.getValue().getHelperName());
    }

    @Test
    @DisplayName("跟踪：任务不存在、已完结或已关闭均拒绝")
    void followValidation() {
        when(assistMapper.selectSamWarningAssistByAssistId(ASSIST_ID)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.follow(ASSIST_ID, new SamWarningAssistRecord()));

        when(assistMapper.selectSamWarningAssistByAssistId(ASSIST_ID)).thenReturn(assist("2", 1));
        assertThrows(ServiceException.class, () -> service.follow(ASSIST_ID, new SamWarningAssistRecord()));

        when(assistMapper.selectSamWarningAssistByAssistId(ASSIST_ID)).thenReturn(assist("3", 1));
        assertThrows(ServiceException.class, () -> service.follow(ASSIST_ID, new SamWarningAssistRecord()));
    }

    @Test
    @DisplayName("跟踪：待认领首次跟踪自动进入帮扶中并累加次数")
    void followPendingSuccess() {
        when(assistMapper.selectSamWarningAssistByAssistId(ASSIST_ID)).thenReturn(assist("0", null));
        SamWarningAssistRecord record = new SamWarningAssistRecord();

        assertEquals(1, service.follow(ASSIST_ID, record));

        assertNotNull(record.getFollowTime());
        assertNotNull(record.getCreateTime());
        ArgumentCaptor<SamWarningAssist> captor = ArgumentCaptor.forClass(SamWarningAssist.class);
        verify(assistMapper).updateSamWarningAssist(captor.capture());
        assertEquals(Integer.valueOf(1), captor.getValue().getFollowCount());
        assertEquals("1", captor.getValue().getAssistStatus());
        assertEquals(record.getFollowTime(), captor.getValue().getLastFollowTime());
    }

    @Test
    @DisplayName("跟踪：帮扶中任务累加次数且不改变状态，保留已填跟踪时间")
    void followActiveSuccess() {
        when(assistMapper.selectSamWarningAssistByAssistId(ASSIST_ID)).thenReturn(assist("1", 2));
        SamWarningAssistRecord record = new SamWarningAssistRecord();
        Date followTime = new Date(1700000000000L);
        record.setFollowTime(followTime);

        service.follow(ASSIST_ID, record);

        ArgumentCaptor<SamWarningAssist> captor = ArgumentCaptor.forClass(SamWarningAssist.class);
        verify(assistMapper).updateSamWarningAssist(captor.capture());
        assertEquals(Integer.valueOf(3), captor.getValue().getFollowCount());
        assertNull(captor.getValue().getAssistStatus());
        assertEquals(followTime, captor.getValue().getLastFollowTime());
    }

    @Test
    @DisplayName("完结：回写完成状态并按开关联动解除预警")
    void finishWithResolve() {
        when(assistMapper.selectSamWarningAssistByAssistId(ASSIST_ID)).thenReturn(assist("1", 2));
        SysTodo matched = new SysTodo();
        matched.setTodoId(7L);
        matched.setStatus("0");
        matched.setBusinessId(ASSIST_ID);
        SysTodo done = new SysTodo();
        done.setTodoId(8L);
        done.setStatus("1");
        done.setBusinessId(ASSIST_ID);
        SysTodo other = new SysTodo();
        other.setTodoId(9L);
        other.setStatus("0");
        other.setBusinessId(999L);
        when(sysTodoService.selectTodoList(any())).thenReturn(Arrays.asList(matched, done, other));

        assertEquals(1, service.finish(ASSIST_ID, "帮扶完成", true));

        ArgumentCaptor<SamWarningAssist> updCaptor = ArgumentCaptor.forClass(SamWarningAssist.class);
        verify(assistMapper).updateSamWarningAssist(updCaptor.capture());
        assertEquals("2", updCaptor.getValue().getAssistStatus());
        assertEquals("帮扶完成", updCaptor.getValue().getFinishRemark());
        assertNotNull(updCaptor.getValue().getFinishTime());

        ArgumentCaptor<SamWarning> warningCaptor = ArgumentCaptor.forClass(SamWarning.class);
        verify(samWarningService).updateSamWarning(warningCaptor.capture());
        assertEquals("1", warningCaptor.getValue().getIsResolved());
        assertEquals("帮扶完成", warningCaptor.getValue().getResolveRemark());
        assertNotNull(warningCaptor.getValue().getResolveDate());
        verify(sysTodoService).completeTodo(7L, HELPER_ID);
        verify(sysTodoService, never()).completeTodo(eq(8L), any());
        verify(sysTodoService, never()).completeTodo(eq(9L), any());
    }

    @Test
    @DisplayName("完结：备注为空用默认解除说明；不解除预警或预警为空时不联动")
    void finishResolveBranches() {
        when(assistMapper.selectSamWarningAssistByAssistId(ASSIST_ID)).thenReturn(assist("1", 1));
        service.finish(ASSIST_ID, "  ", true);
        ArgumentCaptor<SamWarning> captor = ArgumentCaptor.forClass(SamWarning.class);
        verify(samWarningService).updateSamWarning(captor.capture());
        assertEquals("帮扶任务已完成，自动解除预警", captor.getValue().getResolveRemark());

        service.finish(ASSIST_ID, "不解除", false);
        verify(samWarningService, times(1)).updateSamWarning(any());

        SamWarningAssist noWarning = assist("1", 1);
        noWarning.setWarningId(null);
        when(assistMapper.selectSamWarningAssistByAssistId(ASSIST_ID)).thenReturn(noWarning);
        service.finish(ASSIST_ID, "无预警", true);
        verify(samWarningService, times(1)).updateSamWarning(any());
    }

    @Test
    @DisplayName("完结：帮扶人为空跳过待办核销，查询异常被吞掉")
    void finishTodoBranches() {
        SamWarningAssist noHelper = assist("1", 1);
        noHelper.setHelperUserId(null);
        when(assistMapper.selectSamWarningAssistByAssistId(ASSIST_ID)).thenReturn(noHelper);
        assertEquals(1, service.finish(ASSIST_ID, "完成", false));
        verify(sysTodoService, never()).selectTodoList(any());

        when(assistMapper.selectSamWarningAssistByAssistId(ASSIST_ID)).thenReturn(assist("1", 1));
        when(sysTodoService.selectTodoList(any())).thenThrow(new RuntimeException("db down"));
        assertEquals(1, service.finish(ASSIST_ID, "完成", false));
    }

    @Test
    @DisplayName("完结/关闭：任务不存在拒绝")
    void finishAndCloseValidation() {
        when(assistMapper.selectSamWarningAssistByAssistId(ASSIST_ID)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.finish(ASSIST_ID, "完成", false));
        assertThrows(ServiceException.class, () -> service.closeAssist(ASSIST_ID, "关闭"));
    }

    @Test
    @DisplayName("关闭：置已关闭并办结待办")
    void closeSuccess() {
        when(assistMapper.selectSamWarningAssistByAssistId(ASSIST_ID)).thenReturn(assist("1", 1));
        SysTodo matched = new SysTodo();
        matched.setTodoId(7L);
        matched.setStatus("0");
        matched.setBusinessId(ASSIST_ID);
        when(sysTodoService.selectTodoList(any())).thenReturn(Collections.singletonList(matched));

        assertEquals(1, service.closeAssist(ASSIST_ID, "关闭原因"));

        ArgumentCaptor<SamWarningAssist> captor = ArgumentCaptor.forClass(SamWarningAssist.class);
        verify(assistMapper).updateSamWarningAssist(captor.capture());
        assertEquals("3", captor.getValue().getAssistStatus());
        assertEquals("关闭原因", captor.getValue().getFinishRemark());
        verify(sysTodoService).completeTodo(7L, HELPER_ID);
    }

    @Test
    @DisplayName("删除：先删跟踪记录再删任务")
    void delete() {
        Long[] ids = { ASSIST_ID, 301L };
        when(assistMapper.deleteSamWarningAssistByAssistIds(ids)).thenReturn(2);

        assertEquals(2, service.deleteSamWarningAssistByAssistIds(ids));
        verify(recordMapper).deleteByAssistIds(ids);
        verify(assistMapper).deleteSamWarningAssistByAssistIds(ids);
    }

    @Test
    @DisplayName("通知文案：级别映射与学号兜底")
    void notifyContentBranches() {
        SamWarningAssist level2 = new SamWarningAssist();
        level2.setAssistId(ASSIST_ID);
        level2.setHelperUserId(HELPER_ID);
        level2.setStudentName(null);
        level2.setStudentNo("S001");
        level2.setWarningLevel("2");
        service.dispatch(level2);

        SamWarningAssist level1 = new SamWarningAssist();
        level1.setAssistId(ASSIST_ID);
        level1.setHelperUserId(HELPER_ID);
        level1.setStudentName("张三");
        level1.setWarningLevel("1");
        service.dispatch(level1);

        SamWarningAssist normal = new SamWarningAssist();
        normal.setAssistId(ASSIST_ID);
        normal.setHelperUserId(HELPER_ID);
        normal.setWarningLevel("0");
        service.dispatch(normal);

        ArgumentCaptor<String> titleCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> contentCaptor = ArgumentCaptor.forClass(String.class);
        verify(sysNotifyService, times(3)).notifyUserSite(eq(HELPER_ID), eq("0"),
                titleCaptor.capture(), contentCaptor.capture(), eq("warningAssist"), any());
        assertTrue(titleCaptor.getAllValues().get(0).contains("学号S001"));
        assertTrue(contentCaptor.getAllValues().get(0).contains("高危"));
        assertTrue(contentCaptor.getAllValues().get(1).contains("严重"));
        assertTrue(contentCaptor.getAllValues().get(2).contains("一般"));
    }
}
