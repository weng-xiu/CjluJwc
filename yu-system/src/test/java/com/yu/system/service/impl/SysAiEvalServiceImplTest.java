package com.yu.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import com.yu.system.ai.AiAnswer;
import com.yu.system.ai.AiKnowledgeHit;
import com.yu.system.domain.SysAiEvalCase;
import com.yu.system.domain.SysAiEvalResult;
import com.yu.system.domain.SysAiEvalRun;
import com.yu.system.domain.SysAiKnowledge;
import com.yu.system.mapper.SysAiEvalCaseMapper;
import com.yu.system.mapper.SysAiEvalRunMapper;
import com.yu.system.service.impl.SysAiChatServiceImpl;
import com.yu.system.service.impl.SysConfigServiceImpl;

/**
 * 智能体评测服务测试（G5 覆盖率爬坡 · yu-system）。
 *
 * <p>评测结果直接决定发布门禁，本类钉住三档命中口径、异常用例留痕、空评测集拦截，
 * 以及批次主表和逐条明细必须在同一事务内提交。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
class SysAiEvalServiceImplTest
{
    @Mock
    private SysAiEvalCaseMapper evalCaseMapper;

    @Mock
    private SysAiEvalRunMapper evalRunMapper;

    @Mock
    private SysAiChatServiceImpl chatService;

    @Mock
    private SysConfigServiceImpl configService;

    @Mock
    private TransactionTemplate transactionTemplate;

    @InjectMocks
    private SysAiEvalServiceImpl evalService;

    @Test
    @DisplayName("用例与批次查询：CRUD 委托 Mapper，新增修改自动补时间")
    void crud_delegatesAndFillsTimestamps()
    {
        SysAiEvalCase query = new SysAiEvalCase();
        List<SysAiEvalCase> cases = List.of(new SysAiEvalCase());
        when(evalCaseMapper.selectEvalCaseList(query)).thenReturn(cases);
        when(evalCaseMapper.selectEvalCaseById(1L)).thenReturn(cases.get(0));
        when(evalCaseMapper.insertEvalCase(any())).thenReturn(3);
        when(evalCaseMapper.updateEvalCase(any())).thenReturn(4);
        when(evalCaseMapper.deleteEvalCaseByIds(any())).thenReturn(5);

        assertSame(cases, evalService.selectEvalCaseList(query));
        assertSame(cases.get(0), evalService.selectEvalCaseById(1L));

        SysAiEvalCase insert = new SysAiEvalCase();
        assertEquals(3, evalService.insertEvalCase(insert));
        assertNotNull(insert.getCreateTime());
        SysAiEvalCase update = new SysAiEvalCase();
        assertEquals(4, evalService.updateEvalCase(update));
        assertNotNull(update.getUpdateTime());
        Long[] ids = { 1L, 2L };
        assertEquals(5, evalService.deleteEvalCaseByIds(ids));
        verify(evalCaseMapper).deleteEvalCaseByIds(ids);

        SysAiEvalRun runQuery = new SysAiEvalRun();
        List<SysAiEvalRun> runs = List.of(new SysAiEvalRun());
        when(evalRunMapper.selectEvalRunList(runQuery)).thenReturn(runs);
        when(evalRunMapper.selectEvalRunById(9L)).thenReturn(runs.get(0));
        List<SysAiEvalResult> results = List.of(new SysAiEvalResult());
        when(evalRunMapper.selectResultsByRunId(9L)).thenReturn(results);
        assertSame(runs, evalService.selectEvalRunList(runQuery));
        assertSame(runs.get(0), evalService.selectEvalRunById(9L));
        assertSame(results, evalService.selectResultsByRunId(9L));
    }

    @Test
    @DisplayName("空评测集：通过率为零并默认拦截，不驱动问答")
    void evaluate_noCasesBlocksGate()
    {
        when(evalCaseMapper.selectEnabledList()).thenReturn(List.of());
        runTransactionInline();

        SysAiEvalRun run = evalService.evaluate(null, "admin");

        assertEquals(SysAiEvalRun.TRIGGER_MANUAL, run.getTriggerType());
        assertEquals(0, run.getTotalCases());
        assertEquals(0, run.getPassedCases());
        assertEquals(0d, run.getPassRate());
        assertEquals(0d, run.getAvgConfidence());
        assertEquals(80d, run.getPassThreshold());
        assertEquals(SysAiEvalRun.RESULT_BLOCK, run.getResult());
        assertEquals("无启用评测用例，发布门禁默认拦截", run.getRemark());
        verifyNoInteractions(chatService);
        verify(evalRunMapper, never()).insertEvalResult(any());
    }

    @Test
    @DisplayName("知识 ID 期望：命中引用即通过，批次与明细共用同一事务写入")
    void evaluate_knowledgeIdMatchPersistsRunAndResult()
    {
        String question = "问".repeat(600);
        SysAiEvalCase evalCase = evalCase(1L, question, "11, 12", null);
        when(evalCaseMapper.selectEnabledList()).thenReturn(List.of(evalCase));
        when(configService.selectConfigByKey("ai.eval.pass.threshold")).thenReturn("50");
        when(configService.selectConfigByKey("ai.eval.min.confidence")).thenReturn("0.1");
        AiAnswer answer = answer("答".repeat(5000), AiAnswer.SOURCE_EXTRACT, 0.8d);
        answer.setModelVersion("model-1");
        answer.setReferences(List.of(hit(12L)));
        when(chatService.ask(question, 0, "eval", null, "tester", "eval")).thenReturn(answer);
        doAnswer(invocation -> {
            invocation.<SysAiEvalRun>getArgument(0).setRunId(99L);
            return 1;
        }).when(evalRunMapper).insertEvalRun(any());
        runTransactionInline();

        SysAiEvalRun run = evalService.evaluate("PUBLISH", "tester");

        assertEquals(99L, run.getRunId());
        assertEquals(SysAiEvalRun.TRIGGER_PUBLISH, run.getTriggerType());
        assertEquals("model-1", run.getModelVersion());
        assertEquals(1, run.getTotalCases());
        assertEquals(1, run.getPassedCases());
        assertEquals(100d, run.getPassRate());
        assertEquals(0.8d, run.getAvgConfidence());
        assertEquals(SysAiEvalRun.RESULT_PASS, run.getResult());
        ArgumentCaptor<SysAiEvalResult> resultCaptor = ArgumentCaptor.forClass(SysAiEvalResult.class);
        verify(evalRunMapper).insertEvalResult(resultCaptor.capture());
        SysAiEvalResult result = resultCaptor.getValue();
        assertEquals(99L, result.getRunId());
        assertEquals(500, result.getQuestion().length());
        assertEquals(4000, result.getAnswer().length());
        assertEquals("0", result.getMatched());
        assertEquals("0", result.getPassed());
        assertEquals("0", result.getModerationResult());
        verify(transactionTemplate).execute(any());
    }

    @Test
    @DisplayName("关键词与治理：关键词须全部命中，治理拦截即使命中也不通过")
    void evaluate_keywordsAndModerationGateEachCase()
    {
        SysAiEvalCase first = evalCase(1L, "退课", null, "退课, 申请；逾期");
        SysAiEvalCase second = evalCase(2L, "补选", null, "退课, 补选");
        SysAiEvalCase third = evalCase(3L, "成绩", null, null);
        when(evalCaseMapper.selectEnabledList()).thenReturn(List.of(first, second, third));
        when(configService.selectConfigByKey("ai.eval.pass.threshold")).thenReturn("34");
        when(configService.selectConfigByKey("ai.eval.min.confidence")).thenReturn("0.1");
        when(chatService.ask("退课", 0, "eval", null, "admin", "eval"))
                .thenReturn(answer("退课需要申请，逾期不受理", AiAnswer.SOURCE_EXTRACT, 0.8d));
        when(chatService.ask("补选", 0, "eval", null, "admin", "eval"))
                .thenReturn(answer("退课需要申请", AiAnswer.SOURCE_EXTRACT, 0.7d));
        AiAnswer moderated = answer("成绩合格", AiAnswer.SOURCE_EXTRACT, 0.9d);
        moderated.setModerationResult("1");
        when(chatService.ask("成绩", 0, "eval", null, "admin", "eval")).thenReturn(moderated);
        runTransactionInline();

        SysAiEvalRun run = evalService.evaluate("MANUAL", "admin");

        assertEquals(1, run.getPassedCases());
        assertEquals(33.33d, run.getPassRate());
        assertEquals(0.8d, run.getAvgConfidence());
        assertEquals(SysAiEvalRun.RESULT_BLOCK, run.getResult());
        ArgumentCaptor<SysAiEvalResult> captor = ArgumentCaptor.forClass(SysAiEvalResult.class);
        verify(evalRunMapper, times(3)).insertEvalResult(captor.capture());
        List<SysAiEvalResult> results = captor.getAllValues();
        assertEquals("0", results.get(0).getPassed());
        assertEquals("1", results.get(1).getPassed());
        assertEquals("0", results.get(2).getMatched());
        assertEquals("1", results.get(2).getPassed());
    }

    @Test
    @DisplayName("单用例问答异常：记录失败明细并继续评测后续用例")
    void evaluate_chatFailureIsRecordedAndDoesNotStopBatch()
    {
        SysAiEvalCase bad = evalCase(1L, "异常问题", null, null);
        SysAiEvalCase good = evalCase(2L, "正常问题", null, null);
        when(evalCaseMapper.selectEnabledList()).thenReturn(List.of(bad, good));
        when(chatService.ask("异常问题", 0, "eval", null, "admin", "eval"))
                .thenThrow(new IllegalStateException("timeout"));
        when(chatService.ask("正常问题", 0, "eval", null, "admin", "eval"))
                .thenReturn(answer("可用回答", AiAnswer.SOURCE_EXTRACT, 0.5d));
        runTransactionInline();

        SysAiEvalRun run = evalService.evaluate("MANUAL", "admin");

        assertEquals(1, run.getPassedCases());
        assertEquals(50d, run.getPassRate());
        assertEquals(0.25d, run.getAvgConfidence());
        assertEquals(SysAiEvalRun.RESULT_BLOCK, run.getResult());
        ArgumentCaptor<SysAiEvalResult> captor = ArgumentCaptor.forClass(SysAiEvalResult.class);
        verify(evalRunMapper, times(2)).insertEvalResult(captor.capture());
        SysAiEvalResult failed = captor.getAllValues().get(0);
        assertEquals(AiAnswer.SOURCE_ERROR, failed.getAnswerSource());
        assertEquals(0d, failed.getConfidence());
        assertEquals("1", failed.getPassed());
        assertTrue(failed.getAnswer().contains("timeout"));
    }

    @Test
    @DisplayName("配置非法：阈值与置信度下限回落默认值，低置信度与未命中均不通过")
    void evaluate_invalidConfigFallsBackToDefaults()
    {
        SysAiEvalCase low = evalCase(1L, "低置信度", null, null);
        SysAiEvalCase none = evalCase(2L, "未命中", null, null);
        when(evalCaseMapper.selectEnabledList()).thenReturn(List.of(low, none));
        when(configService.selectConfigByKey("ai.eval.pass.threshold")).thenReturn("not-a-number");
        when(configService.selectConfigByKey("ai.eval.min.confidence")).thenReturn("bad");
        when(chatService.ask("低置信度", 0, "eval", null, "admin", "eval"))
                .thenReturn(answer("回答", AiAnswer.SOURCE_EXTRACT, 0.1d));
        when(chatService.ask("未命中", 0, "eval", null, "admin", "eval"))
                .thenReturn(answer("未命中", AiAnswer.SOURCE_NONE, 0.9d));
        runTransactionInline();

        SysAiEvalRun run = evalService.evaluate("MANUAL", "admin");

        assertEquals(80d, run.getPassThreshold());
        assertEquals(0, run.getPassedCases());
        assertEquals(0d, run.getPassRate());
        assertEquals(0.5d, run.getAvgConfidence());
        assertEquals(SysAiEvalRun.RESULT_BLOCK, run.getResult());
    }

    @Test
    @DisplayName("明细写入失败：事务必须回滚，不能留下孤立批次主表")
    void evaluate_resultInsertFailureRollsBackBatch() throws Exception
    {
        SysAiEvalCase evalCase = evalCase(1L, "问题", null, null);
        when(evalCaseMapper.selectEnabledList()).thenReturn(List.of(evalCase));
        when(chatService.ask("问题", 0, "eval", null, "admin", "eval"))
                .thenReturn(answer("回答", AiAnswer.SOURCE_EXTRACT, 0.8d));
        doThrow(new IllegalStateException("insert result failed"))
                .when(evalRunMapper).insertEvalResult(any());
        PlatformTransactionManager transactionManager = mock(PlatformTransactionManager.class);
        ReflectionTestUtils.setField(evalService, "transactionTemplate", new TransactionTemplate(transactionManager));

        assertThrows(IllegalStateException.class, () -> evalService.evaluate("MANUAL", "admin"));

        verify(transactionManager).rollback(any());
        verify(transactionManager, never()).commit(any());
    }

    @Test
    @DisplayName("批次 ID 未回填时结果不伪造关联，空模型版本保持为空")
    void evaluate_missingGeneratedIdsAndModelVersionRemainNull()
    {
        SysAiEvalCase evalCase = evalCase(1L, "问题", "404", null);
        when(evalCaseMapper.selectEnabledList()).thenReturn(List.of(evalCase));
        AiAnswer answer = answer("回答", AiAnswer.SOURCE_EXTRACT, 0.8d);
        answer.setReferences(List.of());
        when(chatService.ask("问题", 0, "eval", null, "admin", "eval")).thenReturn(answer);
        runTransactionInline();

        SysAiEvalRun run = evalService.evaluate("MANUAL", "admin");

        assertNull(run.getRunId());
        assertNull(run.getModelVersion());
        ArgumentCaptor<SysAiEvalResult> captor = ArgumentCaptor.forClass(SysAiEvalResult.class);
        verify(evalRunMapper).insertEvalResult(captor.capture());
        assertNull(captor.getValue().getRunId());
        assertEquals("1", captor.getValue().getMatched());
    }

    private void runTransactionInline()
    {
        doAnswer(invocation -> {
            TransactionCallback<?> callback = invocation.getArgument(0);
            return callback.doInTransaction(mock(TransactionStatus.class));
        }).when(transactionTemplate).execute(any());
    }

    private static SysAiEvalCase evalCase(Long id, String question, String knowledgeIds, String keywords)
    {
        SysAiEvalCase evalCase = new SysAiEvalCase();
        evalCase.setCaseId(id);
        evalCase.setQuestion(question);
        evalCase.setExpectKnowledgeIds(knowledgeIds);
        evalCase.setExpectKeywords(keywords);
        return evalCase;
    }

    private static AiKnowledgeHit hit(Long knowledgeId)
    {
        SysAiKnowledge knowledge = new SysAiKnowledge();
        knowledge.setKnowledgeId(knowledgeId);
        return new AiKnowledgeHit(knowledge, 0.8d, "test");
    }

    private static AiAnswer answer(String text, String source, double confidence)
    {
        AiAnswer answer = new AiAnswer();
        answer.setAnswer(text);
        answer.setAnswerSource(source);
        answer.setConfidence(confidence);
        return answer;
    }
}
