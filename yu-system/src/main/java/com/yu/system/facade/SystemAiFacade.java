package com.yu.system.facade;

import com.yu.common.office.OfficeTask;
import com.yu.system.domain.SysAiChatRecord;
import com.yu.system.domain.SysAiEvalCase;
import com.yu.system.domain.SysAiEvalResult;
import com.yu.system.domain.SysAiEvalRun;
import com.yu.system.domain.SysAiKnowledge;
import java.util.List;
import java.util.Map;

/**
 * 系统域 AI 门面（A-2）。
 *
 * <p>管理端只通过本门面使用 AI 对话、评测、知识库与大模型通道能力，不再直接依赖 system 服务实现。</p>
 *
 * @author cjlu
 */
public interface SystemAiFacade
{
    /** 委托 {@code SysAiChatServiceImpl#selectChatStat}。 */
    Map<String, Object> selectChatStat(SysAiChatRecord sysAiChatRecord, int trendDays, int unmatchedLimit);

    /** 委托 {@code SysAiChatServiceImpl#selectSysAiChatRecordByRecordId}。 */
    SysAiChatRecord selectSysAiChatRecordByRecordId(Long recordId);

    /** 委托 {@code SysAiChatServiceImpl#selectSysAiChatRecordList}。 */
    List<SysAiChatRecord> selectSysAiChatRecordList(SysAiChatRecord sysAiChatRecord);

    /** 委托 {@code SysAiChatServiceImpl#suggestQuestions}。 */
    List<String> suggestQuestions(int limit);

    /** 委托 {@code SysAiEvalServiceImpl#deleteEvalCaseByIds}。 */
    int deleteEvalCaseByIds(Long[] caseIds);

    /** 委托 {@code SysAiEvalServiceImpl#evaluate}。 */
    SysAiEvalRun evaluate(String triggerType, String operator);

    /** 委托 {@code SysAiEvalServiceImpl#insertEvalCase}。 */
    int insertEvalCase(SysAiEvalCase evalCase);

    /** 委托 {@code SysAiEvalServiceImpl#selectEvalCaseById}。 */
    SysAiEvalCase selectEvalCaseById(Long caseId);

    /** 委托 {@code SysAiEvalServiceImpl#selectEvalCaseList}。 */
    List<SysAiEvalCase> selectEvalCaseList(SysAiEvalCase evalCase);

    /** 委托 {@code SysAiEvalServiceImpl#selectEvalRunById}。 */
    SysAiEvalRun selectEvalRunById(Long runId);

    /** 委托 {@code SysAiEvalServiceImpl#selectEvalRunList}。 */
    List<SysAiEvalRun> selectEvalRunList(SysAiEvalRun run);

    /** 委托 {@code SysAiEvalServiceImpl#selectResultsByRunId}。 */
    List<SysAiEvalResult> selectResultsByRunId(Long runId);

    /** 委托 {@code SysAiEvalServiceImpl#updateEvalCase}。 */
    int updateEvalCase(SysAiEvalCase evalCase);

    /** 委托 {@code SysAiKnowledgeServiceImpl#deleteSysAiKnowledgeByKnowledgeIds}。 */
    int deleteSysAiKnowledgeByKnowledgeIds(Long[] knowledgeIds);

    /** 委托 {@code SysAiKnowledgeServiceImpl#insertSysAiKnowledge}。 */
    int insertSysAiKnowledge(SysAiKnowledge sysAiKnowledge);

    /** 委托 {@code SysAiKnowledgeServiceImpl#listEnabled}。 */
    List<SysAiKnowledge> listEnabled();

    /** 委托 {@code SysAiKnowledgeServiceImpl#minScore}。 */
    double minScore();

    /** 委托 {@code SysAiKnowledgeServiceImpl#selectCategoryStat}。 */
    List<Map<String, Object>> selectCategoryStat();

    /** 委托 {@code SysAiKnowledgeServiceImpl#selectHotKnowledge}。 */
    List<Map<String, Object>> selectHotKnowledge(int limit);

    /** 委托 {@code SysAiKnowledgeServiceImpl#selectSysAiKnowledgeByKnowledgeId}。 */
    SysAiKnowledge selectSysAiKnowledgeByKnowledgeId(Long knowledgeId);

    /** 委托 {@code SysAiKnowledgeServiceImpl#selectSysAiKnowledgeList}。 */
    List<SysAiKnowledge> selectSysAiKnowledgeList(SysAiKnowledge sysAiKnowledge);

    /** 委托 {@code SysAiKnowledgeServiceImpl#updateSysAiKnowledge}。 */
    int updateSysAiKnowledge(SysAiKnowledge sysAiKnowledge);

    /** 委托 {@code AiChatTaskServiceImpl#submit}。 */
    OfficeTask submit(String question, String scene);

    /** 委托 {@code AiLlmClientImpl#describeEngine}。 */
    String describeEngine();

    /** 委托 {@code AiLlmClientImpl#isEnabled}。 */
    boolean isEnabled();
}
