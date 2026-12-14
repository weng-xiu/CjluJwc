package com.yu.aem.facade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Collections;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.aem.domain.AemEvaluationQuestion;
import com.yu.aem.domain.AemEvaluationQuestionnaire;
import com.yu.aem.domain.AemEvaluationResult;
import com.yu.aem.domain.AemExamInvigilation;
import com.yu.aem.domain.AemExamPlan;
import com.yu.aem.domain.AemGradeRecord;
import com.yu.aem.service.impl.AemEvaluationQuestionServiceImpl;
import com.yu.aem.service.impl.AemEvaluationQuestionnaireServiceImpl;
import com.yu.aem.service.impl.AemEvaluationResultServiceImpl;
import com.yu.aem.service.impl.AemEvaluationStatServiceImpl;
import com.yu.aem.service.impl.AemExamInvigilationServiceImpl;
import com.yu.aem.service.impl.AemExamPlanServiceImpl;
import com.yu.aem.service.impl.AemGradeRecordServiceImpl;

/**
 * A-2 考务成绩域门户协作门面：只验证「逐方法原样委托」。
 *
 * @author cjlu
 */
@ExtendWith(MockitoExtension.class)
class AemPortalFacadeImplTest
{
    @Mock
    private AemEvaluationQuestionServiceImpl aemEvaluationQuestionService;

    @Mock
    private AemEvaluationQuestionnaireServiceImpl aemEvaluationQuestionnaireService;

    @Mock
    private AemEvaluationResultServiceImpl aemEvaluationResultService;

    @Mock
    private AemEvaluationStatServiceImpl aemEvaluationStatService;

    @Mock
    private AemExamPlanServiceImpl aemExamPlanService;

    @Mock
    private AemExamInvigilationServiceImpl aemExamInvigilationService;

    @Mock
    private AemGradeRecordServiceImpl aemGradeRecordService;

    @InjectMocks
    private AemPortalFacadeImpl facade;

    @Test
    @DisplayName("教学评价方法原样委托")
    void evaluationMethods_delegate()
    {
        AemEvaluationQuestion question = new AemEvaluationQuestion();
        AemEvaluationQuestionnaire questionnaire = new AemEvaluationQuestionnaire();
        AemEvaluationResult result = new AemEvaluationResult();
        org.mockito.Mockito.when(aemEvaluationQuestionService.selectAemEvaluationQuestionList(org.mockito.ArgumentMatchers.any()))
                .thenReturn(Collections.singletonList(question));
        org.mockito.Mockito.when(aemEvaluationQuestionnaireService.selectAemEvaluationQuestionnaireList(org.mockito.ArgumentMatchers.any()))
                .thenReturn(Collections.singletonList(questionnaire));
        org.mockito.Mockito.when(aemEvaluationResultService.selectAemEvaluationResultList(org.mockito.ArgumentMatchers.any()))
                .thenReturn(Collections.singletonList(result));
        org.mockito.Mockito.when(aemEvaluationResultService.insertAemEvaluationResult(result)).thenReturn(1);
        org.mockito.Mockito.when(aemEvaluationStatService.teacherCourseBreakdown(1L))
                .thenReturn(Collections.singletonList(Collections.emptyMap()));
        org.mockito.Mockito.when(aemEvaluationStatService.teacherReport(1L)).thenReturn(Collections.emptyMap());

        assertEquals(1, facade.selectAemEvaluationQuestionList(new AemEvaluationQuestion()).size());
        assertEquals(1, facade.selectAemEvaluationQuestionnaireList(new AemEvaluationQuestionnaire()).size());
        assertEquals(1, facade.selectAemEvaluationResultList(new AemEvaluationResult()).size());
        assertEquals(1, facade.insertAemEvaluationResult(result));
        assertEquals(1, facade.teacherCourseBreakdown(1L).size());
        Map<String, Object> report = facade.teacherReport(1L);
        assertEquals(0, report.size());
    }

    @Test
    @DisplayName("考试安排、监考与成绩方法原样委托")
    void examGradeMethods_delegate()
    {
        AemExamPlan plan = new AemExamPlan();
        AemExamInvigilation invigilation = new AemExamInvigilation();
        AemGradeRecord record = new AemGradeRecord();
        org.mockito.Mockito.when(aemExamPlanService.selectAemExamPlanListForPortal(org.mockito.ArgumentMatchers.any()))
                .thenReturn(Collections.singletonList(plan));
        org.mockito.Mockito.when(aemExamPlanService.selectAemExamPlanByExamId(1L)).thenReturn(plan);
        org.mockito.Mockito.when(aemExamInvigilationService.selectAemExamInvigilationList(org.mockito.ArgumentMatchers.any()))
                .thenReturn(Collections.singletonList(invigilation));
        org.mockito.Mockito.when(aemGradeRecordService.selectAemGradeRecordListForPortal(org.mockito.ArgumentMatchers.any()))
                .thenReturn(Collections.singletonList(record));
        org.mockito.Mockito.when(aemGradeRecordService.selectAemGradeRecordList(org.mockito.ArgumentMatchers.any()))
                .thenReturn(Collections.singletonList(record));
        org.mockito.Mockito.when(aemGradeRecordService.insertAemGradeRecord(record)).thenReturn(1);
        org.mockito.Mockito.when(aemGradeRecordService.updateAemGradeRecord(record)).thenReturn(1);

        assertEquals(1, facade.selectAemExamPlanListForPortal(new AemExamPlan()).size());
        assertSame(plan, facade.selectAemExamPlanByExamId(1L));
        assertEquals(1, facade.selectAemExamInvigilationList(new AemExamInvigilation()).size());
        assertEquals(1, facade.selectAemGradeRecordListForPortal(new AemGradeRecord()).size());
        assertEquals(1, facade.selectAemGradeRecordList(new AemGradeRecord()).size());
        assertEquals(1, facade.insertAemGradeRecord(record));
        assertEquals(1, facade.updateAemGradeRecord(record));
    }
}
