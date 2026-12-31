package com.yu.aem.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import com.yu.aem.controller.dto.AemExamPlanForm;
import com.yu.aem.controller.dto.AemGpaAlgorithmConfigForm;
import com.yu.aem.controller.dto.AemGradeRecordForm;
import com.yu.aem.controller.dto.AemGradeReviewForm;
import com.yu.aem.domain.AemEvaluationQuestion;
import com.yu.aem.domain.AemExamInvigilation;
import com.yu.aem.domain.AemExamPlan;
import com.yu.aem.domain.AemExamSeat;
import com.yu.aem.domain.AemGpaAlgorithmConfig;
import com.yu.aem.domain.AemGradeImportResult;
import com.yu.aem.domain.AemGradeRecord;
import com.yu.aem.domain.AemGradeReview;
import com.yu.aem.domain.AemGradeStatistics;
import com.yu.aem.service.impl.AemEvaluationQuestionServiceImpl;
import com.yu.aem.service.impl.AemExamInvigilationServiceImpl;
import com.yu.aem.service.impl.AemExamPlanServiceImpl;
import com.yu.aem.service.impl.AemExamSeatServiceImpl;
import com.yu.aem.service.impl.AemGradeRecordServiceImpl;
import com.yu.aem.service.impl.AemGradeReviewServiceImpl;
import com.yu.aem.service.impl.AemGradeStatisticsServiceImpl;
import com.yu.aem.service.impl.GpaAlgorithmConfigServiceImpl;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.core.page.TableDataInfo;
import com.yu.common.exception.ServiceException;
import com.yu.common.office.OfficeTaskService;
import com.yu.common.utils.poi.ExcelUtil;
import com.yu.common.utils.web.PageUtils;

/**
 * yu-aem 控制器补充测试：导出/模板/导入端点、编辑映射与统计维度查询。
 */
@ExtendWith(MockitoExtension.class)
@SuppressWarnings({ "rawtypes", "unchecked" })
class AemControllerExtraTest
{
    @Mock
    private AemExamInvigilationServiceImpl invigilationService;
    @Mock
    private AemExamSeatServiceImpl seatService;
    @Mock
    private AemEvaluationQuestionServiceImpl questionService;
    @Mock
    private AemGradeStatisticsServiceImpl statisticsService;
    @Mock
    private AemGradeReviewServiceImpl reviewService;
    @Mock
    private AemExamPlanServiceImpl examPlanService;
    @Mock
    private GpaAlgorithmConfigServiceImpl gpaConfigService;
    @Mock
    private AemGradeRecordServiceImpl gradeRecordService;
    @Mock
    private OfficeTaskService officeTaskService;

    @AfterEach
    void tearDown()
    {
        SecurityContextHolder.clearContext();
    }

