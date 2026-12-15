package com.yu.system.facade;

import com.yu.common.office.OfficeTask;
import com.yu.system.domain.SysAiChatRecord;
import com.yu.system.domain.SysAiEvalCase;
import com.yu.system.domain.SysAiEvalResult;
import com.yu.system.domain.SysAiEvalRun;
import com.yu.system.domain.SysAiKnowledge;
import com.yu.system.service.impl.AiChatTaskServiceImpl;
import com.yu.system.service.impl.AiLlmClientImpl;
import com.yu.system.service.impl.SysAiChatServiceImpl;
import com.yu.system.service.impl.SysAiEvalServiceImpl;
import com.yu.system.service.impl.SysAiKnowledgeServiceImpl;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 系统域 AI 门面（A-2）实现：只做委托，不含业务逻辑。
 *
 * @author cjlu
 */
@Component
public class SystemAiFacadeImpl implements SystemAiFacade
{
    @Autowired
    private SysAiChatServiceImpl sysAiChatServiceImpl;

    @Autowired
    private SysAiEvalServiceImpl sysAiEvalServiceImpl;

    @Autowired
    private SysAiKnowledgeServiceImpl sysAiKnowledgeServiceImpl;

    @Autowired
    private AiChatTaskServiceImpl aiChatTaskServiceImpl;

    @Autowired
    private AiLlmClientImpl aiLlmClientImpl;

    @Override
    public Map<String, Object> selectChatStat(SysAiChatRecord sysAiChatRecord, int trendDays, int unmatchedLimit)
    {
        return sysAiChatServiceImpl.selectChatStat(sysAiChatRecord, trendDays, unmatchedLimit);
    }

    @Override
    public SysAiChatRecord selectSysAiChatRecordByRecordId(Long recordId)
    {
        return sysAiChatServiceImpl.selectSysAiChatRecordByRecordId(recordId);
    }

    @Override
    public List<SysAiChatRecord> selectSysAiChatRecordList(SysAiChatRecord sysAiChatRecord)
    {
        return sysAiChatServiceImpl.selectSysAiChatRecordList(sysAiChatRecord);
    }

    @Override
    public List<String> suggestQuestions(int limit)
    {
        return sysAiChatServiceImpl.suggestQuestions(limit);
    }

    @Override
    public int deleteEvalCaseByIds(Long[] caseIds)
    {
        return sysAiEvalServiceImpl.deleteEvalCaseByIds(caseIds);
    }

    @Override
    public SysAiEvalRun evaluate(String triggerType, String operator)
    {
        return sysAiEvalServiceImpl.evaluate(triggerType, operator);
    }

    @Override
    public int insertEvalCase(SysAiEvalCase evalCase)
    {
        return sysAiEvalServiceImpl.insertEvalCase(evalCase);
    }

    @Override
    public SysAiEvalCase selectEvalCaseById(Long caseId)
    {
        return sysAiEvalServiceImpl.selectEvalCaseById(caseId);
    }

    @Override
    public List<SysAiEvalCase> selectEvalCaseList(SysAiEvalCase evalCase)
    {
        return sysAiEvalServiceImpl.selectEvalCaseList(evalCase);
    }

    @Override
    public SysAiEvalRun selectEvalRunById(Long runId)
    {
        return sysAiEvalServiceImpl.selectEvalRunById(runId);
    }

    @Override
    public List<SysAiEvalRun> selectEvalRunList(SysAiEvalRun run)
    {
        return sysAiEvalServiceImpl.selectEvalRunList(run);
    }

    @Override
    public List<SysAiEvalResult> selectResultsByRunId(Long runId)
    {
        return sysAiEvalServiceImpl.selectResultsByRunId(runId);
    }

    @Override
    public int updateEvalCase(SysAiEvalCase evalCase)
    {
        return sysAiEvalServiceImpl.updateEvalCase(evalCase);
    }

    @Override
    public int deleteSysAiKnowledgeByKnowledgeIds(Long[] knowledgeIds)
    {
        return sysAiKnowledgeServiceImpl.deleteSysAiKnowledgeByKnowledgeIds(knowledgeIds);
    }

    @Override
    public int insertSysAiKnowledge(SysAiKnowledge sysAiKnowledge)
    {
        return sysAiKnowledgeServiceImpl.insertSysAiKnowledge(sysAiKnowledge);
    }

    @Override
    public List<SysAiKnowledge> listEnabled()
    {
        return sysAiKnowledgeServiceImpl.listEnabled();
    }

    @Override
    public double minScore()
    {
        return sysAiKnowledgeServiceImpl.minScore();
    }

    @Override
    public List<Map<String, Object>> selectCategoryStat()
    {
        return sysAiKnowledgeServiceImpl.selectCategoryStat();
    }

    @Override
    public List<Map<String, Object>> selectHotKnowledge(int limit)
    {
        return sysAiKnowledgeServiceImpl.selectHotKnowledge(limit);
    }

    @Override
    public SysAiKnowledge selectSysAiKnowledgeByKnowledgeId(Long knowledgeId)
    {
        return sysAiKnowledgeServiceImpl.selectSysAiKnowledgeByKnowledgeId(knowledgeId);
    }

    @Override
    public List<SysAiKnowledge> selectSysAiKnowledgeList(SysAiKnowledge sysAiKnowledge)
    {
        return sysAiKnowledgeServiceImpl.selectSysAiKnowledgeList(sysAiKnowledge);
    }

    @Override
    public int updateSysAiKnowledge(SysAiKnowledge sysAiKnowledge)
    {
        return sysAiKnowledgeServiceImpl.updateSysAiKnowledge(sysAiKnowledge);
    }

    @Override
    public OfficeTask submit(String question, String scene)
    {
        return aiChatTaskServiceImpl.submit(question, scene);
    }

    @Override
    public String describeEngine()
    {
        return aiLlmClientImpl.describeEngine();
    }

    @Override
    public boolean isEnabled()
    {
        return aiLlmClientImpl.isEnabled();
    }
}
