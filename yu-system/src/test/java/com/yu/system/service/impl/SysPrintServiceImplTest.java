package com.yu.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.common.exception.ServiceException;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.system.domain.SysPrintRecord;
import com.yu.system.domain.SysPrintTemplate;
import com.yu.system.mapper.SysPrintDataMapper;
import com.yu.system.mapper.SysPrintRecordMapper;
import com.yu.system.mapper.SysPrintTemplateMapper;
import com.yu.system.service.impl.SysConfigServiceImpl;

/**
 * 打印与电子凭证服务测试（G5 覆盖率爬坡 · yu-system）。
 *
 * <p>凭证同时包含业务数据、门户归属和验真链：本类使用真实 Velocity 渲染与 SHA-256 校验，
 * 只 mock 数据库和登录态，重点覆盖递归转义、五类凭证装配、快照可复现性、作废与篡改判定。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
class SysPrintServiceImplTest
{
    @Mock
    private SysPrintTemplateMapper templateMapper;

    @Mock
    private SysPrintRecordMapper recordMapper;

    @Mock
    private SysPrintDataMapper dataMapper;

    @Mock
    private SysConfigServiceImpl configService;

    @InjectMocks
    private SysPrintServiceImpl printService;

    private static Map<String, Object> map(Object... entries)
    {
        Map<String, Object> result = new HashMap<>();
        for (int i = 0; i < entries.length; i += 2)
        {
            result.put((String) entries[i], entries[i + 1]);
        }
        return result;
    }

    private static SysPrintTemplate template(String bizType, String content)
    {
        SysPrintTemplate template = new SysPrintTemplate();
        template.setTemplateId(1L);
        template.setTemplateCode("TPL_" + bizType);
        template.setBizType(bizType);
        template.setContent(content);
        return template;
    }

    private static Map<String, Object> gradeRow(String course, Object credit, Object point,
                                                Object score, String passed)
    {
        return map("courseName", course, "credit", credit, "gradePoint", point,
                "totalScore", score, "isPassText", passed);
    }

    private static String sha256(String text) throws Exception
    {
        byte[] hash = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
        StringBuilder result = new StringBuilder();
        for (byte b : hash)
        {
            result.append(String.format("%02x", b));
        }
        return result.toString();
    }

    private static SysPrintRecord record(String serialNo, String code, String snapshot,
                                         String name, String status, String hash)
    {
        SysPrintRecord record = new SysPrintRecord();
        record.setRecordId(1L);
        record.setSerialNo(serialNo);
        record.setVerifyCode(code);
        record.setSnapshot(snapshot);
        record.setReceiveName(name);
        record.setStatus(status);
        record.setDataHash(hash);
        record.setBizType(SysPrintServiceImpl.BIZ_GRADE);
        record.setTitle("学生成绩证明单");
        record.setIssueTime(new Date(0));
        record.setIssueBy("tester");
        return record;
    }

    @Test
    @DisplayName("模板管理：CRUD 透传，预览缺失内容报错，合法模板使用示例数据")
    void templateCrudAndPreview_delegateAndValidate()
    {
        SysPrintTemplate query = new SysPrintTemplate();
        List<SysPrintTemplate> rows = List.of(template(SysPrintServiceImpl.BIZ_GRADE, "$personName"));
        when(templateMapper.selectSysPrintTemplateList(query)).thenReturn(rows);
        assertSame(rows, printService.selectTemplateList(query));

        SysPrintTemplate entity = template(SysPrintServiceImpl.BIZ_GRADE, "$personName");
        when(templateMapper.insertSysPrintTemplate(entity)).thenReturn(1);
        when(templateMapper.updateSysPrintTemplate(entity)).thenReturn(1);
        when(templateMapper.deleteSysPrintTemplateByTemplateIds(new Long[] { 1L, 2L })).thenReturn(2);
        assertEquals(1, printService.insertTemplate(entity));
        assertNotNull(entity.getCreateTime());
        assertEquals(1, printService.updateTemplate(entity));
        assertNotNull(entity.getUpdateTime());
        assertEquals(2, printService.deleteTemplateByIds(new Long[] { 1L, 2L }));

        when(templateMapper.selectSysPrintTemplateByTemplateId(9L)).thenReturn(null);
        when(templateMapper.selectSysPrintTemplateByTemplateId(10L))
                .thenReturn(template(SysPrintServiceImpl.BIZ_GRADE, ""));
        assertEquals("模板不存在或内容为空",
                assertThrows(ServiceException.class, () -> printService.previewTemplate(9L)).getMessage());
        assertEquals("模板不存在或内容为空",
                assertThrows(ServiceException.class, () -> printService.previewTemplate(10L)).getMessage());

        when(templateMapper.selectSysPrintTemplateByTemplateId(11L)).thenReturn(
                template(SysPrintServiceImpl.BIZ_GRADE, "$personName|$title|$serialNo|$verifyTip"));
        assertEquals("张某某|成绩证明单（预览）||预览版 · 未发放", printService.previewTemplate(11L));
    }

    @Test
    @DisplayName("成绩证明：汇总学分/GPA/平均分，递归转义列表与个人信息")
    void renderGrade_summarizesAndEscapesNestedValues()
    {
        when(templateMapper.selectEnabledByBizType(SysPrintServiceImpl.BIZ_GRADE)).thenReturn(
                template(SysPrintServiceImpl.BIZ_GRADE,
                        "$schoolName|$personName|$courseCount|$passedCount|$totalCredit|$passedCredit|$gpa|$avgScore|$semesterText|"
                                + "#foreach($row in $rows)$row.courseName:$row.credit;#end"));
        when(configService.selectConfigByKey("sys.school.name")).thenReturn("<长江&大学>");
        when(dataMapper.selectStudentInfo(10L)).thenReturn(map("studentName", "<张&三>"));
        List<Map<String, Object>> rows = new ArrayList<>(List.of(
                gradeRow("<script>", "3", "4", "90.5", "是"),
                gradeRow("体育", 2, 0, "not-a-number", "否")));
        when(dataMapper.selectTranscriptRows(10L, 88L)).thenReturn(rows);
        when(dataMapper.selectTranscriptSemesterNames(10L, 88L)).thenReturn(
                Arrays.asList("2025-2026学年第一学期", null, "", "2025-2026学年第一学期", "2024-2025学年第二学期"));

        String html = printService.render(SysPrintServiceImpl.BIZ_GRADE, 10L, 88L);

        assertTrue(html.contains("&lt;长江&amp;大学&gt;"));
        assertTrue(html.contains("&lt;张&amp;三&gt;"));
        assertTrue(html.contains("|2|1|5.0|3.0|4.0|54.3|共2个学期|"));
        assertTrue(html.contains("&lt;script&gt;:3;体育:2;"));
        assertFalse(html.contains("<script>"));
        assertEquals("<script>", rows.get(0).get("courseName"));
    }

    @Test
    @DisplayName("成绩证明：业务主键、学生与成绩记录缺失时给出明确错误")
    void renderGrade_rejectsMissingBusinessData()
    {
        when(templateMapper.selectEnabledByBizType(SysPrintServiceImpl.BIZ_GRADE))
                .thenReturn(template(SysPrintServiceImpl.BIZ_GRADE, "$personName"));
        assertEquals("业务主键不能为空",
                assertThrows(ServiceException.class,
                        () -> printService.render(SysPrintServiceImpl.BIZ_GRADE, null, 88L)).getMessage());

        when(dataMapper.selectStudentInfo(1L)).thenReturn(null);
        assertEquals("学生不存在：1",
                assertThrows(ServiceException.class,
                        () -> printService.render(SysPrintServiceImpl.BIZ_GRADE, 1L, 88L)).getMessage());

        when(dataMapper.selectStudentInfo(2L)).thenReturn(map());
        assertEquals("学生不存在：2",
                assertThrows(ServiceException.class,
                        () -> printService.render(SysPrintServiceImpl.BIZ_GRADE, 2L, 88L)).getMessage());

        when(dataMapper.selectStudentInfo(3L)).thenReturn(map("studentName", "张三"));
        when(dataMapper.selectTranscriptRows(3L, 88L)).thenReturn(List.of());
        assertEquals("该学生暂无成绩记录",
                assertThrows(ServiceException.class,
                        () -> printService.render(SysPrintServiceImpl.BIZ_GRADE, 3L, 88L)).getMessage());
    }

    @Test
    @DisplayName("模板准入：拒绝未知类型、缺失模板与空内容模板")
    void requireTemplate_rejectsUnsupportedOrUnavailable()
    {
        assertEquals("不支持的凭证类型：UNKNOWN",
                assertThrows(ServiceException.class,
                        () -> printService.render("UNKNOWN", 1L, null)).getMessage());
        verifyNoInteractions(templateMapper, dataMapper);

        assertEquals("未配置启用的成绩证明单打印模板，请先到打印模板管理页维护",
                assertThrows(ServiceException.class,
                        () -> printService.render(SysPrintServiceImpl.BIZ_GRADE, 1L, null)).getMessage());

        when(templateMapper.selectEnabledByBizType(SysPrintServiceImpl.BIZ_EXAM_TICKET))
                .thenReturn(template(SysPrintServiceImpl.BIZ_EXAM_TICKET, " "));
        assertThrows(ServiceException.class,
                () -> printService.render(SysPrintServiceImpl.BIZ_EXAM_TICKET, 1L, null));
    }

    @Test
    @DisplayName("教师课表：优先教师口径，转换星期/节次/周次并去重课程")
    void renderSchedule_prefersTeacherAndFormatsRows()
    {
        when(templateMapper.selectEnabledByBizType(SysPrintServiceImpl.BIZ_SCHEDULE)).thenReturn(
                template(SysPrintServiceImpl.BIZ_SCHEDULE,
                        "$personName|$courseCount|$semesterText|$rows[0].weekDayText|$rows[0].periodText|$rows[0].weekText"));
        List<Map<String, Object>> rows = new ArrayList<>(List.of(
                map("teacherName", "王老师", "courseName", "数据结构", "weekDay", 1,
                        "startPeriod", 1, "endPeriod", 2, "startWeek", 1, "endWeek", 16),
                map("teacherName", "王老师", "courseName", "数据结构", "weekDay", 9,
                        "startPeriod", "bad", "endPeriod", 2, "startWeek", "bad", "endWeek", 16)));
        when(dataMapper.selectTeacherScheduleRows(7L, 88L)).thenReturn(rows);
        when(dataMapper.selectSemesterName(88L)).thenReturn("2025-2026学年第一学期");

        String html = printService.render(SysPrintServiceImpl.BIZ_SCHEDULE, 7L, 88L);

        assertEquals("王老师|1|2025-2026学年第一学期|星期一|1-2节|1-16周", html);
        assertEquals("", rows.get(1).get("weekDayText"));
        assertEquals("0-2节", rows.get(1).get("periodText"));
        verify(dataMapper, never()).selectScheduleRows(7L, 88L);
    }

    @Test
    @DisplayName("学生课表：教师无课表时回退学生口径，空姓名与空学期名有默认值")
    void renderSchedule_fallsBackToStudentAndDefaults()
    {
        when(templateMapper.selectEnabledByBizType(SysPrintServiceImpl.BIZ_SCHEDULE)).thenReturn(
                template(SysPrintServiceImpl.BIZ_SCHEDULE, "$personName|$courseCount|$semesterText|$rows[0].periodText"));
        when(dataMapper.selectTeacherScheduleRows(8L, 88L)).thenReturn(List.of());
        when(dataMapper.selectStudentInfo(8L)).thenReturn(map("studentName", "李同学"));
        when(dataMapper.selectScheduleRows(8L, 88L)).thenReturn(new ArrayList<>(List.of(
                map("courseName", "操作系统", "weekDay", 7, "startPeriod", 3,
                        "endPeriod", 3, "startWeek", 2, "endWeek", 8))));

        assertEquals("李同学|1||3节", printService.render(SysPrintServiceImpl.BIZ_SCHEDULE, 8L, 88L));
    }

    @Test
    @DisplayName("教师课表：教师姓名为空时使用通用称呼，无数据时拒绝渲染")
    void renderSchedule_handlesBlankTeacherAndEmptyRows()
    {
        when(templateMapper.selectEnabledByBizType(SysPrintServiceImpl.BIZ_SCHEDULE))
                .thenReturn(template(SysPrintServiceImpl.BIZ_SCHEDULE, "$personName"));
        when(dataMapper.selectTeacherScheduleRows(7L, 88L)).thenReturn(new ArrayList<>(List.of(
                map("teacherName", "", "courseName", "数据结构", "weekDay", 1,
                        "startPeriod", 1, "endPeriod", 2, "startWeek", 1, "endWeek", 16))));
        assertEquals("教师", printService.render(SysPrintServiceImpl.BIZ_SCHEDULE, 7L, 88L));

        when(dataMapper.selectTeacherScheduleRows(8L, 88L)).thenReturn(List.of());
        when(dataMapper.selectScheduleRows(8L, 88L)).thenReturn(List.of());
        assertEquals("该人员本学期暂无课表数据",
                assertThrows(ServiceException.class,
                        () -> printService.render(SysPrintServiceImpl.BIZ_SCHEDULE, 8L, 88L)).getMessage());
    }

    @Test
    @DisplayName("证书、准考证与监考单：按各自数据源装配并转义")
    void renderOtherCredentialTypes_assembleAndEscape()
    {
        when(templateMapper.selectEnabledByBizType(SysPrintServiceImpl.BIZ_CERTIFICATE)).thenReturn(
                template(SysPrintServiceImpl.BIZ_CERTIFICATE, "$personName|$title|$certNumber"));
        when(dataMapper.selectCertificateData(20L)).thenReturn(
                map("studentName", "<赵同学>", "certTypeName", "毕业证书", "certNumber", "C-1"));
        assertEquals("&lt;赵同学&gt;|毕业证书|C-1",
                printService.render(SysPrintServiceImpl.BIZ_CERTIFICATE, 20L, null));

        when(templateMapper.selectEnabledByBizType(SysPrintServiceImpl.BIZ_EXAM_TICKET)).thenReturn(
                template(SysPrintServiceImpl.BIZ_EXAM_TICKET, "$personName|$title|$semesterText|$seatNumber"));
        when(dataMapper.selectExamTicketData(21L)).thenReturn(
                map("studentName", "钱同学", "semesterName", "2025-2026学年第一学期", "seatNumber", 12));
        assertEquals("钱同学|准考证|2025-2026学年第一学期|12",
                printService.render(SysPrintServiceImpl.BIZ_EXAM_TICKET, 21L, null));

        when(templateMapper.selectEnabledByBizType(SysPrintServiceImpl.BIZ_INVIGILATION)).thenReturn(
                template(SysPrintServiceImpl.BIZ_INVIGILATION, "$personName|$title|$semesterText|$dutyTypeName"));
        when(dataMapper.selectInvigilationData(22L)).thenReturn(
                map("teacherName", "孙老师", "semesterName", "2025-2026学年第一学期", "dutyTypeName", "主监考"));
        assertEquals("孙老师|监考工作通知单|2025-2026学年第一学期|主监考",
                printService.render(SysPrintServiceImpl.BIZ_INVIGILATION, 22L, null));
    }

    @Test
    @DisplayName("其他凭证：缺失业务记录时不生成空凭证")
    void renderOtherCredentialTypes_rejectMissingData()
    {
        when(templateMapper.selectEnabledByBizType(SysPrintServiceImpl.BIZ_CERTIFICATE))
                .thenReturn(template(SysPrintServiceImpl.BIZ_CERTIFICATE, "$personName"));
        when(templateMapper.selectEnabledByBizType(SysPrintServiceImpl.BIZ_EXAM_TICKET))
                .thenReturn(template(SysPrintServiceImpl.BIZ_EXAM_TICKET, "$personName"));
        when(templateMapper.selectEnabledByBizType(SysPrintServiceImpl.BIZ_INVIGILATION))
                .thenReturn(template(SysPrintServiceImpl.BIZ_INVIGILATION, "$personName"));

        assertEquals("证书记录不存在：20",
                assertThrows(ServiceException.class,
                        () -> printService.render(SysPrintServiceImpl.BIZ_CERTIFICATE, 20L, null)).getMessage());
        assertEquals("考场座位记录不存在：21",
                assertThrows(ServiceException.class,
                        () -> printService.render(SysPrintServiceImpl.BIZ_EXAM_TICKET, 21L, null)).getMessage());
        assertEquals("监考安排不存在：22",
                assertThrows(ServiceException.class,
                        () -> printService.render(SysPrintServiceImpl.BIZ_INVIGILATION, 22L, null)).getMessage());
    }

    @Test
    @DisplayName("凭证发放：编号/验证码写入页面，规范化快照与 SHA-256 一致")
    void issue_persistsReproducibleSnapshotAndVerificationFields() throws Exception
    {
        when(templateMapper.selectEnabledByBizType(SysPrintServiceImpl.BIZ_GRADE)).thenReturn(
                template(SysPrintServiceImpl.BIZ_GRADE, "$serialNo|$verifyCode|$verifyTip|$personName"));
        when(dataMapper.selectStudentInfo(10L)).thenReturn(map("studentName", "张三"));
        when(dataMapper.selectTranscriptRows(10L, 88L))
                .thenReturn(List.of(gradeRow("数据结构", 3, 4, 90, "是")));
        when(dataMapper.selectTranscriptSemesterNames(10L, 88L)).thenReturn(List.of("第一学期"));

        String html;
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            html = printService.issue(SysPrintServiceImpl.BIZ_GRADE, 10L, 88L, "portal");
        }

        ArgumentCaptor<SysPrintRecord> captor = ArgumentCaptor.forClass(SysPrintRecord.class);
        verify(recordMapper).insertSysPrintRecord(captor.capture());
        SysPrintRecord saved = captor.getValue();
        assertTrue(saved.getSerialNo().matches("PG\\d{18}"));
        assertTrue(saved.getVerifyCode().matches("[0-9A-F]{16}"));
        assertEquals(10L, saved.getReceiveId());
        assertEquals("张三", saved.getReceiveName());
        assertEquals("学生成绩证明单", saved.getTitle());
        assertEquals("portal", saved.getIssueChannel());
        assertEquals("tester", saved.getIssueBy());
        assertEquals("tester", saved.getCreateBy());
        assertEquals("0", saved.getStatus());
        assertNotNull(saved.getIssueTime());
        assertNotNull(saved.getCreateTime());
        assertEquals(sha256(saved.getSnapshot()), saved.getDataHash());
        assertTrue(saved.getSnapshot().contains("\"personName\":\"张三\""));
        assertFalse(saved.getSnapshot().contains("&lt;"));
        assertTrue(html.contains(saved.getSerialNo() + "|" + saved.getVerifyCode()));
        assertTrue(html.contains("验真：" + saved.getSerialNo() + " / " + saved.getVerifyCode()));
    }

    @Test
    @DisplayName("门户归属：管理员放行，本人可访问，他人与缺失归属返回 403")
    void ownerChecks_allowAdminAndOwnerOnly()
    {
        when(templateMapper.selectEnabledByBizType(SysPrintServiceImpl.BIZ_GRADE))
                .thenReturn(template(SysPrintServiceImpl.BIZ_GRADE, "$personName"));
        when(dataMapper.selectStudentInfo(7L)).thenReturn(map("studentName", "本人"));
        when(dataMapper.selectTranscriptRows(7L, null)).thenReturn(List.of(gradeRow("课程", 1, 1, 60, "是")));
        when(dataMapper.selectTranscriptSemesterNames(7L, null)).thenReturn(List.of());

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getUserId).thenReturn(7L);
            security.when(() -> SecurityUtils.isAdmin(7L)).thenReturn(false);
            assertEquals("本人", printService.render(SysPrintServiceImpl.BIZ_GRADE, 7L, null, true));

            ServiceException denied = assertThrows(ServiceException.class,
                    () -> printService.render(SysPrintServiceImpl.BIZ_GRADE, 8L, null, true));
            assertEquals(403, denied.getCode());
            assertEquals("无权访问该凭证数据", denied.getMessage());

            security.when(() -> SecurityUtils.isAdmin(1L)).thenReturn(true);
            security.when(SecurityUtils::getUserId).thenReturn(1L);
            assertEquals("本人", printService.render(SysPrintServiceImpl.BIZ_GRADE, 7L, null, true));
        }
    }

    @Test
    @DisplayName("凭证归属解析：证书、准考证、监考单分别查询归属并写入接收人")
    void issue_resolvesOwnerForNonStudentCredentials()
    {
        when(templateMapper.selectEnabledByBizType(SysPrintServiceImpl.BIZ_CERTIFICATE))
                .thenReturn(template(SysPrintServiceImpl.BIZ_CERTIFICATE, "$personName"));
        when(dataMapper.selectCertificateData(20L)).thenReturn(map("studentName", "赵同学", "certTypeName", "证书"));
        when(dataMapper.selectUserIdByCertId(20L)).thenReturn(7L);
        when(templateMapper.selectEnabledByBizType(SysPrintServiceImpl.BIZ_EXAM_TICKET))
                .thenReturn(template(SysPrintServiceImpl.BIZ_EXAM_TICKET, "$personName"));
        when(dataMapper.selectExamTicketData(21L)).thenReturn(map("studentName", "钱同学"));
        when(dataMapper.selectUserIdBySeatId(21L)).thenReturn(8L);
        when(templateMapper.selectEnabledByBizType(SysPrintServiceImpl.BIZ_INVIGILATION))
                .thenReturn(template(SysPrintServiceImpl.BIZ_INVIGILATION, "$personName"));
        when(dataMapper.selectInvigilationData(22L)).thenReturn(map("teacherName", "孙老师"));
        when(dataMapper.selectUserIdByInvigilationId(22L)).thenReturn(9L);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            security.when(SecurityUtils::getUserId).thenReturn(7L);
            security.when(() -> SecurityUtils.isAdmin(7L)).thenReturn(false);
            printService.issue(SysPrintServiceImpl.BIZ_CERTIFICATE, 20L, null, "portal", true);

            ServiceException denied = assertThrows(ServiceException.class,
                    () -> printService.issue(SysPrintServiceImpl.BIZ_EXAM_TICKET, 21L, null, "portal", true));
            assertEquals(403, denied.getCode());

            security.when(SecurityUtils::getUserId).thenReturn(8L);
            security.when(() -> SecurityUtils.isAdmin(8L)).thenReturn(false);
            printService.issue(SysPrintServiceImpl.BIZ_EXAM_TICKET, 21L, null, "portal", true);

            security.when(() -> SecurityUtils.isAdmin(9L)).thenReturn(true);
            security.when(SecurityUtils::getUserId).thenReturn(9L);
            printService.issue(SysPrintServiceImpl.BIZ_INVIGILATION, 22L, null, "admin", true);
        }

        ArgumentCaptor<SysPrintRecord> captor = ArgumentCaptor.forClass(SysPrintRecord.class);
        verify(recordMapper, org.mockito.Mockito.times(3)).insertSysPrintRecord(captor.capture());
        assertEquals(7L, captor.getAllValues().get(0).getReceiveId());
        assertEquals(8L, captor.getAllValues().get(1).getReceiveId());
        assertEquals(9L, captor.getAllValues().get(2).getReceiveId());
    }

    @Test
    @DisplayName("验真：空参数、错误验证码与不存在记录均拒绝")
    void verify_rejectsInvalidRequests() throws Exception
    {
        assertEquals("凭证编号与验证码不能为空",
                assertThrows(ServiceException.class, () -> printService.verify(" ", "CODE")).getMessage());
        verifyNoInteractions(recordMapper);

        assertFalse((Boolean) printService.verify("PG-UNKNOWN", "CODE").get("valid"));
        SysPrintRecord saved = record("PG-1", "ABCD", "{}", "张三", "0", sha256("{}"));
        when(recordMapper.selectBySerialNo("PG-1")).thenReturn(saved);
        assertFalse((Boolean) printService.verify(" PG-1 ", "WRONG").get("valid"));
        assertFalse((Boolean) printService.verify("PG-1", "WRONG").get("valid"));
    }

    @Test
    @DisplayName("验真：正确摘要判有效，篡改、空摘要与作废分别给出原因并脱敏姓名")
    void verify_checksIntegrityStatusAndMasksNames() throws Exception
    {
        String snapshot = "{\"name\":\"张三\"}";
        Map<String, SysPrintRecord> records = new HashMap<>();
        String[] names = { "", "李", "王五", "张三丰", null };
        for (int i = 0; i < names.length; i++)
        {
            String serial = "PG-" + i;
            records.put(serial, record(serial, "ABCD", snapshot, names[i], "0", sha256(snapshot)));
        }
        records.put("PG-TAMPER", record("PG-TAMPER", "ABCD", snapshot + " ", "张三丰", "0", sha256(snapshot)));
        records.put("PG-NOHASH", record("PG-NOHASH", "ABCD", snapshot, "张三丰", "0", null));
        records.put("PG-REVOKED", record("PG-REVOKED", "ABCD", snapshot, "张三丰", "1", sha256(snapshot)));
        when(recordMapper.selectBySerialNo(anyString())).thenAnswer(invocation -> records.get(invocation.getArgument(0)));

        Map<String, Object> valid = printService.verify(" PG-0 ", "abcd");
        assertEquals(true, valid.get("valid"));
        assertEquals("PG-0", valid.get("serialNo"));
        assertEquals("成绩证明单", valid.get("bizTypeName"));
        assertEquals("凭证真实有效，数据未被篡改", valid.get("message"));
        assertFalse(valid.containsKey("snapshot"));
        assertEquals("", valid.get("receiveName"));
        assertEquals("李", printService.verify("PG-1", "ABCD").get("receiveName"));
        assertEquals("王*", printService.verify("PG-2", "ABCD").get("receiveName"));
        assertEquals("张*丰", printService.verify("PG-3", "ABCD").get("receiveName"));
        assertEquals("", printService.verify("PG-4", "ABCD").get("receiveName"));
        assertEquals(false, printService.verify("PG-TAMPER", "ABCD").get("valid"));
        assertEquals(false, printService.verify("PG-NOHASH", "ABCD").get("valid"));
        Map<String, Object> revoked = printService.verify("PG-REVOKED", "ABCD");
        assertEquals(false, revoked.get("valid"));
        assertEquals("该凭证已作废", revoked.get("message"));
    }

    @Test
    @DisplayName("按记录渲染：优先模板代码，快照学期可还原，模板缺失时回退启用模板")
    void renderByRecord_restoresSemesterAndFallsBackTemplate()
    {
        when(recordMapper.selectSysPrintRecordByRecordId(99L)).thenReturn(null);
        assertEquals("凭证不存在",
                assertThrows(ServiceException.class, () -> printService.renderByRecord(99L)).getMessage());

        SysPrintRecord saved = record("PG-1", "ABCD", "{\"semesterId\":88}", "张三", "0", "hash");
        saved.setBizType(SysPrintServiceImpl.BIZ_GRADE);
        saved.setBizId(10L);
        saved.setTemplateCode("TPL_OLD");
        when(recordMapper.selectSysPrintRecordByRecordId(1L)).thenReturn(saved);
        when(templateMapper.selectSysPrintTemplateList(any(SysPrintTemplate.class))).thenReturn(
                List.of(template(SysPrintServiceImpl.BIZ_GRADE, "$semesterId|$serialNo|$verifyCode|$verifyTip")));
        when(dataMapper.selectStudentInfo(10L)).thenReturn(map("studentName", "张三"));
        when(dataMapper.selectTranscriptRows(10L, 88L)).thenReturn(List.of(gradeRow("课程", 1, 1, 60, "是")));
        when(dataMapper.selectTranscriptSemesterNames(10L, 88L)).thenReturn(List.of("第一学期"));

        assertEquals("88|PG-1|ABCD|验真：PG-1 / ABCD", printService.renderByRecord(1L));
        ArgumentCaptor<SysPrintTemplate> query = ArgumentCaptor.forClass(SysPrintTemplate.class);
        verify(templateMapper).selectSysPrintTemplateList(query.capture());
        assertEquals("TPL_OLD", query.getValue().getTemplateCode());

        saved.setSnapshot("not-json");
        saved.setTemplateCode("TPL_MISSING");
        when(templateMapper.selectSysPrintTemplateList(any(SysPrintTemplate.class))).thenReturn(List.of());
        when(templateMapper.selectEnabledByBizType(SysPrintServiceImpl.BIZ_GRADE))
                .thenReturn(template(SysPrintServiceImpl.BIZ_GRADE, "$semesterId|$verifyTip"));
        when(dataMapper.selectTranscriptRows(10L, null)).thenReturn(List.of(gradeRow("课程", 1, 1, 60, "是")));
        when(dataMapper.selectTranscriptSemesterNames(10L, null)).thenReturn(List.of());
        assertEquals("|验真：PG-1 / ABCD", printService.renderByRecord(1L));
    }

    @Test
    @DisplayName("批量成绩单：逐条隔离失败，返回总数、成功数与失败明细")
    void batchGradeIssue_isolatesFailures()
    {
        when(templateMapper.selectEnabledByBizType(SysPrintServiceImpl.BIZ_GRADE))
                .thenReturn(template(SysPrintServiceImpl.BIZ_GRADE, "$personName"));
        when(dataMapper.selectTranscriptStudentIds(2026L)).thenReturn(List.of(1L, 2L));
        when(dataMapper.selectStudentInfo(1L)).thenReturn(map("studentName", "张三"));
        when(dataMapper.selectTranscriptRows(1L, 2026L)).thenReturn(List.of(gradeRow("课程", 1, 1, 60, "是")));
        when(dataMapper.selectTranscriptSemesterNames(1L, 2026L)).thenReturn(List.of());

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            Map<String, Object> result = printService.batchIssue(SysPrintServiceImpl.BIZ_GRADE, 2026L);
            assertEquals(2, result.get("total"));
            assertEquals(1, result.get("issued"));
            assertEquals(1, result.get("failed"));
            assertEquals(List.of("2：学生不存在：2"), result.get("failDetails"));
        }
        verify(recordMapper).insertSysPrintRecord(any(SysPrintRecord.class));
    }

    @Test
    @DisplayName("批量准考证：使用座位数据源，单条失败带座位前缀，其他类型禁止批量")
    void batchExamTicketIssue_andUnsupportedType()
    {
        assertEquals("仅成绩证明单与准考证支持批量发放",
                assertThrows(ServiceException.class,
                        () -> printService.batchIssue(SysPrintServiceImpl.BIZ_CERTIFICATE, 1L)).getMessage());
        verifyNoInteractions(templateMapper, dataMapper);

        when(templateMapper.selectEnabledByBizType(SysPrintServiceImpl.BIZ_EXAM_TICKET))
                .thenReturn(template(SysPrintServiceImpl.BIZ_EXAM_TICKET, "$personName"));
        when(dataMapper.selectExamSeatIds(30L)).thenReturn(List.of(3L, 4L));
        when(dataMapper.selectExamTicketData(3L)).thenReturn(map("studentName", "钱同学"));
        when(dataMapper.selectUserIdBySeatId(3L)).thenReturn(7L);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            Map<String, Object> result = printService.batchIssue(SysPrintServiceImpl.BIZ_EXAM_TICKET, 30L);
            assertEquals(2, result.get("total"));
            assertEquals(1, result.get("issued"));
            assertEquals(1, result.get("failed"));
            assertEquals(List.of("座位4：考场座位记录不存在：4"), result.get("failDetails"));
        }
        verify(recordMapper).insertSysPrintRecord(any(SysPrintRecord.class));
    }

    @Test
    @DisplayName("记录与门户列表：查询、作废和本人数据源直接透传")
    void recordAndPortalQueries_delegate()
    {
        SysPrintRecord query = new SysPrintRecord();
        List<SysPrintRecord> rows = List.of(new SysPrintRecord());
        when(recordMapper.selectSysPrintRecordList(query)).thenReturn(rows);
        when(recordMapper.selectSysPrintRecordByRecordId(1L)).thenReturn(rows.get(0));
        when(recordMapper.revokeByRecordId(1L)).thenReturn(1);
        when(dataMapper.selectStudentIdByUserId(7L)).thenReturn(10L);
        List<Map<String, Object>> seats = List.of(map("seatId", 1));
        List<Map<String, Object>> invigilations = List.of(map("invigilationId", 2));
        when(dataMapper.selectStudentSeatList(7L)).thenReturn(seats);
        when(dataMapper.selectTeacherInvigilationList(9L)).thenReturn(invigilations);

        assertSame(rows, printService.selectRecordList(query));
        assertSame(rows.get(0), printService.selectRecordById(1L));
        assertEquals(1, printService.revokeRecord(1L));
        assertEquals(10L, printService.selectStudentIdByUserId(7L));
        assertSame(seats, printService.selectMySeats(7L));
        assertSame(invigilations, printService.selectMyInvigilations(9L));
    }

    @Test
    @DisplayName("模板渲染：非法 Velocity 指令转换为统一业务异常")
    void renderHtml_wrapsTemplateSyntaxFailure()
    {
        when(templateMapper.selectEnabledByBizType(SysPrintServiceImpl.BIZ_CERTIFICATE))
                .thenReturn(template(SysPrintServiceImpl.BIZ_CERTIFICATE, "#if("));
        when(dataMapper.selectCertificateData(20L)).thenReturn(map("studentName", "张三"));

        ServiceException error = assertThrows(ServiceException.class,
                () -> printService.render(SysPrintServiceImpl.BIZ_CERTIFICATE, 20L, null));
        assertTrue(error.getMessage().startsWith("模板渲染失败："));
    }
}
