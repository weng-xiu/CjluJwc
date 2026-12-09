package com.yu.aem.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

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
import com.yu.aem.mapper.AemEvaluationQuestionMapper;
import com.yu.common.exception.ServiceException;

/**
 * 评教问题服务测试（G5 覆盖率爬坡 · V6.36 · yu-aem）。
 *
 * <p>锁定题目导入契约：空列表拒绝；问卷ID、问题类型、问题内容三项必填逐条校验；
 * 缺省序号按导入顺序从 1 递增（已填序号保留），状态缺省为 0，并统一回填操作人与创建时间。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AemEvaluationQuestionServiceImplTest
{
    @Mock
    private AemEvaluationQuestionMapper aemEvaluationQuestionMapper;

    @InjectMocks
    private AemEvaluationQuestionServiceImpl service;

    @Test
    @DisplayName("基础 CRUD 委托 Mapper，新增/修改写入时间戳")
    void delegatesCrud()
    {
        AemEvaluationQuestion question = new AemEvaluationQuestion();
        when(aemEvaluationQuestionMapper.selectAemEvaluationQuestionByQuestionId(1L)).thenReturn(question);
        when(aemEvaluationQuestionMapper.selectAemEvaluationQuestionList(any()))
                .thenReturn(Collections.singletonList(question));
        when(aemEvaluationQuestionMapper.insertAemEvaluationQuestion(any())).thenReturn(1);
        when(aemEvaluationQuestionMapper.updateAemEvaluationQuestion(any())).thenReturn(1);
        when(aemEvaluationQuestionMapper.deleteAemEvaluationQuestionByQuestionId(1L)).thenReturn(1);
        when(aemEvaluationQuestionMapper.deleteAemEvaluationQuestionByQuestionIds(any())).thenReturn(2);

        assertSame(question, service.selectAemEvaluationQuestionByQuestionId(1L));
        assertEquals(1, service.selectAemEvaluationQuestionList(new AemEvaluationQuestion()).size());
        assertEquals(1, service.insertAemEvaluationQuestion(question));
        assertEquals(1, service.updateAemEvaluationQuestion(question));
        assertEquals(1, service.deleteAemEvaluationQuestionByQuestionId(1L));
        assertEquals(2, service.deleteAemEvaluationQuestionByQuestionIds(new Long[] { 1L, 2L }));
        assertNotNull(question.getCreateTime());
        assertNotNull(question.getUpdateTime());
    }

    @Test
    @DisplayName("空列表拒绝导入")
    void rejectsEmptyImport()
    {
        assertThrows(ServiceException.class, () -> service.importQuestion(null, "admin"));
        assertThrows(ServiceException.class, () -> service.importQuestion(Collections.emptyList(), "admin"));
        verify(aemEvaluationQuestionMapper, never()).batchInsert(any());
    }

    @Test
    @DisplayName("问卷ID、类型、内容缺失时逐条拒绝")
    void rejectsBrokenRows()
    {
        assertThrows(ServiceException.class,
                () -> service.importQuestion(Collections.singletonList(question(null, "1", "满意度")), "admin"));
        assertThrows(ServiceException.class,
                () -> service.importQuestion(Collections.singletonList(question(1L, "", "满意度")), "admin"));
        assertThrows(ServiceException.class,
                () -> service.importQuestion(Collections.singletonList(question(1L, "1", null)), "admin"));
        verify(aemEvaluationQuestionMapper, never()).batchInsert(any());
    }

    @Test
    @DisplayName("合法行按顺序补序号、默认状态与操作人后批量入库")
    void importsValidRows()
    {
        AemEvaluationQuestion first = question(1L, "1", "教学态度");
        first.setSortOrder(null);
        first.setStatus(null);
        AemEvaluationQuestion second = question(1L, "2", "课堂互动");
        second.setSortOrder(9);
        second.setStatus("");
        when(aemEvaluationQuestionMapper.batchInsert(any())).thenReturn(2);

        assertEquals(2, service.importQuestion(Arrays.asList(first, second), "admin"));

        ArgumentCaptor<List<AemEvaluationQuestion>> captor = ArgumentCaptor.forClass(List.class);
        verify(aemEvaluationQuestionMapper).batchInsert(captor.capture());
        List<AemEvaluationQuestion> rows = captor.getValue();
        assertEquals(1, rows.get(0).getSortOrder());
        assertEquals(9, rows.get(1).getSortOrder());
        assertEquals("0", rows.get(0).getStatus());
        assertEquals("0", rows.get(1).getStatus());
        assertEquals("admin", rows.get(0).getCreateBy());
        assertNotNull(rows.get(0).getCreateTime());
    }

    private AemEvaluationQuestion question(Long questionnaireId, String type, String content)
    {
        AemEvaluationQuestion question = new AemEvaluationQuestion();
        question.setQuestionnaireId(questionnaireId);
        question.setQuestionType(type);
        question.setQuestionContent(content);
        return question;
    }
}
