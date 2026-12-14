package com.yu.sam.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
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

import com.yu.common.monitor.BizMetrics;
import com.yu.sam.domain.SamWarning;
import com.yu.sam.domain.SamWarningRuleConfig;
import com.yu.sam.mapper.SamWarningDataMapper;
import com.yu.sam.mapper.SamWarningMapper;
import com.yu.sam.service.impl.SamWarningAssistServiceImpl;
import com.yu.sam.service.impl.SamWarningRuleConfigServiceImpl;
import com.yu.sam.service.impl.SamWarningServiceImpl;
import com.yu.system.facade.SystemCollaborationFacade;

/**
 * 学业预警生成引擎单元测试（G5 覆盖率爬坡 · V6.50）。
 *
 * <p>纯 Mockito 隔离规则配置、数据查询、通知与帮扶服务，覆盖 GPA/学分/出勤三类规则、
 * 综合预警合并、消息合并推送、批量分批与异常隔离。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AcademicWarningEngineTest {

    private static final Long STUDENT_ID = 1L;
    private static final Long SEMESTER_ID = 7L;

    @Mock
    private SamWarningServiceImpl samWarningService;

    @Mock
    private SamWarningRuleConfigServiceImpl warningRuleConfigService;

    @Mock
    private SamWarningDataMapper samWarningDataMapper;

    @Mock
    private SamWarningMapper samWarningMapper;

    @Mock
    private SystemCollaborationFacade sysNotifyService;

    @Mock
    private BizMetrics bizMetrics;

    @Mock
    private SamWarningAssistServiceImpl samWarningAssistService;

    @InjectMocks
    private AcademicWarningEngine engine;

    @BeforeEach
    void setUp() {
        when(warningRuleConfigService.selectEnabledRules()).thenReturn(Collections.emptyList());
    }

    private SamWarningRuleConfig rule(String code, String type, String level, String threshold, String template) {
        SamWarningRuleConfig rule = new SamWarningRuleConfig();
        rule.setRuleCode(code);
        rule.setWarningType(type);
        rule.setWarningLevel(level);
        rule.setThresholdValue(threshold);
        rule.setMessageTemplate(template);
        return rule;
    }

    private Map<String, Object> contact(Object userId, String name, String no) {
        Map<String, Object> contact = new HashMap<>();
        contact.put("userId", userId);
        contact.put("studentName", name);
        contact.put("studentNo", no);
        return contact;
    }

    @Test
    @DisplayName("无启用规则：清理旧预警后返回空列表，不查联系信息")
    void noRules() {
        List<SamWarning> warnings = engine.generateWarningsForStudent(STUDENT_ID, SEMESTER_ID);

        assertTrue(warnings.isEmpty());
        verify(samWarningMapper).deleteActiveWarningsByStudentAndSemester(STUDENT_ID, SEMESTER_ID);
        verify(samWarningService, never()).insertSamWarning(any());
        verifyNoInteractions(samWarningDataMapper);
    }

    @Test
    @DisplayName("GPA 规则：低于阈值触发并写入模板原因，同时埋点与自动派发")
    void gpaRuleTriggered() {
        SamWarningRuleConfig rule = rule("GPA_LOW", "1", "2", "2.5", "GPA {gpa} 低于 {threshold}");
        when(warningRuleConfigService.selectEnabledRules()).thenReturn(Collections.singletonList(rule));
        when(samWarningDataMapper.selectStudentGpa(STUDENT_ID, SEMESTER_ID)).thenReturn(2.0);
        when(samWarningDataMapper.selectStudentContact(STUDENT_ID)).thenReturn(null);

        List<SamWarning> warnings = engine.generateWarningsForStudent(STUDENT_ID, SEMESTER_ID);

        assertEquals(1, warnings.size());
        SamWarning warning = warnings.get(0);
        assertEquals("1", warning.getWarningType());
        assertEquals("2", warning.getWarningLevel());
        assertEquals("GPA 2.0 低于 2.5", warning.getWarningReason());
        verify(samWarningService).insertSamWarning(warning);
        verify(bizMetrics).recordWarning("1", "2");
        verify(samWarningAssistService).autoDispatch(eq(warning), eq(""), eq(""));
        verify(sysNotifyService, never()).notifyUser(anyLong(), anyString(), anyString(), anyString(), anyString(), any(), eq(true), eq(true));
    }

    @Test
    @DisplayName("GPA 规则：无成绩或达标不触发")
    void gpaRuleNotTriggered() {
        when(warningRuleConfigService.selectEnabledRules())
                .thenReturn(Collections.singletonList(rule("GPA_LOW", "1", "2", "2.5", "GPA {gpa}")));
        when(samWarningDataMapper.selectStudentGpa(STUDENT_ID, SEMESTER_ID)).thenReturn(null);
        assertTrue(engine.generateWarningsForStudent(STUDENT_ID, SEMESTER_ID).isEmpty());

        when(samWarningDataMapper.selectStudentGpa(STUDENT_ID, SEMESTER_ID)).thenReturn(3.0);
        assertTrue(engine.generateWarningsForStudent(STUDENT_ID, SEMESTER_ID).isEmpty());
    }

    @Test
    @DisplayName("学分规则：应修为空/0 不触发；学分比例低于阈值触发并替换三个占位符")
    void creditRule() {
        SamWarningRuleConfig rule = rule("CREDIT_LOW", "2", "1", "30%", "已获 {earned}/{required}，低于 {threshold}");
        when(warningRuleConfigService.selectEnabledRules()).thenReturn(Collections.singletonList(rule));
        when(samWarningDataMapper.selectStudentEarnedCredits(STUDENT_ID, SEMESTER_ID)).thenReturn(10.0);
        when(samWarningDataMapper.selectStudentRequiredCredits(STUDENT_ID, SEMESTER_ID)).thenReturn(null);
        assertTrue(engine.generateWarningsForStudent(STUDENT_ID, SEMESTER_ID).isEmpty());

        when(samWarningDataMapper.selectStudentRequiredCredits(STUDENT_ID, SEMESTER_ID)).thenReturn(0.0);
        assertTrue(engine.generateWarningsForStudent(STUDENT_ID, SEMESTER_ID).isEmpty());

        when(samWarningDataMapper.selectStudentRequiredCredits(STUDENT_ID, SEMESTER_ID)).thenReturn(40.0);
        List<SamWarning> warnings = engine.generateWarningsForStudent(STUDENT_ID, SEMESTER_ID);
        assertEquals(1, warnings.size());
        assertEquals("已获 10.0/40.0，低于 30%", warnings.get(0).getWarningReason());

        when(samWarningDataMapper.selectStudentEarnedCredits(STUDENT_ID, SEMESTER_ID)).thenReturn(20.0);
        assertTrue(engine.generateWarningsForStudent(STUDENT_ID, SEMESTER_ID).isEmpty());
    }

    @Test
    @DisplayName("出勤规则：不及格门数为空/0 不触发，达到阈值触发")
    void attendanceRule() {
        SamWarningRuleConfig rule = rule("ATTENDANCE_LOW", "4", "1", "2", "不及格 {failCount} 门，阈值 {threshold}");
        when(warningRuleConfigService.selectEnabledRules()).thenReturn(Collections.singletonList(rule));

        when(samWarningDataMapper.selectStudentFailCourseCount(STUDENT_ID, SEMESTER_ID)).thenReturn(null);
        assertTrue(engine.generateWarningsForStudent(STUDENT_ID, SEMESTER_ID).isEmpty());

        when(samWarningDataMapper.selectStudentFailCourseCount(STUDENT_ID, SEMESTER_ID)).thenReturn(0);
        assertTrue(engine.generateWarningsForStudent(STUDENT_ID, SEMESTER_ID).isEmpty());

        when(samWarningDataMapper.selectStudentFailCourseCount(STUDENT_ID, SEMESTER_ID)).thenReturn(1);
        assertTrue(engine.generateWarningsForStudent(STUDENT_ID, SEMESTER_ID).isEmpty());

        when(samWarningDataMapper.selectStudentFailCourseCount(STUDENT_ID, SEMESTER_ID)).thenReturn(3);
        List<SamWarning> warnings = engine.generateWarningsForStudent(STUDENT_ID, SEMESTER_ID);
        assertEquals(1, warnings.size());
        assertEquals("不及格 3 门，阈值 2", warnings.get(0).getWarningReason());
    }

    @Test
    @DisplayName("未知规则代码：跳过且不产生预警")
    void unknownRule() {
        when(warningRuleConfigService.selectEnabledRules())
                .thenReturn(Collections.singletonList(rule("UNKNOWN", "9", "0", "1", "x")));

        assertTrue(engine.generateWarningsForStudent(STUDENT_ID, SEMESTER_ID).isEmpty());
        verify(samWarningService, never()).insertSamWarning(any());
    }

    @Test
    @DisplayName("多维度触发：追加综合高危预警并合并原因，三次落库与派发")
    void comprehensiveWarning() {
        when(warningRuleConfigService.selectEnabledRules()).thenReturn(Arrays.asList(
                rule("GPA_LOW", "1", "2", "2.5", "GPA {gpa} 低于 {threshold}"),
                rule("ATTENDANCE_LOW", "4", "1", "2", "不及格 {failCount} 门")));
        when(samWarningDataMapper.selectStudentGpa(STUDENT_ID, SEMESTER_ID)).thenReturn(1.5);
        when(samWarningDataMapper.selectStudentFailCourseCount(STUDENT_ID, SEMESTER_ID)).thenReturn(3);
        when(samWarningDataMapper.selectStudentContact(STUDENT_ID)).thenReturn(contact(9L, "张三", "S001"));

        List<SamWarning> warnings = engine.generateWarningsForStudent(STUDENT_ID, SEMESTER_ID);

        assertEquals(3, warnings.size());
        SamWarning comprehensive = warnings.get(2);
        assertEquals("3", comprehensive.getWarningType());
        assertEquals("2", comprehensive.getWarningLevel());
        assertTrue(comprehensive.getWarningReason().startsWith("多维度预警同时触发："));
        assertTrue(comprehensive.getWarningReason().contains("；"));
        verify(samWarningService, times(3)).insertSamWarning(any());
        verify(bizMetrics, times(3)).recordWarning(anyString(), anyString());
        verify(samWarningAssistService, times(3)).autoDispatch(any(), eq("张三"), eq("S001"));

        ArgumentCaptor<String> titleCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> contentCaptor = ArgumentCaptor.forClass(String.class);
        verify(sysNotifyService).notifyUser(eq(9L), eq("0"), titleCaptor.capture(), contentCaptor.capture(),
                eq("warning"), any(), eq(true), eq(true));
        assertTrue(titleCaptor.getValue().contains("高危"));
        assertTrue(contentCaptor.getValue().contains("张三"));
        assertTrue(contentCaptor.getValue().contains("\n"));
    }

    @Test
    @DisplayName("合并推送：非法级别按 0 级处理，超界级别夹到高危")
    void postProcessLevelBranches() {
        when(warningRuleConfigService.selectEnabledRules()).thenReturn(Arrays.asList(
                rule("GPA_LOW", "1", "abc", "2.5", "A"),
                rule("ATTENDANCE_LOW", "4", "9", "2", "B")));
        when(samWarningDataMapper.selectStudentGpa(STUDENT_ID, SEMESTER_ID)).thenReturn(1.0);
        when(samWarningDataMapper.selectStudentFailCourseCount(STUDENT_ID, SEMESTER_ID)).thenReturn(3);
        when(samWarningDataMapper.selectStudentContact(STUDENT_ID)).thenReturn(contact(9L, "张三", "S001"));

        engine.generateWarningsForStudent(STUDENT_ID, SEMESTER_ID);

        ArgumentCaptor<String> titleCaptor = ArgumentCaptor.forClass(String.class);
        verify(sysNotifyService).notifyUser(eq(9L), eq("0"), titleCaptor.capture(), anyString(),
                eq("warning"), any(), eq(true), eq(true));
        assertTrue(titleCaptor.getValue().contains("高危"));
    }

    @Test
    @DisplayName("联系信息查询失败：吞异常后仍派发帮扶，学生姓名为空")
    void contactQueryFailure() {
        when(warningRuleConfigService.selectEnabledRules())
                .thenReturn(Collections.singletonList(rule("GPA_LOW", "1", "2", "2.5", "A")));
        when(samWarningDataMapper.selectStudentGpa(STUDENT_ID, SEMESTER_ID)).thenReturn(1.0);
        when(samWarningDataMapper.selectStudentContact(STUDENT_ID)).thenThrow(new RuntimeException("db down"));

        assertEquals(1, engine.generateWarningsForStudent(STUDENT_ID, SEMESTER_ID).size());
        verify(sysNotifyService, never()).notifyUser(anyLong(), anyString(), anyString(), anyString(), anyString(), any(), eq(true), eq(true));
        verify(samWarningAssistService).autoDispatch(any(), eq(""), eq(""));
    }

    @Test
    @DisplayName("学生未关联账号：跳过消息推送，但仍自动派发")
    void studentWithoutAccount() {
        when(warningRuleConfigService.selectEnabledRules())
                .thenReturn(Collections.singletonList(rule("GPA_LOW", "1", "2", "2.5", "A")));
        when(samWarningDataMapper.selectStudentGpa(STUDENT_ID, SEMESTER_ID)).thenReturn(1.0);
        when(samWarningDataMapper.selectStudentContact(STUDENT_ID)).thenReturn(contact(null, null, null));

        engine.generateWarningsForStudent(STUDENT_ID, SEMESTER_ID);

        verify(sysNotifyService, never()).notifyUser(anyLong(), anyString(), anyString(), anyString(), anyString(), any(), eq(true), eq(true));
        verify(samWarningAssistService).autoDispatch(any(), eq(""), eq(""));
    }

    @Test
    @DisplayName("通知/埋点/派发异常均被隔离，预警仍正常返回")
    void postProcessFailuresAreIsolated() {
        when(warningRuleConfigService.selectEnabledRules())
                .thenReturn(Collections.singletonList(rule("GPA_LOW", "1", "2", "2.5", "A")));
        when(samWarningDataMapper.selectStudentGpa(STUDENT_ID, SEMESTER_ID)).thenReturn(1.0);
        when(samWarningDataMapper.selectStudentContact(STUDENT_ID)).thenReturn(contact(9L, "张三", "S001"));
        doThrow(new RuntimeException("metrics down")).when(bizMetrics).recordWarning(anyString(), anyString());
        doThrow(new RuntimeException("notify down")).when(sysNotifyService)
                .notifyUser(anyLong(), anyString(), anyString(), anyString(), anyString(), any(), eq(true), eq(true));
        doThrow(new RuntimeException("dispatch down")).when(samWarningAssistService).autoDispatch(any(), anyString(), anyString());

        List<SamWarning> warnings = engine.generateWarningsForStudent(STUDENT_ID, SEMESTER_ID);

        assertEquals(1, warnings.size());
        verify(samWarningService).insertSamWarning(any());
    }

    @Test
    @DisplayName("批量生成：学生数为 0 直接返回统计")
    void batchEmpty() {
        when(samWarningDataMapper.selectStudentCount()).thenReturn(0);

        Map<String, Object> result = engine.generateWarningsBatch(SEMESTER_ID);

        assertEquals(0, result.get("totalStudents"));
        assertEquals(0, result.get("totalWarnings"));
        assertEquals(0, result.get("warningStudents"));
        assertEquals(0, result.get("errorCount"));
        assertEquals(SEMESTER_ID, result.get("semesterId"));
        verify(samWarningDataMapper, never()).selectAllStudentIds(anyInt(), anyInt());
    }

    @Test
    @DisplayName("批量生成：分页处理，单学生异常计入错误数，空批次提前结束")
    void batchWithWarningsAndErrors() {
        when(samWarningDataMapper.selectStudentCount()).thenReturn(1500);
        when(samWarningDataMapper.selectAllStudentIds(0, 1000)).thenReturn(Arrays.asList(1L, 2L));
        when(samWarningDataMapper.selectAllStudentIds(1000, 1000)).thenReturn(Collections.emptyList());
        when(warningRuleConfigService.selectEnabledRules())
                .thenReturn(Collections.singletonList(rule("GPA_LOW", "1", "2", "2.5", "A")));
        when(samWarningDataMapper.selectStudentGpa(1L, SEMESTER_ID)).thenReturn(1.0);
        doThrow(new RuntimeException("db down")).when(samWarningMapper)
                .deleteActiveWarningsByStudentAndSemester(2L, SEMESTER_ID);

        Map<String, Object> result = engine.generateWarningsBatch(SEMESTER_ID);

        assertEquals(1500, result.get("totalStudents"));
        assertEquals(1, result.get("totalWarnings"));
        assertEquals(1, result.get("warningStudents"));
        assertEquals(1, result.get("errorCount"));
        verify(samWarningDataMapper).selectAllStudentIds(0, 1000);
        verify(samWarningDataMapper).selectAllStudentIds(1000, 1000);
    }

    @Test
    @DisplayName("批量生成：学生无预警时只计数学生总数")
    void batchWithoutWarnings() {
        when(samWarningDataMapper.selectStudentCount()).thenReturn(1);
        when(samWarningDataMapper.selectAllStudentIds(0, 1000)).thenReturn(Collections.singletonList(1L));

        Map<String, Object> result = engine.generateWarningsBatch(SEMESTER_ID);

        assertEquals(1, result.get("totalStudents"));
        assertEquals(0, result.get("totalWarnings"));
        assertEquals(0, result.get("warningStudents"));
        assertEquals(0, result.get("errorCount"));
    }
}
