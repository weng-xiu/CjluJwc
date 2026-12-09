package com.yu.aem.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.aem.domain.AemEvaluationQuestion;
import com.yu.aem.domain.AemEvaluationQuestionnaire;
import com.yu.aem.domain.AemEvaluationResult;
import com.yu.aem.mapper.AemEvaluationQuestionMapper;
import com.yu.aem.mapper.AemEvaluationQuestionnaireMapper;
import com.yu.aem.mapper.AemEvaluationResultMapper;
import com.yu.common.exception.ServiceException;

/**
 * 评教问卷配置服务测试（G5 覆盖率爬坡 · V6.35 · yu-aem）。
 *
 * <p>问卷是评教数据的入口，锁定：① 标题唯一（新增按标题查重、修改时排除自身）；② 开始评教（状态 1）前必须至少有一道题，
 * 库中无题且载荷也无题时拒绝；③ 题目子表只在显式传入时整体替换，普通主表编辑不得误删题目，保存时回填问卷ID、序号与默认状态；
 * ④ 已产生评教结果的问卷不允许删除（单删与批删同口径），删除时先清题目再删主表。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AemEvaluationQuestionnaireServiceImplTest
{
    private static final Long QID = 10L;

    @Mock
    private AemEvaluationQuestionnaireMapper questionnaireMapper;

    @Mock
    private AemEvaluationQuestionMapper questionMapper;

    @Mock
    private AemEvaluationResultMapper resultMapper;

    @InjectMocks
    private AemEvaluationQuestionnaireServiceImpl service;

    @BeforeEach
    void setUp()
    {
        when(questionnaireMapper.updateAemEvaluationQuestionnaire(any())).thenReturn(1);
    }

    @Test
    @DisplayName("详情为空返回 null，非空则填充题目与题目数")
    void fillsDetail()
    {
        when(questionnaireMapper.selectAemEvaluationQuestionnaireByQuestionnaireId(QID)).thenReturn(null);
        assertNull(service.selectAemEvaluationQuestionnaireDetail(QID));

        AemEvaluationQuestionnaire questionnaire = questionnaire(null);
        when(questionnaireMapper.selectAemEvaluationQuestionnaireByQuestionnaireId(QID)).thenReturn(questionnaire);
        List<AemEvaluationQuestion> questions = Arrays.asList(question("认真负责"), question("讲解清晰"));
        when(questionMapper.selectAemEvaluationQuestionList(any())).thenReturn(questions);

        AemEvaluationQuestionnaire detail = service.selectAemEvaluationQuestionnaireDetail(QID);

        assertEquals(2, detail.getQuestionCount());
        assertSame(questions, detail.getQuestions());
    }

    @Test
    @DisplayName("标题重复时拒绝新增")
    void rejectsDuplicateTitle()
    {
        AemEvaluationQuestionnaire existing = questionnaire(99L);
        existing.setTitle("期末评教");
        when(questionnaireMapper.selectAemEvaluationQuestionnaireList(any()))
                .thenReturn(Collections.singletonList(existing));

        assertThrows(ServiceException.class, () -> service.insertAemEvaluationQuestionnaire(questionnaire(null)));
        verify(questionnaireMapper, never()).insertAemEvaluationQuestionnaire(any());
    }

    @Test
    @DisplayName("新增时保存题目子表并回写题目数")
    void insertsWithQuestions()
    {
        AemEvaluationQuestionnaire questionnaire = questionnaire(QID);
        questionnaire.setQuestions(new ArrayList<>(Arrays.asList(question(null), question(null))));
        when(questionnaireMapper.selectAemEvaluationQuestionnaireList(any())).thenReturn(Collections.emptyList());
        when(questionnaireMapper.insertAemEvaluationQuestionnaire(any())).thenReturn(1);

        assertEquals(1, service.insertAemEvaluationQuestionnaire(questionnaire));

        ArgumentCaptor<List<AemEvaluationQuestion>> captor = ArgumentCaptor.forClass(List.class);
        verify(questionMapper).batchInsert(captor.capture());
        assertEquals(2, captor.getValue().size());
        assertEquals(QID, captor.getValue().get(0).getQuestionnaireId());
        assertEquals(1, captor.getValue().get(0).getSortOrder());
        assertEquals(2, captor.getValue().get(1).getSortOrder());
        assertEquals("0", captor.getValue().get(0).getStatus());
        assertNotNull(captor.getValue().get(0).getCreateTime());
        // 题目数通过独立的精简更新回写，不修改入参对象
        ArgumentCaptor<AemEvaluationQuestionnaire> update = ArgumentCaptor.forClass(AemEvaluationQuestionnaire.class);
        verify(questionnaireMapper).updateAemEvaluationQuestionnaire(update.capture());
        assertEquals(2, update.getValue().getQuestionCount());
        assertEquals(QID, update.getValue().getQuestionnaireId());
    }

    @Test
    @DisplayName("修改自己同名问卷不判重复")
    void allowsSelfTitle()
    {
        AemEvaluationQuestionnaire self = questionnaire(QID);
        when(questionnaireMapper.selectAemEvaluationQuestionnaireList(any()))
                .thenReturn(Collections.singletonList(self));
        when(questionnaireMapper.updateAemEvaluationQuestionnaire(any())).thenReturn(1);

        assertEquals(1, service.updateAemEvaluationQuestionnaire(questionnaire(QID)));
    }

    @Test
    @DisplayName("开始评教前无题目且载荷无题时拒绝")
    void rejectsStartWithoutQuestions()
    {
        AemEvaluationQuestionnaire questionnaire = questionnaire(QID);
        questionnaire.setEvalStatus("1");
        when(questionnaireMapper.selectAemEvaluationQuestionnaireList(any())).thenReturn(Collections.emptyList());
        when(questionMapper.selectAemEvaluationQuestionList(any())).thenReturn(new ArrayList<>());

        assertThrows(ServiceException.class, () -> service.updateAemEvaluationQuestionnaire(questionnaire));

        questionnaire.setQuestions(new ArrayList<>(Collections.singletonList(question(null))));
        assertEquals(1, service.updateAemEvaluationQuestionnaire(questionnaire));
    }

    @Test
    @DisplayName("修改时未传题目集合不触碰子表，传了就整体替换")
    void syncsQuestionsOnlyWhenProvided()
    {
        AemEvaluationQuestionnaire plain = questionnaire(QID);
        when(questionnaireMapper.selectAemEvaluationQuestionnaireList(any())).thenReturn(Collections.emptyList());
        when(questionnaireMapper.updateAemEvaluationQuestionnaire(any())).thenReturn(1);

        service.updateAemEvaluationQuestionnaire(plain);
        verify(questionMapper, never()).deleteByQuestionnaireId(any());

        AemEvaluationQuestionnaire withQuestions = questionnaire(QID);
        withQuestions.setQuestions(new ArrayList<>(Collections.singletonList(question(null))));
        service.updateAemEvaluationQuestionnaire(withQuestions);
        verify(questionMapper).deleteByQuestionnaireId(QID);
        verify(questionMapper).batchInsert(any());
    }

    @Test
    @DisplayName("已有评教结果的问卷不允许删除")
    void rejectsDeleteWithResults()
    {
        AemEvaluationResult result = new AemEvaluationResult();
        result.setQuestionnaireId(QID);
        when(resultMapper.selectAemEvaluationResultList(any())).thenReturn(Collections.singletonList(result));

        assertThrows(ServiceException.class, () -> service.deleteAemEvaluationQuestionnaireByQuestionnaireId(QID));
        assertThrows(ServiceException.class,
                () -> service.deleteAemEvaluationQuestionnaireByQuestionnaireIds(new Long[] { QID }));
        verify(questionnaireMapper, never()).deleteAemEvaluationQuestionnaireByQuestionnaireId(any());
    }

    @Test
    @DisplayName("无评教结果时先清题目再删主表，批量逐个校验")
    void deletesQuestionnaireAndQuestions()
    {
        when(resultMapper.selectAemEvaluationResultList(any())).thenReturn(Collections.emptyList());
        when(questionnaireMapper.deleteAemEvaluationQuestionnaireByQuestionnaireId(QID)).thenReturn(1);
        when(questionnaireMapper.deleteAemEvaluationQuestionnaireByQuestionnaireIds(any())).thenReturn(2);

        assertEquals(1, service.deleteAemEvaluationQuestionnaireByQuestionnaireId(QID));
        assertEquals(2, service.deleteAemEvaluationQuestionnaireByQuestionnaireIds(new Long[] { QID, 11L }));

        verify(questionMapper, times(3)).deleteByQuestionnaireId(any());
    }

    private AemEvaluationQuestionnaire questionnaire(Long questionnaireId)
    {
        AemEvaluationQuestionnaire questionnaire = new AemEvaluationQuestionnaire();
        questionnaire.setQuestionnaireId(questionnaireId);
        questionnaire.setTitle("期末评教");
        questionnaire.setEvalStatus("0");
        return questionnaire;
    }

    private AemEvaluationQuestion question(String content)
    {
        AemEvaluationQuestion question = new AemEvaluationQuestion();
        question.setQuestionContent(content);
        return question;
    }
}
