package com.yu.web.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletResponse;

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
import com.yu.common.exception.UtilException;
import com.yu.web.domain.StatusReportBatch;
import com.yu.web.domain.StatusStudentVo;
import com.yu.web.domain.StatusTeacherVo;
import com.yu.web.mapper.StatusReportMapper;

/**
 * 状态数据上报服务分支测试（G5 覆盖率爬坡 · V6.44 · yu-admin）。
 *
 * <p>与 {@code StatusReportServiceImplTest}（导出主链路）互补，覆盖四类数据分发、
 * 预览脱敏、批次状态机与异常出口：</p>
 * <p>① 四种上报类型的 Mapper 分发与未知类型拒绝；② 预览脱敏只改学籍/教师两类，
 * 且「空值、过短值、正好等于头尾长度」原样返回；③ 批次生成的三道校验（类型/年度/范围）
 * 与「全校 / 指定院系 / 院系名为空」三种命名；④ 标记上报、作废、删除三条状态机
 * 的非法流转；⑤ 导出时批次不存在、类型不支持、响应流写出失败三种异常。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class StatusReportServiceImplExtraTest
{
    private static final String TYPE_STUDENT = "01";

    private static final String TYPE_COURSE = "02";

    private static final String TYPE_GRADE = "03";

    private static final String TYPE_TEACHER = "04";

    @Mock
    private StatusReportMapper statusReportMapper;

    @InjectMocks
    private StatusReportServiceImpl service;

    @Test
    @DisplayName("字段映射与院系下拉：原样委托 Mapper")
    void fieldAndDeptOptionsDelegate()
    {
        List<java.util.Map<String, Object>> depts = new ArrayList<>();
        when(statusReportMapper.selectFieldList(TYPE_STUDENT)).thenReturn(new ArrayList<>());
        when(statusReportMapper.selectDeptOptions()).thenReturn(depts);

        assertTrue(service.selectFieldList(TYPE_STUDENT).isEmpty());
        assertEquals(depts, service.selectDeptOptions());
    }

    @Test
    @DisplayName("上报数据分发：四个类型各走各的 Mapper，年度去空格、院系为空按全校(0)")
    void reportDataDispatch()
    {
        when(statusReportMapper.selectStudentReport("2026", 0L)).thenReturn(new ArrayList<>());
        when(statusReportMapper.selectCourseReport("2026", 0L)).thenReturn(new ArrayList<>());
        when(statusReportMapper.selectGradeReport("2026", 0L)).thenReturn(new ArrayList<>());
        when(statusReportMapper.selectTeacherReport("2026", 0L)).thenReturn(new ArrayList<>());

        assertNotNull(service.selectReportData(TYPE_STUDENT, " 2026 ", null));
        assertNotNull(service.selectReportData(TYPE_COURSE, "2026", 0L));
        assertNotNull(service.selectReportData(TYPE_GRADE, "2026", 0L));
        assertNotNull(service.selectReportData(TYPE_TEACHER, "2026", 0L));

        verify(statusReportMapper).selectStudentReport("2026", 0L);
        verify(statusReportMapper).selectCourseReport("2026", 0L);
        verify(statusReportMapper).selectGradeReport("2026", 0L);
        verify(statusReportMapper).selectTeacherReport("2026", 0L);

        when(statusReportMapper.selectStudentReport("", 0L)).thenReturn(new ArrayList<>());
        assertNotNull(service.selectReportData(TYPE_STUDENT, null, null));

        ServiceException exception = assertThrows(ServiceException.class,
                () -> service.selectReportData("99", "2026", 0L));
        assertEquals("不支持的上报类型：99", exception.getMessage());
    }

    @Test
    @DisplayName("预览脱敏：学生身份证前6后4、教师手机前3后4，过短/空值原样返回")
    void previewMasksSensitiveFields()
    {
        StatusStudentVo longId = student("110101199001011234");
        StatusStudentVo shortId = student("123");
        StatusStudentVo emptyId = student("");
        StatusStudentVo nullId = student(null);
        when(statusReportMapper.selectStudentReport("2026", 0L))
                .thenReturn(new ArrayList<>(Arrays.asList(longId, shortId, emptyId, nullId)));

        List<?> students = service.selectReportDataForPreview(TYPE_STUDENT, "2026", null);
        assertEquals("110101****1234", ((StatusStudentVo) students.get(0)).getGmsfhm());
        assertEquals("123", ((StatusStudentVo) students.get(1)).getGmsfhm(), "短于头尾长度不脱敏");
        assertEquals("", ((StatusStudentVo) students.get(2)).getGmsfhm());
        assertNull(((StatusStudentVo) students.get(3)).getGmsfhm());

        StatusTeacherVo teacher = new StatusTeacherVo();
        teacher.setLxdh("13800138000");
        StatusTeacherVo shortPhone = new StatusTeacherVo();
        shortPhone.setLxdh("12345");
        when(statusReportMapper.selectTeacherReport("2026", 0L))
                .thenReturn(new ArrayList<>(Arrays.asList(teacher, shortPhone)));

        List<?> teachers = service.selectReportDataForPreview(TYPE_TEACHER, "2026", null);
        assertEquals("138****8000", ((StatusTeacherVo) teachers.get(0)).getLxdh());
        assertEquals("12345", ((StatusTeacherVo) teachers.get(1)).getLxdh());

        // 课程/成绩两类不脱敏，原样返回
        when(statusReportMapper.selectCourseReport("2026", 0L)).thenReturn(new ArrayList<>());
        assertTrue(service.selectReportDataForPreview(TYPE_COURSE, "2026", null).isEmpty());
    }

    @Test
    @DisplayName("类型名称：四类中文名，未知类型给「未知类型」")
    void reportTypeNames()
    {
        assertEquals("学生基本信息", service.reportTypeName(TYPE_STUDENT));
        assertEquals("课程基本信息", service.reportTypeName(TYPE_COURSE));
        assertEquals("成绩信息", service.reportTypeName(TYPE_GRADE));
        assertEquals("教师基本信息", service.reportTypeName(TYPE_TEACHER));
        assertEquals("未知类型", service.reportTypeName("99"));
    }

    @Test
    @DisplayName("批次查询：列表委托 Mapper，按 ID 查询时空 ID 直接返回 null")
    void batchQueries()
    {
        StatusReportBatch query = new StatusReportBatch();
        List<StatusReportBatch> rows = new ArrayList<>(List.of(batch(1L, "0")));
        when(statusReportMapper.selectBatchList(query)).thenReturn(rows);
        when(statusReportMapper.selectBatchById(1L)).thenReturn(rows.get(0));

        assertEquals(rows, service.selectBatchList(query));
        assertSame(rows.get(0), service.selectBatchById(1L));
        assertNull(service.selectBatchById(null));
        verify(statusReportMapper, never()).selectBatchById(null);
    }

    @Test
    @DisplayName("生成批次：类型/年度缺失即拒，全校与指定院系两种命名都留痕行数")
    void generateBatchValidationAndNaming()
    {
        StatusReportBatch noType = new StatusReportBatch();
        assertEquals("请选择上报类型",
                assertThrows(ServiceException.class, () -> service.generateBatch(noType, "tester")).getMessage());

        StatusReportBatch noYear = new StatusReportBatch();
        noYear.setReportType(TYPE_STUDENT);
        assertEquals("请填写上报年度",
                assertThrows(ServiceException.class, () -> service.generateBatch(noYear, "tester")).getMessage());

        when(statusReportMapper.selectStudentReport("2026", 0L))
                .thenReturn(new ArrayList<>(Arrays.asList(student(null), student(null))));
        StatusReportBatch school = new StatusReportBatch();
        school.setReportType(TYPE_STUDENT);
        school.setReportYear("2026");
        StatusReportBatch generated = service.generateBatch(school, "tester");

        assertEquals(0L, generated.getScopeDeptId().longValue());
        assertEquals("全校", generated.getScopeDeptName());
        assertEquals(2, generated.getRowCount());
        assertEquals("2026-学生基本信息-全校", generated.getReportName());
        assertEquals("0", generated.getBatchStatus());
        assertEquals("tester", generated.getCreateBy());
        assertNotNull(generated.getGenTime());
        verify(statusReportMapper).insertBatch(generated);

        when(statusReportMapper.selectDeptNameById(10L)).thenReturn("计算机学院");
        when(statusReportMapper.selectStudentReport("2026", 10L)).thenReturn(new ArrayList<>(List.of(student(null))));
        StatusReportBatch deptBatch = new StatusReportBatch();
        deptBatch.setReportType(TYPE_STUDENT);
        deptBatch.setReportYear("2026");
        deptBatch.setScopeDeptId(10L);
        assertEquals("2026-学生基本信息-计算机学院", service.generateBatch(deptBatch, "tester").getReportName());

        // 院系名查不到（脏数据/已删除）时回落「全校」，不生成 "…-null"
        when(statusReportMapper.selectDeptNameById(11L)).thenReturn(null);
        StatusReportBatch blankName = new StatusReportBatch();
        blankName.setReportType(TYPE_STUDENT);
        blankName.setReportYear("2026");
        blankName.setScopeDeptId(11L);
        assertEquals("2026-学生基本信息-全校", service.generateBatch(blankName, "tester").getReportName());
    }

    @Test
    @DisplayName("批次状态机：不存在/已作废/已上报三种非法流转被拒，合法流转写正确状态")
    void batchStateMachine()
    {
        when(statusReportMapper.selectBatchById(5L)).thenReturn(null);
        assertEquals("上报批次不存在",
                assertThrows(ServiceException.class, () -> service.markSubmitted(5L, "tester")).getMessage());
        assertEquals("上报批次不存在",
                assertThrows(ServiceException.class, () -> service.cancelBatch(5L, "tester")).getMessage());
        assertEquals("上报批次不存在",
                assertThrows(ServiceException.class, () -> service.deleteBatchById(5L)).getMessage());

        when(statusReportMapper.selectBatchById(6L)).thenReturn(batch(6L, "3"));
        assertEquals("批次已作废，不能标记上报",
                assertThrows(ServiceException.class, () -> service.markSubmitted(6L, "tester")).getMessage());

        when(statusReportMapper.selectBatchById(7L)).thenReturn(batch(7L, "2"));
        assertEquals("批次已上报，请先与上级平台确认后再处理",
                assertThrows(ServiceException.class, () -> service.cancelBatch(7L, "tester")).getMessage());
        assertEquals("已上报批次需保留留痕，不允许删除",
                assertThrows(ServiceException.class, () -> service.deleteBatchById(7L)).getMessage());

        when(statusReportMapper.selectBatchById(8L)).thenReturn(batch(8L, "0"));
        when(statusReportMapper.updateBatch(any())).thenReturn(1);
        when(statusReportMapper.deleteBatchById(8L)).thenReturn(1);

        assertEquals(1, service.markSubmitted(8L, "tester"));
        assertEquals(1, service.cancelBatch(8L, "tester"));
        assertEquals(1, service.deleteBatchById(8L));

        ArgumentCaptor<StatusReportBatch> captor = ArgumentCaptor.forClass(StatusReportBatch.class);
        verify(statusReportMapper, times(2)).updateBatch(captor.capture());
        assertEquals("2", captor.getAllValues().get(0).getBatchStatus());
        assertNotNull(captor.getAllValues().get(0).getSubmitTime());
        assertEquals("3", captor.getAllValues().get(1).getBatchStatus());
        verify(statusReportMapper).deleteBatchById(8L);
    }

    @Test
    @DisplayName("导出异常：批次不存在与未知类型都被拒，响应流写入失败转 UtilException")
    void exportFailures() throws IOException
    {
        when(statusReportMapper.selectBatchById(any())).thenReturn(null);
        assertEquals("上报批次不存在",
                assertThrows(ServiceException.class,
                        () -> service.exportExcelBytes(TYPE_STUDENT, "2026", null, 5L, "tester")).getMessage());

        assertEquals("不支持的上报类型：99",
                assertThrows(ServiceException.class,
                        () -> service.exportExcelBytes("99", "2026", null, null, "tester")).getMessage());

        when(statusReportMapper.selectTeacherReport("2026", 0L))
                .thenReturn(new ArrayList<>(List.of(new StatusTeacherVo())));
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(response.getOutputStream()).thenThrow(new IOException("客户端断开"));

        UtilException exception = assertThrows(UtilException.class,
                () -> service.exportExcel(response, TYPE_TEACHER, "2026", null, null, "tester"));
        assertEquals("导出Excel失败，请联系网站管理员！", exception.getMessage());
        verify(response).setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
    }

    private static StatusStudentVo student(String gmsfhm)
    {
        StatusStudentVo student = new StatusStudentVo();
        student.setXm("张三");
        student.setGmsfhm(gmsfhm);
        return student;
    }

    private static StatusReportBatch batch(Long id, String status)
    {
        StatusReportBatch batch = new StatusReportBatch();
        batch.setBatchId(id);
        batch.setReportType(TYPE_STUDENT);
        batch.setReportYear("2025");
        batch.setScopeDeptId(10L);
        batch.setBatchStatus(status);
        return batch;
    }
}
