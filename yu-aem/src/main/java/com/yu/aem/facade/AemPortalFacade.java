package com.yu.aem.facade;

import java.util.List;
import java.util.Map;

import com.yu.aem.domain.AemEvaluationQuestion;
import com.yu.aem.domain.AemEvaluationQuestionnaire;
import com.yu.aem.domain.AemEvaluationResult;
import com.yu.aem.domain.AemExamInvigilation;
import com.yu.aem.domain.AemExamPlan;
import com.yu.aem.domain.AemGradeRecord;

/**
 * 考务成绩域门户协作门面（A-2）。
 *
 * <p>门户只通过本门面读取考试安排、监考、成绩与教学评价能力，不再直接依赖
 * {@code com.yu.aem.service.impl} 下的具体实现。</p>
 *
 * @author cjlu
 */
public interface AemPortalFacade
{
    /**
     * 查询教学评价题目列表。
     *
     * @param query 查询条件
     * @return 题目列表
     */
    List<AemEvaluationQuestion> selectAemEvaluationQuestionList(AemEvaluationQuestion query);

    /**
     * 查询评价问卷列表。
     *
     * @param query 查询条件
     * @return 问卷列表
     */
    List<AemEvaluationQuestionnaire> selectAemEvaluationQuestionnaireList(AemEvaluationQuestionnaire query);

    /**
     * 查询评价结果列表。
     *
     * @param query 查询条件
     * @return 结果列表
     */
    List<AemEvaluationResult> selectAemEvaluationResultList(AemEvaluationResult query);

    /**
     * 新增评价结果。
     *
     * @param result 评价结果
     * @return 影响行数
     */
    int insertAemEvaluationResult(AemEvaluationResult result);

    /**
     * 教师课程评价明细。
     *
     * @param teacherId 教师 ID
     * @return 明细
     */
    List<Map<String, Object>> teacherCourseBreakdown(Long teacherId);

    /**
     * 教师评价报告。
     *
     * @param teacherId 教师 ID
     * @return 报告
     */
    Map<String, Object> teacherReport(Long teacherId);

    /**
     * 门户考试安排列表。
     *
     * @param query 查询条件
     * @return 考试安排列表
     */
    List<AemExamPlan> selectAemExamPlanListForPortal(AemExamPlan query);

    /**
     * 按 ID 查询考试安排。
     *
     * @param examId 考试 ID
     * @return 考试安排
     */
    AemExamPlan selectAemExamPlanByExamId(Long examId);

    /**
     * 查询监考列表。
     *
     * @param query 查询条件
     * @return 监考列表
     */
    List<AemExamInvigilation> selectAemExamInvigilationList(AemExamInvigilation query);

    /**
     * 门户成绩列表。
     *
     * @param query 查询条件
     * @return 成绩列表
     */
    List<AemGradeRecord> selectAemGradeRecordListForPortal(AemGradeRecord query);

    /**
     * 查询成绩列表。
     *
     * @param query 查询条件
     * @return 成绩列表
     */
    List<AemGradeRecord> selectAemGradeRecordList(AemGradeRecord query);

    /**
     * 新增成绩记录。
     *
     * @param record 成绩记录
     * @return 影响行数
     */
    int insertAemGradeRecord(AemGradeRecord record);

    /**
     * 修改成绩记录。
     *
     * @param record 成绩记录
     * @return 影响行数
     */
    int updateAemGradeRecord(AemGradeRecord record);
}
