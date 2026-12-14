package com.yu.aem.facade;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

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
 * 考务成绩域门户协作门面实现：只做委托，不含业务逻辑。
 *
 * @author cjlu
 */
@Component
public class AemPortalFacadeImpl implements AemPortalFacade
{
    @Autowired
    private AemEvaluationQuestionServiceImpl aemEvaluationQuestionService;

    @Autowired
    private AemEvaluationQuestionnaireServiceImpl aemEvaluationQuestionnaireService;

    @Autowired
    private AemEvaluationResultServiceImpl aemEvaluationResultService;

    @Autowired
    private AemEvaluationStatServiceImpl aemEvaluationStatService;

    @Autowired
    private AemExamPlanServiceImpl aemExamPlanService;

    @Autowired
    private AemExamInvigilationServiceImpl aemExamInvigilationService;

    @Autowired
    private AemGradeRecordServiceImpl aemGradeRecordService;

    @Override
    public List<AemEvaluationQuestion> selectAemEvaluationQuestionList(AemEvaluationQuestion query)
    {
        return aemEvaluationQuestionService.selectAemEvaluationQuestionList(query);
    }

    @Override
    public List<AemEvaluationQuestionnaire> selectAemEvaluationQuestionnaireList(AemEvaluationQuestionnaire query)
    {
        return aemEvaluationQuestionnaireService.selectAemEvaluationQuestionnaireList(query);
    }

    @Override
    public List<AemEvaluationResult> selectAemEvaluationResultList(AemEvaluationResult query)
    {
        return aemEvaluationResultService.selectAemEvaluationResultList(query);
    }

    @Override
    public int insertAemEvaluationResult(AemEvaluationResult result)
    {
        return aemEvaluationResultService.insertAemEvaluationResult(result);
    }

    @Override
    public List<Map<String, Object>> teacherCourseBreakdown(Long teacherId)
    {
        return aemEvaluationStatService.teacherCourseBreakdown(teacherId);
    }

    @Override
    public Map<String, Object> teacherReport(Long teacherId)
    {
        return aemEvaluationStatService.teacherReport(teacherId);
    }

    @Override
    public List<AemExamPlan> selectAemExamPlanListForPortal(AemExamPlan query)
    {
        return aemExamPlanService.selectAemExamPlanListForPortal(query);
    }

    @Override
    public AemExamPlan selectAemExamPlanByExamId(Long examId)
    {
        return aemExamPlanService.selectAemExamPlanByExamId(examId);
    }

    @Override
    public List<AemExamInvigilation> selectAemExamInvigilationList(AemExamInvigilation query)
    {
        return aemExamInvigilationService.selectAemExamInvigilationList(query);
    }

    @Override
    public List<AemGradeRecord> selectAemGradeRecordListForPortal(AemGradeRecord query)
    {
        return aemGradeRecordService.selectAemGradeRecordListForPortal(query);
    }

    @Override
    public List<AemGradeRecord> selectAemGradeRecordList(AemGradeRecord query)
    {
        return aemGradeRecordService.selectAemGradeRecordList(query);
    }

    @Override
    public int insertAemGradeRecord(AemGradeRecord record)
    {
        return aemGradeRecordService.insertAemGradeRecord(record);
    }

    @Override
    public int updateAemGradeRecord(AemGradeRecord record)
    {
        return aemGradeRecordService.updateAemGradeRecord(record);
    }
}