    private void loginAdmin()
    {
        SysUser user = new SysUser();
        user.setUserId(1L);
        user.setUserName("admin");
        LoginUser loginUser = new LoginUser();
        loginUser.setUser(user);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(loginUser, null));
    }

    private static MultipartFile file() throws Exception
    {
        MultipartFile file = mock(MultipartFile.class);
        when(file.getInputStream()).thenReturn(new ByteArrayInputStream(new byte[] { 1 }));
        return file;
    }

    @Test
    @DisplayName("监考/座位/评教题目控制器：export、importData 与 importTemplate 端点")
    void invigilationSeatQuestionImportExport() throws Exception
    {
        loginAdmin();
        when(invigilationService.selectAemExamInvigilationList(any(AemExamInvigilation.class)))
                .thenReturn(new ArrayList<>());
        when(seatService.selectAemExamSeatList(any(AemExamSeat.class))).thenReturn(new ArrayList<>());
        when(questionService.selectAemEvaluationQuestionList(any(AemEvaluationQuestion.class)))
                .thenReturn(new ArrayList<>());
        when(invigilationService.importInvigilation(anyList(), eq("admin"))).thenReturn(2);
        when(seatService.importSeat(anyList(), eq("admin"))).thenReturn(1);
        when(questionService.importQuestion(anyList(), eq("admin"))).thenReturn(3);
        MockHttpServletResponse resp = new MockHttpServletResponse();

        AemExamInvigilationController invCtrl = new AemExamInvigilationController();
        ReflectionTestUtils.setField(invCtrl, "aemExamInvigilationService", invigilationService);
        AemExamSeatController seatCtrl = new AemExamSeatController();
        ReflectionTestUtils.setField(seatCtrl, "aemExamSeatService", seatService);
        AemEvaluationQuestionController qCtrl = new AemEvaluationQuestionController();
        ReflectionTestUtils.setField(qCtrl, "aemEvaluationQuestionService", questionService);

        try (MockedConstruction<ExcelUtil> mc = mockConstruction(ExcelUtil.class, (m, c) ->
                when(m.importExcel(any(InputStream.class))).thenReturn(new ArrayList<>())))
        {
            invCtrl.export(resp, new AemExamInvigilation());
            AjaxResult invImport = invCtrl.importData(file());
            assertTrue(String.valueOf(invImport.get(AjaxResult.MSG_TAG)).contains("2"));
            invCtrl.importTemplate(resp);

            seatCtrl.export(resp, new AemExamSeat());
            AjaxResult seatImport = seatCtrl.importData(file());
            assertTrue(String.valueOf(seatImport.get(AjaxResult.MSG_TAG)).contains("1"));
            seatCtrl.importTemplate(resp);

            qCtrl.export(resp, new AemEvaluationQuestion());
            AjaxResult qImport = qCtrl.importData(file(), false);
            assertTrue(String.valueOf(qImport.get(AjaxResult.MSG_TAG)).contains("3"));
            qCtrl.importTemplate(resp);

            assertEquals(9, mc.constructed().size());
        }
    }

    @Test
    @DisplayName("成绩统计/复核/考试安排/GPA配置控制器：导出、编辑与分维度统计")
    void statisticsReviewPlanGpaEndpoints()
    {
        when(statisticsService.selectAemGradeStatisticsList(any(AemGradeStatistics.class)))
                .thenReturn(new ArrayList<>());
        when(statisticsService.statByTeacher(1L)).thenReturn(List.of(Map.of("teacher", "t1")));
        when(statisticsService.statByMajor(1L)).thenReturn(List.of(Map.of("major", "m1")));
        when(reviewService.selectAemGradeReviewList(any(AemGradeReview.class))).thenReturn(new ArrayList<>());
        when(reviewService.updateAemGradeReview(any(AemGradeReview.class))).thenReturn(1);
        when(examPlanService.selectAemExamPlanList(any(AemExamPlan.class))).thenReturn(new ArrayList<>());
        when(examPlanService.updateAemExamPlan(any(AemExamPlan.class))).thenReturn(1);
        when(gpaConfigService.selectAlgorithmConfigList(any(AemGpaAlgorithmConfig.class)))
                .thenReturn(new ArrayList<>());
        when(gpaConfigService.updateAlgorithmConfig(any(AemGpaAlgorithmConfig.class))).thenReturn(1);

        AemGradeStatisticsController statCtrl = new AemGradeStatisticsController();
        ReflectionTestUtils.setField(statCtrl, "aemGradeStatisticsService", statisticsService);
        AemGradeReviewController reviewCtrl = new AemGradeReviewController();
        ReflectionTestUtils.setField(reviewCtrl, "aemGradeReviewService", reviewService);
        AemExamPlanController planCtrl = new AemExamPlanController();
        ReflectionTestUtils.setField(planCtrl, "aemExamPlanService", examPlanService);
        ReflectionTestUtils.setField(planCtrl, "aemExamSeatService", seatService);
        ReflectionTestUtils.setField(planCtrl, "aemExamInvigilationService", invigilationService);
        GpaAlgorithmConfigController gpaCtrl = new GpaAlgorithmConfigController();
        ReflectionTestUtils.setField(gpaCtrl, "gpaAlgorithmConfigService", gpaConfigService);

        MockHttpServletResponse resp = new MockHttpServletResponse();
        try (MockedConstruction<ExcelUtil> mc = mockConstruction(ExcelUtil.class))
        {
            statCtrl.export(resp, new AemGradeStatistics());
            reviewCtrl.export(resp, new AemGradeReview());
            planCtrl.export(resp, new AemExamPlan());
            gpaCtrl.export(resp, new AemGpaAlgorithmConfig());
            assertEquals(4, mc.constructed().size());
        }
        try (MockedStatic<PageUtils> pageUtils = mockStatic(PageUtils.class))
        {
            TableDataInfo teacher = statCtrl.byTeacher(1L);
            TableDataInfo major = statCtrl.byMajor(1L);
            assertEquals(1, teacher.getRows().size());
            assertEquals(1, major.getRows().size());
        }
        assertTrue(reviewCtrl.edit(new AemGradeReviewForm()).isSuccess());
        assertTrue(planCtrl.edit(new AemExamPlanForm()).isSuccess());
        assertTrue(gpaCtrl.edit(new AemGpaAlgorithmConfigForm()).isSuccess());
    }

    @Test
    @DisplayName("成绩记录控制器：编辑、导入同步/异步校验、模板与导出")
    void gradeRecordEndpoints() throws Exception
    {
        loginAdmin();
        when(gradeRecordService.selectAemGradeRecordList(any(AemGradeRecord.class))).thenReturn(new ArrayList<>());
        when(gradeRecordService.updateAemGradeRecord(any(AemGradeRecord.class))).thenReturn(1);
        AemGradeImportResult result = mock(AemGradeImportResult.class);
        when(result.summaryMessage()).thenReturn("导入完成");
        when(gradeRecordService.importGrade(anyList(), eq("admin"), eq("GPA4"))).thenReturn(result);
        MockHttpServletResponse resp = new MockHttpServletResponse();

        AemGradeRecordController ctrl = new AemGradeRecordController();
        ReflectionTestUtils.setField(ctrl, "aemGradeRecordService", gradeRecordService);
        ReflectionTestUtils.setField(ctrl, "officeTaskService", officeTaskService);

        try (MockedConstruction<ExcelUtil> mc = mockConstruction(ExcelUtil.class, (m, c) ->
                when(m.importExcel(any(InputStream.class))).thenReturn(new ArrayList<>())))
        {
            ctrl.export(resp, new AemGradeRecord());
            assertTrue(ctrl.edit(new AemGradeRecordForm()).isSuccess());
            AjaxResult imported = ctrl.importData(file(), "GPA4");
            assertEquals("导入完成", imported.get(AjaxResult.MSG_TAG));
            ctrl.importTemplate(resp);
            assertEquals(3, mc.constructed().size());
        }
        ServiceException ex = assertThrows(ServiceException.class, () -> ctrl.importDataAsync(null, null));
        assertTrue(ex.getMessage().contains("请选择要导入的成绩文件"));
        verify(gradeRecordService).importGrade(anyList(), eq("admin"), eq("GPA4"));
    }
}
