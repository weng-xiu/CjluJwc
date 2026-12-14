package com.yu.sam.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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
import java.util.HashMap;
import java.util.List;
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
import org.springframework.context.ApplicationEventPublisher;

import com.yu.common.exception.ServiceException;
import com.yu.sam.domain.SamGraduationProcedure;
import com.yu.sam.domain.SamProcedureItem;
import com.yu.sam.domain.SamProcedureStep;
import com.yu.sam.mapper.SamGraduationProcedureMapper;
import com.yu.sam.mapper.SamProcedureItemMapper;
import com.yu.sam.mapper.SamProcedureStepMapper;
import com.yu.system.domain.SysMessage;
import com.yu.system.notify.MessagePushedEvent;
import com.yu.system.facade.SystemCollaborationFacade;

/**
 * 毕业离校手续服务单元测试（G5 覆盖率爬坡 · V6.51）。
 *
 * <p>纯 Mockito 隔离三个 Mapper 与通知服务，覆盖明细办理、自动判定、状态重算、
 * 旧四列回写、首次办结通知与异常兜底。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SamGraduationProcedureServiceImplTest {

    private static final Long PROCEDURE_ID = 100L;
    private static final Long STUDENT_ID = 200L;
    private static final Long STEP_ID = 5L;

    @Mock
    private SamGraduationProcedureMapper samGraduationProcedureMapper;

    @Mock
    private SamProcedureStepMapper samProcedureStepMapper;

    @Mock
    private SamProcedureItemMapper samProcedureItemMapper;

    @Mock
    private SystemCollaborationFacade sysMessageService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private SamGraduationProcedureServiceImpl service;

    @BeforeEach
    void setUp() {
        when(samGraduationProcedureMapper.updateSamGraduationProcedure(any())).thenReturn(1);
        when(samGraduationProcedureMapper.insertSamGraduationProcedure(any())).thenReturn(1);
    }

    private SamGraduationProcedure procedure(String status, String updateBy) {
        SamGraduationProcedure procedure = new SamGraduationProcedure();
        procedure.setProcedureId(PROCEDURE_ID);
        procedure.setStudentId(STUDENT_ID);
        procedure.setProcedureStatus(status);
        procedure.setUpdateBy(updateBy);
        return procedure;
    }

    private SamProcedureStep step(String key, String required, String autoCheckType) {
        SamProcedureStep step = new SamProcedureStep();
        step.setStepId(STEP_ID);
        step.setStepKey(key);
        step.setRequiredFlag(required);
        step.setAutoCheckType(autoCheckType);
        return step;
    }

    private SamProcedureItem item(Long itemId, String status, String stepKey) {
        SamProcedureItem item = new SamProcedureItem();
        item.setItemId(itemId);
        item.setItemStatus(status);
        item.setStepKey(stepKey);
        return item;
    }

    @Test
    @DisplayName("基础 CRUD 直通 Mapper，新增/修改补齐时间戳")
    void crudDelegates() {
        when(samGraduationProcedureMapper.selectSamGraduationProcedureByProcedureId(PROCEDURE_ID))
                .thenReturn(procedure("0", "admin"));
        when(samGraduationProcedureMapper.selectSamGraduationProcedureList(any()))
                .thenReturn(Collections.singletonList(procedure("0", "admin")));
        when(samGraduationProcedureMapper.deleteSamGraduationProcedureByProcedureId(PROCEDURE_ID)).thenReturn(1);
        when(samGraduationProcedureMapper.deleteSamGraduationProcedureByProcedureIds(any())).thenReturn(2);

        assertNotNull(service.selectSamGraduationProcedureByProcedureId(PROCEDURE_ID));
        assertEquals(1, service.selectSamGraduationProcedureList(new SamGraduationProcedure()).size());

        SamGraduationProcedure insert = new SamGraduationProcedure();
        assertEquals(1, service.insertSamGraduationProcedure(insert));
        assertNotNull(insert.getCreateTime());

        SamGraduationProcedure update = new SamGraduationProcedure();
        assertEquals(1, service.updateSamGraduationProcedure(update));
        assertNotNull(update.getUpdateTime());

        assertEquals(1, service.deleteSamGraduationProcedureByProcedureId(PROCEDURE_ID));
        assertEquals(2, service.deleteSamGraduationProcedureByProcedureIds(new Long[] { PROCEDURE_ID, 101L }));
    }

    @Test
    @DisplayName("初始化手续：生成记录后按启用环节补齐明细")
    void initProcedures() {
        when(samGraduationProcedureMapper.initProceduresForGraduates(STUDENT_ID, "admin")).thenReturn(2);

        assertEquals(2, service.initProcedures(STUDENT_ID, "admin"));
        verify(samProcedureItemMapper).initItemsForProcedures(STUDENT_ID);
    }

    @Test
    @DisplayName("明细列表直通 Mapper")
    void listItems() {
        when(samProcedureItemMapper.selectItemsByProcedureId(PROCEDURE_ID))
                .thenReturn(Collections.singletonList(item(1L, "0", "LIBRARY")));
        assertEquals(1, service.listItems(PROCEDURE_ID).size());
    }

    @Test
    @DisplayName("勾选明细：手续不存在拒绝")
    void toggleMissingProcedure() {
        when(samGraduationProcedureMapper.selectSamGraduationProcedureByProcedureId(PROCEDURE_ID)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.toggleItem(PROCEDURE_ID, STEP_ID, true, "admin"));
    }

    @Test
    @DisplayName("勾选完成：写办理明细、全办结置完成并首次通知学生")
    void toggleDoneCompletesAndNotifies() {
        SamGraduationProcedure current = procedure("1", "admin");
        SamGraduationProcedure before = procedure("1", "admin");
        SamGraduationProcedure notifyProc = procedure("2", "admin");
        when(samGraduationProcedureMapper.selectSamGraduationProcedureByProcedureId(PROCEDURE_ID))
                .thenReturn(current, before, notifyProc);
        when(samProcedureItemMapper.selectItemsByProcedureId(PROCEDURE_ID))
                .thenReturn(Collections.singletonList(item(1L, "1", "LIBRARY")));
        when(samProcedureStepMapper.selectActiveSteps())
                .thenReturn(Collections.singletonList(step("LIBRARY", "1", "NONE")));
        when(samProcedureItemMapper.selectStudentUserId(STUDENT_ID)).thenReturn(9L);

        assertEquals(1, service.toggleItem(PROCEDURE_ID, STEP_ID, true, "admin"));

        verify(samProcedureItemMapper).upsertItemDone(eq(PROCEDURE_ID), eq(STUDENT_ID), eq(STEP_ID), eq("0"),
                eq("admin"), any(Date.class));

        ArgumentCaptor<SamGraduationProcedure> updateCaptor = ArgumentCaptor.forClass(SamGraduationProcedure.class);
        verify(samGraduationProcedureMapper).updateSamGraduationProcedure(updateCaptor.capture());
        SamGraduationProcedure update = updateCaptor.getValue();
        assertEquals("2", update.getProcedureStatus());
        assertNotNull(update.getCompleteDate());
        assertEquals("1", update.getLibraryCleared());
        assertEquals("0", update.getFinanceCleared());
        assertEquals("0", update.getDormitoryCleared());
        assertEquals("0", update.getCardReturned());
        assertNotNull(update.getUpdateTime());

        ArgumentCaptor<MessagePushedEvent> eventCaptor = ArgumentCaptor.forClass(MessagePushedEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        SysMessage msg = eventCaptor.getValue().getMessage();
        assertEquals(Long.valueOf(9L), msg.getReceiverId());
        assertEquals("graduationProcedure", msg.getBusinessType());
        assertEquals(PROCEDURE_ID, msg.getBusinessId());
        assertEquals("admin", msg.getCreateBy());
    }

    @Test
    @DisplayName("勾选完成：已是完成状态不重复通知")
    void toggleDoneAlreadyCompleted() {
        when(samGraduationProcedureMapper.selectSamGraduationProcedureByProcedureId(PROCEDURE_ID))
                .thenReturn(procedure("2", "admin"), procedure("2", "admin"));
        when(samProcedureItemMapper.selectItemsByProcedureId(PROCEDURE_ID))
                .thenReturn(Collections.singletonList(item(1L, "1", "LIBRARY")));
        when(samProcedureStepMapper.selectActiveSteps())
                .thenReturn(Collections.singletonList(step("LIBRARY", "1", "NONE")));

        service.toggleItem(PROCEDURE_ID, STEP_ID, true, "admin");

        verify(samGraduationProcedureMapper, times(2))
                .selectSamGraduationProcedureByProcedureId(PROCEDURE_ID);
        verify(eventPublisher, never()).publishEvent(any(MessagePushedEvent.class));
    }

    @Test
    @DisplayName("取消勾选：已有明细回写未办理状态")
    void toggleUndoneWithItem() {
        when(samGraduationProcedureMapper.selectSamGraduationProcedureByProcedureId(PROCEDURE_ID))
                .thenReturn(procedure("1", "admin"), procedure("1", "admin"));
        when(samProcedureItemMapper.selectItemsByProcedureId(PROCEDURE_ID)).thenReturn(Collections.emptyList());
        when(samProcedureStepMapper.selectActiveSteps()).thenReturn(Collections.emptyList());
        SamProcedureItem existing = item(55L, "1", "LIBRARY");
        when(samProcedureItemMapper.selectItemByProcedureAndStep(PROCEDURE_ID, STEP_ID)).thenReturn(existing);

        assertEquals(1, service.toggleItem(PROCEDURE_ID, STEP_ID, false, "admin"));

        ArgumentCaptor<SamProcedureItem> itemCaptor = ArgumentCaptor.forClass(SamProcedureItem.class);
        verify(samProcedureItemMapper).updateSamProcedureItem(itemCaptor.capture());
        assertEquals(Long.valueOf(55L), itemCaptor.getValue().getItemId());
        assertEquals("0", itemCaptor.getValue().getItemStatus());
        assertEquals("0", itemCaptor.getValue().getCheckType());
        assertEquals("admin", itemCaptor.getValue().getCheckBy());
        assertNotNull(itemCaptor.getValue().getUpdateTime());
    }

    @Test
    @DisplayName("取消勾选：无明细时不更新明细，但状态照常重算")
    void toggleUndoneWithoutItem() {
        when(samGraduationProcedureMapper.selectSamGraduationProcedureByProcedureId(PROCEDURE_ID))
                .thenReturn(procedure("0", "admin"), procedure("0", "admin"));
        when(samProcedureItemMapper.selectItemsByProcedureId(PROCEDURE_ID)).thenReturn(Collections.emptyList());
        when(samProcedureStepMapper.selectActiveSteps()).thenReturn(Collections.emptyList());
        when(samProcedureItemMapper.selectItemByProcedureAndStep(PROCEDURE_ID, STEP_ID)).thenReturn(null);

        assertEquals(1, service.toggleItem(PROCEDURE_ID, STEP_ID, false, "admin"));

        verify(samProcedureItemMapper, never()).updateSamProcedureItem(any());
        ArgumentCaptor<SamGraduationProcedure> captor = ArgumentCaptor.forClass(SamGraduationProcedure.class);
        verify(samGraduationProcedureMapper).updateSamGraduationProcedure(captor.capture());
        assertEquals("0", captor.getValue().getProcedureStatus());
    }

    @Test
    @DisplayName("状态重算：部分必办完成置办理中并回写旧列")
    void recomputePartial() {
        when(samGraduationProcedureMapper.selectSamGraduationProcedureByProcedureId(PROCEDURE_ID))
                .thenReturn(procedure("0", "admin"), procedure("0", "admin"));
        when(samProcedureItemMapper.selectItemsByProcedureId(PROCEDURE_ID))
                .thenReturn(Collections.singletonList(item(1L, "1", "FINANCE")));
        when(samProcedureStepMapper.selectActiveSteps())
                .thenReturn(Arrays.asList(step("LIBRARY", "1", "NONE"), step("FINANCE", "1", "NONE")));

        service.toggleItem(PROCEDURE_ID, STEP_ID, false, "admin");

        ArgumentCaptor<SamGraduationProcedure> captor = ArgumentCaptor.forClass(SamGraduationProcedure.class);
        verify(samGraduationProcedureMapper).updateSamGraduationProcedure(captor.capture());
        assertEquals("1", captor.getValue().getProcedureStatus());
        assertEquals("0", captor.getValue().getLibraryCleared());
        assertEquals("1", captor.getValue().getFinanceCleared());
        assertNull(captor.getValue().getCompleteDate());
        verify(eventPublisher, never()).publishEvent(any(MessagePushedEvent.class));
    }

    @Test
    @DisplayName("状态重算：全未办置未办理；无启用环节但有已办置办理中")
    void recomputeNoneAndNoSteps() {
        when(samGraduationProcedureMapper.selectSamGraduationProcedureByProcedureId(PROCEDURE_ID))
                .thenReturn(procedure("1", "admin"), procedure("1", "admin"));
        when(samProcedureItemMapper.selectItemsByProcedureId(PROCEDURE_ID))
                .thenReturn(Collections.singletonList(item(1L, "0", "LIBRARY")));
        when(samProcedureStepMapper.selectActiveSteps())
                .thenReturn(Collections.singletonList(step("LIBRARY", "1", "NONE")));

        service.toggleItem(PROCEDURE_ID, STEP_ID, false, "admin");
        ArgumentCaptor<SamGraduationProcedure> noneCaptor = ArgumentCaptor.forClass(SamGraduationProcedure.class);
        verify(samGraduationProcedureMapper).updateSamGraduationProcedure(noneCaptor.capture());
        assertEquals("0", noneCaptor.getValue().getProcedureStatus());

        when(samGraduationProcedureMapper.selectSamGraduationProcedureByProcedureId(PROCEDURE_ID))
                .thenReturn(procedure("0", "admin"), procedure("0", "admin"));
        when(samProcedureItemMapper.selectItemsByProcedureId(PROCEDURE_ID))
                .thenReturn(Collections.singletonList(item(1L, "1", "CARD")));
        when(samProcedureStepMapper.selectActiveSteps()).thenReturn(Collections.emptyList());

        service.toggleItem(PROCEDURE_ID, STEP_ID, false, "admin");
        ArgumentCaptor<SamGraduationProcedure> anyDoneCaptor = ArgumentCaptor.forClass(SamGraduationProcedure.class);
        verify(samGraduationProcedureMapper, times(2)).updateSamGraduationProcedure(anyDoneCaptor.capture());
        assertEquals("1", anyDoneCaptor.getAllValues().get(1).getProcedureStatus());
        assertEquals("1", anyDoneCaptor.getAllValues().get(1).getCardReturned());
    }

    @Test
    @DisplayName("自动判定：无启用环节直接返回 0")
    void autoCheckNoSteps() {
        when(samProcedureStepMapper.selectActiveSteps()).thenReturn(Collections.emptyList());
        assertEquals(0, service.autoCheck(STUDENT_ID, "admin"));
        verify(samProcedureItemMapper, never()).selectAutoCheckStudentIds(anyString(), any());
    }

    @Test
    @DisplayName("自动判定：手动登记、NONE、自定义 legacy 环节均跳过")
    void autoCheckSkipsManualAndUnknownLegacy() {
        when(samProcedureStepMapper.selectActiveSteps()).thenReturn(Arrays.asList(
                step("A", "1", null),
                step("B", "1", "  "),
                step("C", "1", "NONE"),
                step("CUSTOM", "1", "LEGACY")));

        assertEquals(0, service.autoCheck(STUDENT_ID, "admin"));
        verify(samProcedureItemMapper, never()).selectAutoCheckStudentIds(anyString(), any());
    }

    @Test
    @DisplayName("自动判定：legacy 命中学生并过滤非本人/非法ID，重算受影响手续")
    void autoCheckLegacySuccess() {
        when(samProcedureStepMapper.selectActiveSteps())
                .thenReturn(Collections.singletonList(step("LIBRARY", "1", "LEGACY")));
        when(samProcedureItemMapper.selectAutoCheckStudentIds("LEGACY", "library_cleared"))
                .thenReturn(Arrays.asList(1L, 2L));
        Map<String, Object> matched = new HashMap<>();
        matched.put("procedureId", PROCEDURE_ID);
        matched.put("studentId", STUDENT_ID);
        Map<String, Object> noPid = new HashMap<>();
        noPid.put("procedureId", null);
        noPid.put("studentId", STUDENT_ID);
        Map<String, Object> otherStudent = new HashMap<>();
        otherStudent.put("procedureId", 101L);
        otherStudent.put("studentId", 999L);
        Map<String, Object> badPid = new HashMap<>();
        badPid.put("procedureId", "abc");
        badPid.put("studentId", STUDENT_ID);
        when(samProcedureItemMapper.selectProcedureIdsByStudents(any()))
                .thenReturn(Arrays.asList(matched, noPid, otherStudent, badPid));
        when(samGraduationProcedureMapper.selectSamGraduationProcedureByProcedureId(PROCEDURE_ID))
                .thenReturn(procedure("0", "admin"));
        when(samProcedureItemMapper.selectItemsByProcedureId(PROCEDURE_ID)).thenReturn(Collections.emptyList());

        assertEquals(1, service.autoCheck(STUDENT_ID, "admin"));

        verify(samProcedureItemMapper).upsertItemDone(eq(PROCEDURE_ID), eq(STUDENT_ID), eq(STEP_ID), eq("1"),
                eq("auto:LEGACY"), any(Date.class));
        verify(samGraduationProcedureMapper).updateSamGraduationProcedure(any());
    }

    @Test
    @DisplayName("自动判定：非 legacy 数据源按列名断言，数字/字符串 ID 均可解析")
    void autoCheckNonLegacy() {
        when(samProcedureStepMapper.selectActiveSteps())
                .thenReturn(Collections.singletonList(step("ITEM", "0", "ITEM")));
        when(samProcedureItemMapper.selectAutoCheckStudentIds("ITEM", null)).thenReturn(Collections.singletonList(1L));
        Map<String, Object> matched = new HashMap<>();
        matched.put("procedureId", PROCEDURE_ID);
        matched.put("studentId", String.valueOf(STUDENT_ID));
        Map<String, Object> bad = new HashMap<>();
        bad.put("procedureId", "abc");
        bad.put("studentId", STUDENT_ID);
        when(samProcedureItemMapper.selectProcedureIdsByStudents(any())).thenReturn(Arrays.asList(matched, bad));
        when(samGraduationProcedureMapper.selectSamGraduationProcedureByProcedureId(PROCEDURE_ID))
                .thenReturn(procedure("0", "admin"));
        when(samProcedureItemMapper.selectItemsByProcedureId(PROCEDURE_ID)).thenReturn(Collections.emptyList());

        assertEquals(1, service.autoCheck(null, "admin"));

        verify(samProcedureItemMapper).upsertItemDone(eq(PROCEDURE_ID), eq(STUDENT_ID), eq(STEP_ID), eq("1"),
                eq("auto:ITEM"), any(Date.class));
    }

    @Test
    @DisplayName("自动判定：命中学生为空列表时跳过")
    void autoCheckEmptyStudents() {
        when(samProcedureStepMapper.selectActiveSteps())
                .thenReturn(Collections.singletonList(step("LIBRARY", "1", "LEGACY")));
        when(samProcedureItemMapper.selectAutoCheckStudentIds("LEGACY", "library_cleared"))
                .thenReturn(null);

        assertEquals(0, service.autoCheck(STUDENT_ID, "admin"));
        verify(samProcedureItemMapper, never()).upsertItemDone(any(), any(), any(), anyString(), anyString(), any());
    }

    @Test
    @DisplayName("统计总览：手续汇总为空时回填空 Map")
    void statOverview() {
        when(samGraduationProcedureMapper.statOverview()).thenReturn(null);
        when(samProcedureStepMapper.statProcedureSteps()).thenReturn(Collections.singletonList(Collections.singletonMap("step", "LIBRARY")));

        Map<String, Object> empty = service.statOverview();
        assertTrue(((Map<?, ?>) empty.get("procedure")).isEmpty());
        assertEquals(1, ((List<?>) empty.get("steps")).size());

        when(samGraduationProcedureMapper.statOverview()).thenReturn(Collections.singletonMap("total", 3));
        assertEquals(3, ((Map<?, ?>) service.statOverview().get("procedure")).get("total"));
    }

    @Test
    @DisplayName("办结通知：关联学生/账号缺失时静默跳过")
    void notifyCompletionMissingTargets() {
        when(samGraduationProcedureMapper.selectSamGraduationProcedureByProcedureId(PROCEDURE_ID))
                .thenReturn(procedure("1", "admin"), procedure("1", "admin"), null);
        when(samProcedureItemMapper.selectItemsByProcedureId(PROCEDURE_ID))
                .thenReturn(Collections.singletonList(item(1L, "1", "LIBRARY")));
        when(samProcedureStepMapper.selectActiveSteps())
                .thenReturn(Collections.singletonList(step("LIBRARY", "1", "NONE")));

        service.toggleItem(PROCEDURE_ID, STEP_ID, true, "admin");
        verify(eventPublisher, never()).publishEvent(any(MessagePushedEvent.class));

        SamGraduationProcedure noStudent = procedure("1", "admin");
        noStudent.setStudentId(null);
        when(samGraduationProcedureMapper.selectSamGraduationProcedureByProcedureId(PROCEDURE_ID))
                .thenReturn(procedure("1", "admin"), procedure("1", "admin"), noStudent);
        service.toggleItem(PROCEDURE_ID, STEP_ID, true, "admin");
        verify(eventPublisher, never()).publishEvent(any(MessagePushedEvent.class));

        when(samGraduationProcedureMapper.selectSamGraduationProcedureByProcedureId(PROCEDURE_ID))
                .thenReturn(procedure("1", "admin"), procedure("1", "admin"), procedure("2", "admin"));
        when(samProcedureItemMapper.selectStudentUserId(STUDENT_ID)).thenReturn(null);
        service.toggleItem(PROCEDURE_ID, STEP_ID, true, "admin");
        verify(eventPublisher, never()).publishEvent(any(MessagePushedEvent.class));
    }

    @Test
    @DisplayName("办结通知：发送异常被吞掉，createBy 为空回退 system")
    void notifyCompletionFailureAndFallbackCreator() {
        when(samGraduationProcedureMapper.selectSamGraduationProcedureByProcedureId(PROCEDURE_ID))
                .thenReturn(procedure("1", "admin"), procedure("1", "admin"), procedure("2", ""));
        when(samProcedureItemMapper.selectItemsByProcedureId(PROCEDURE_ID))
                .thenReturn(Collections.singletonList(item(1L, "1", "LIBRARY")));
        when(samProcedureStepMapper.selectActiveSteps())
                .thenReturn(Collections.singletonList(step("LIBRARY", "1", "NONE")));
        when(samProcedureItemMapper.selectStudentUserId(STUDENT_ID)).thenReturn(9L);
        doThrow(new RuntimeException("mq down")).when(eventPublisher).publishEvent(any(Object.class));

        assertEquals(1, service.toggleItem(PROCEDURE_ID, STEP_ID, true, "admin"));

        ArgumentCaptor<MessagePushedEvent> captor = ArgumentCaptor.forClass(MessagePushedEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        assertEquals("system", captor.getValue().getMessage().getCreateBy());
    }
}
