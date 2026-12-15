package com.yu.system.facade;

import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.system.service.impl.SysAiChatServiceImpl;
import com.yu.system.service.impl.SysAiEvalServiceImpl;
import com.yu.system.service.impl.SysAiKnowledgeServiceImpl;
import com.yu.system.service.impl.AiChatTaskServiceImpl;
import com.yu.system.service.impl.AiLlmClientImpl;

/**
 * 系统域 AI 门面（A-2）：只验证逐方法原样委托。
 *
 * @author cjlu
 */
@ExtendWith(MockitoExtension.class)
class SystemAiFacadeImplTest
{
    @Mock
    private SysAiChatServiceImpl sysAiChatServiceImpl;

    @Mock
    private SysAiEvalServiceImpl sysAiEvalServiceImpl;

    @Mock
    private SysAiKnowledgeServiceImpl sysAiKnowledgeServiceImpl;

    @Mock
    private AiChatTaskServiceImpl aiChatTaskServiceImpl;

    @Mock
    private AiLlmClientImpl aiLlmClientImpl;

    @InjectMocks
    private SystemAiFacadeImpl facade;

    @Test
    @DisplayName("SysAiChatServiceImpl 方法原样委托")
    void delegates_SysAiChatServiceImpl()
    {
        facade.selectChatStat(null, 0, 0);
        verify(sysAiChatServiceImpl).selectChatStat(null, 0, 0);

        facade.selectSysAiChatRecordByRecordId(0L);
        verify(sysAiChatServiceImpl).selectSysAiChatRecordByRecordId(0L);

        facade.selectSysAiChatRecordList(null);
        verify(sysAiChatServiceImpl).selectSysAiChatRecordList(null);

        facade.suggestQuestions(0);
        verify(sysAiChatServiceImpl).suggestQuestions(0);
    }

    @Test
    @DisplayName("SysAiEvalServiceImpl 方法原样委托")
    void delegates_SysAiEvalServiceImpl()
    {
        facade.deleteEvalCaseByIds((Long[]) null);
        verify(sysAiEvalServiceImpl).deleteEvalCaseByIds((Long[]) null);

        facade.evaluate(null, null);
        verify(sysAiEvalServiceImpl).evaluate(null, null);

        facade.insertEvalCase(null);
        verify(sysAiEvalServiceImpl).insertEvalCase(null);

        facade.selectEvalCaseById(0L);
        verify(sysAiEvalServiceImpl).selectEvalCaseById(0L);

        facade.selectEvalCaseList(null);
        verify(sysAiEvalServiceImpl).selectEvalCaseList(null);

        facade.selectEvalRunById(0L);
        verify(sysAiEvalServiceImpl).selectEvalRunById(0L);

        facade.selectEvalRunList(null);
        verify(sysAiEvalServiceImpl).selectEvalRunList(null);

        facade.selectResultsByRunId(0L);
        verify(sysAiEvalServiceImpl).selectResultsByRunId(0L);

        facade.updateEvalCase(null);
        verify(sysAiEvalServiceImpl).updateEvalCase(null);
    }

    @Test
    @DisplayName("SysAiKnowledgeServiceImpl 方法原样委托")
    void delegates_SysAiKnowledgeServiceImpl()
    {
        facade.deleteSysAiKnowledgeByKnowledgeIds((Long[]) null);
        verify(sysAiKnowledgeServiceImpl).deleteSysAiKnowledgeByKnowledgeIds((Long[]) null);

        facade.insertSysAiKnowledge(null);
        verify(sysAiKnowledgeServiceImpl).insertSysAiKnowledge(null);

        facade.listEnabled();
        verify(sysAiKnowledgeServiceImpl).listEnabled();

        facade.minScore();
        verify(sysAiKnowledgeServiceImpl).minScore();

        facade.selectCategoryStat();
        verify(sysAiKnowledgeServiceImpl).selectCategoryStat();

        facade.selectHotKnowledge(0);
        verify(sysAiKnowledgeServiceImpl).selectHotKnowledge(0);

        facade.selectSysAiKnowledgeByKnowledgeId(0L);
        verify(sysAiKnowledgeServiceImpl).selectSysAiKnowledgeByKnowledgeId(0L);

        facade.selectSysAiKnowledgeList(null);
        verify(sysAiKnowledgeServiceImpl).selectSysAiKnowledgeList(null);

        facade.updateSysAiKnowledge(null);
        verify(sysAiKnowledgeServiceImpl).updateSysAiKnowledge(null);
    }

    @Test
    @DisplayName("AiChatTaskServiceImpl 方法原样委托")
    void delegates_AiChatTaskServiceImpl()
    {
        facade.submit(null, null);
        verify(aiChatTaskServiceImpl).submit(null, null);
    }

    @Test
    @DisplayName("AiLlmClientImpl 方法原样委托")
    void delegates_AiLlmClientImpl()
    {
        facade.describeEngine();
        verify(aiLlmClientImpl).describeEngine();

        facade.isEnabled();
        verify(aiLlmClientImpl).isEnabled();
    }
}
