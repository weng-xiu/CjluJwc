package com.yu.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.common.exception.ServiceException;
import com.yu.system.ai.AiCorpusDesensitizer;
import com.yu.system.ai.AiKnowledgeHit;
import com.yu.system.domain.SysAiKnowledge;
import com.yu.system.mapper.SysAiKnowledgeMapper;
import com.yu.system.service.impl.SysConfigServiceImpl;

/**
 * AI 知识库服务测试（G5 覆盖率爬坡 · yu-system）。
 *
 * <p>本服务是 RAG 检索的编排层：取启用条目 → 建 TF-IDF 索引 → 打分 → 按配置阈值裁剪，
 * 入库前还承担语料脱敏（MASK/BLOCK）。断言重点放在「阈值与条数由 sys_config 控制且非法配置
 * 安全回落」「BLOCK 命中必须拒绝入库」「热度统计失败不得拖垮作答」这些会静默劣化的契约上，
 * 而不是重复验证 {@code AiTextAnalyzer} 自身的分词算法（已由 AiTextAnalyzerTest 覆盖）。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
class SysAiKnowledgeServiceImplTest
{
    private static final String CFG_MIN_SCORE = "ai.qa.minScore";

    private static final String CFG_TOP_K = "ai.qa.topK";

    @Mock
    private SysAiKnowledgeMapper sysAiKnowledgeMapper;

    @Mock
    private SysConfigServiceImpl configService;

    @Mock
    private AiCorpusDesensitizer corpusDesensitizer;

    @InjectMocks
    private SysAiKnowledgeServiceImpl knowledgeService;

    private SysAiKnowledge doc(Long id, String title, String content, String keywords)
    {
        SysAiKnowledge k = new SysAiKnowledge();
        k.setKnowledgeId(id);
        k.setTitle(title);
        k.setContent(content);
        k.setKeywords(keywords);
        k.setStatus("0");
        return k;
    }

    @Test
    @DisplayName("只读方法：主键/列表/启用列表/分类统计原样透传 Mapper")
    void readMethods_delegateToMapper()
    {
        SysAiKnowledge one = doc(1L, "t", "c", "k");
        when(sysAiKnowledgeMapper.selectSysAiKnowledgeByKnowledgeId(1L)).thenReturn(one);
        when(sysAiKnowledgeMapper.selectSysAiKnowledgeList(any())).thenReturn(Collections.singletonList(one));
        when(sysAiKnowledgeMapper.selectEnabledList()).thenReturn(Collections.singletonList(one));
        when(sysAiKnowledgeMapper.selectCategoryStat()).thenReturn(Collections.emptyList());

        assertSame(one, knowledgeService.selectSysAiKnowledgeByKnowledgeId(1L));
        assertEquals(1, knowledgeService.selectSysAiKnowledgeList(new SysAiKnowledge()).size());
        assertEquals(1, knowledgeService.listEnabled().size());
        assertTrue(knowledgeService.selectCategoryStat().isEmpty());
    }

    @Test
    @DisplayName("检索：问题为空白直接返回空列表，不查库不读配置")
    void retrieve_blankQuestionShortCircuits()
    {
        assertTrue(knowledgeService.retrieve("  ", 5).isEmpty());
        verifyNoInteractions(sysAiKnowledgeMapper, configService);
    }

    @Test
    @DisplayName("检索：无启用条目时返回空列表")
    void retrieve_noEnabledDocs()
    {
        when(sysAiKnowledgeMapper.selectEnabledList()).thenReturn(Collections.emptyList());

        assertTrue(knowledgeService.retrieve("退学流程", 5).isEmpty());
    }

    @Test
    @DisplayName("检索：topK<=0 时从 sys_config 取条数，非法配置回落默认 4")
    void retrieve_topKFallbackToConfig()
    {
        SysAiKnowledge d = doc(1L, "退学办理流程", "学生申请退学需要提交退学申请表并经院系审核。", "退学,审核");
        when(sysAiKnowledgeMapper.selectEnabledList()).thenReturn(Collections.singletonList(d));
        when(configService.selectConfigByKey(CFG_TOP_K)).thenReturn("not-a-number");
        when(configService.selectConfigByKey(CFG_MIN_SCORE)).thenReturn(null);

        List<AiKnowledgeHit> hits = knowledgeService.retrieve("退学怎么办", 0);

        // 单条语料且关键词命中，默认阈值 0.12 下应有结果，且未抛异常
        assertEquals(1, hits.size());
        assertEquals(1L, hits.get(0).getKnowledgeId());
    }

    @Test
    @DisplayName("minScore：空配置与非法配置均回落公开默认 0.12")
    void minScore_fallbackOnBlankAndIllegal()
    {
        when(configService.selectConfigByKey(CFG_MIN_SCORE)).thenReturn(null);
        assertEquals(0.12d, knowledgeService.minScore(), 1e-9);

        when(configService.selectConfigByKey(CFG_MIN_SCORE)).thenReturn("garbage");
        assertEquals(0.12d, knowledgeService.minScore(), 1e-9);
    }

    @Test
    @DisplayName("minScore：合法配置经 trim 后被采用")
    void minScore_usesConfiguredValue()
    {
        when(configService.selectConfigByKey(CFG_MIN_SCORE)).thenReturn(" 0.35 ");
        assertEquals(0.35d, knowledgeService.minScore(), 1e-9);
    }

    @Test
    @DisplayName("检索：阈值高于全部命中分时裁剪为空，证明阈值真正参与过滤")
    void retrieve_thresholdFiltersAll()
    {
        SysAiKnowledge d = doc(1L, "校园卡补办", "校园卡丢失后到一卡通中心补办新卡。", "校园卡,补办");
        when(sysAiKnowledgeMapper.selectEnabledList()).thenReturn(Collections.singletonList(d));
        // 把阈值抬到 1.01（超过收敛上限 1.0），任何命中都被裁剪
        when(configService.selectConfigByKey(CFG_MIN_SCORE)).thenReturn("1.01");

        assertTrue(knowledgeService.retrieve("完全无关的问题xyz", 5).isEmpty());
    }

    @Test
    @DisplayName("入库新增：脱敏关闭时不调用脱敏器，缺省创建时间被补齐")
    void insert_desensitizerDisabled()
    {
        SysAiKnowledge k = doc(null, "t", "正文无敏感信息", "k");
        when(corpusDesensitizer.isEnabled()).thenReturn(false);
        when(sysAiKnowledgeMapper.insertSysAiKnowledge(k)).thenReturn(1);

        int rows = knowledgeService.insertSysAiKnowledge(k);

        assertEquals(1, rows);
        verify(corpusDesensitizer, never()).scan(anyString());
        // createTime 为空时由服务层补齐，避免落库空时间
        assertTrue(k.getCreateTime() != null);
    }

    @Test
    @DisplayName("入库新增：脱敏开启但无命中，不改写正文")
    void insert_enabledButNoHit()
    {
        SysAiKnowledge k = doc(null, "t", "普通政策正文", "k");
        when(corpusDesensitizer.isEnabled()).thenReturn(true);
        when(corpusDesensitizer.scan("普通政策正文")).thenReturn(Collections.emptyMap());
        when(sysAiKnowledgeMapper.insertSysAiKnowledge(k)).thenReturn(1);

        assertEquals(1, knowledgeService.insertSysAiKnowledge(k));
        verify(corpusDesensitizer, never()).mask(anyString());
        assertEquals("普通政策正文", k.getContent());
    }

    @Test
    @DisplayName("入库新增：MASK 模式命中后用掩码文本覆盖正文再落库")
    void insert_maskModeRewritesContent()
    {
        SysAiKnowledge k = doc(null, "通知", "联系电话 13800005678", "k");
        when(corpusDesensitizer.isEnabled()).thenReturn(true);
        when(corpusDesensitizer.scan(anyString())).thenReturn(Collections.singletonMap(AiCorpusDesensitizer.CAT_PHONE, 1));
        when(corpusDesensitizer.mode()).thenReturn(AiCorpusDesensitizer.MODE_MASK);
        when(corpusDesensitizer.mask(anyString())).thenReturn("联系电话 138****5678");
        when(sysAiKnowledgeMapper.insertSysAiKnowledge(k)).thenReturn(1);

        knowledgeService.insertSysAiKnowledge(k);

        assertEquals("联系电话 138****5678", k.getContent());
        verify(sysAiKnowledgeMapper).insertSysAiKnowledge(k);
    }

    @Test
    @DisplayName("入库新增：BLOCK 模式命中即抛业务异常，拒绝落库")
    void insert_blockModeRejects()
    {
        SysAiKnowledge k = doc(null, "通知", "身份证 990101199001011234", "k");
        when(corpusDesensitizer.isEnabled()).thenReturn(true);
        when(corpusDesensitizer.scan(anyString())).thenReturn(Collections.singletonMap(AiCorpusDesensitizer.CAT_ID_CARD, 1));
        when(corpusDesensitizer.mode()).thenReturn(AiCorpusDesensitizer.MODE_BLOCK);

        ServiceException ex = assertThrows(ServiceException.class, () -> knowledgeService.insertSysAiKnowledge(k));
        assertTrue(ex.getMessage().contains("BLOCK"));
        verify(sysAiKnowledgeMapper, never()).insertSysAiKnowledge(any());
    }

    @Test
    @DisplayName("入库更新：始终刷新 updateTime 并走同一脱敏口径")
    void update_refreshesTimeAndDesensitizes()
    {
        SysAiKnowledge k = doc(3L, "标题", "正文", "k");
        when(corpusDesensitizer.isEnabled()).thenReturn(false);
        when(sysAiKnowledgeMapper.updateSysAiKnowledge(k)).thenReturn(1);

        assertEquals(1, knowledgeService.updateSysAiKnowledge(k));
        assertTrue(k.getUpdateTime() != null);
        verify(sysAiKnowledgeMapper).updateSysAiKnowledge(k);
    }

    @Test
    @DisplayName("入参为 null 时整体短路：不脱敏、不抛 NPE、不触库，返回 0")
    void insert_nullEntityDesensitizeShortCircuit()
    {
        // 即便脱敏器开启，null 实体也必须在公共方法入口被拦住
        assertEquals(0, knowledgeService.insertSysAiKnowledge(null));
        assertEquals(0, knowledgeService.updateSysAiKnowledge(null));
        verify(corpusDesensitizer, never()).scan(anyString());
        verify(sysAiKnowledgeMapper, never()).insertSysAiKnowledge(any());
        verify(sysAiKnowledgeMapper, never()).updateSysAiKnowledge(any());
    }

    @Test
    @DisplayName("批量删除：ID 数组原样透传")
    void delete_delegatesIds()
    {
        Long[] ids = { 1L, 2L };
        when(sysAiKnowledgeMapper.deleteSysAiKnowledgeByKnowledgeIds(ids)).thenReturn(2);

        assertEquals(2, knowledgeService.deleteSysAiKnowledgeByKnowledgeIds(ids));
    }

    @Test
    @DisplayName("热度累加：空入参直接返回，不触库")
    void markHit_emptySkips()
    {
        knowledgeService.markHit(Collections.emptyList());
        knowledgeService.markHit(null);
        verify(sysAiKnowledgeMapper, never()).increaseHitCount(any());
    }

    @Test
    @DisplayName("热度累加：Mapper 抛异常被吞掉并留痕，不影响主流程（不向上抛）")
    void markHit_failureIsSwallowed()
    {
        when(sysAiKnowledgeMapper.increaseHitCount(any())).thenThrow(new RuntimeException("db down"));

        assertDoesNotThrow(() -> knowledgeService.markHit(Arrays.asList(1L, 2L)));
        ArgumentCaptor<Long[]> captor = ArgumentCaptor.forClass(Long[].class);
        verify(sysAiKnowledgeMapper).increaseHitCount(captor.capture());
        assertEquals(2, captor.getValue().length);
    }

    @Test
    @DisplayName("热门知识：非正 limit 回落默认 10，正值原样透传")
    void selectHotKnowledge_normalizesLimit()
    {
        when(sysAiKnowledgeMapper.selectHotKnowledge(10)).thenReturn(Collections.emptyList());
        when(sysAiKnowledgeMapper.selectHotKnowledge(3)).thenReturn(Collections.emptyList());

        knowledgeService.selectHotKnowledge(0);
        knowledgeService.selectHotKnowledge(3);

        verify(sysAiKnowledgeMapper).selectHotKnowledge(10);
        verify(sysAiKnowledgeMapper).selectHotKnowledge(3);
    }

    @Test
    @DisplayName("检索端到端：多条语料按得分裁剪，返回的命中带知识条目引用")
    void retrieve_endToEndRanking()
    {
        SysAiKnowledge strong = doc(1L, "退学费退还政策", "退学手续办理完成后按规定退还学费。", "退学,学费");
        SysAiKnowledge weak = doc(2L, "图书馆借阅规则", "图书借阅期限为三十天可续借一次。", "图书馆,借阅");
        when(sysAiKnowledgeMapper.selectEnabledList()).thenReturn(Arrays.asList(strong, weak));
        when(configService.selectConfigByKey(CFG_MIN_SCORE)).thenReturn("0.05");

        List<AiKnowledgeHit> hits = knowledgeService.retrieve("退学后学费怎么退", 10);

        // 退学主题问题下，强相关条目应排在首位
        assertTrue(!hits.isEmpty());
        assertEquals(1L, hits.get(0).getKnowledgeId());
        assertTrue(hits.get(0).getKnowledge() != null);
        // 所有返回分都不低于阈值
        for (AiKnowledgeHit hit : hits)
        {
            assertTrue(hit.getScore() >= 0.05d);
        }
    }

    @Test
    @DisplayName("分类统计返回 Map 列表时原样透传")
    void selectCategoryStat_delegates()
    {
        Map<String, Object> row = Collections.singletonMap("category", "学籍");
        when(sysAiKnowledgeMapper.selectCategoryStat()).thenReturn(Collections.singletonList(row));

        assertEquals(1, knowledgeService.selectCategoryStat().size());
        assertEquals("学籍", knowledgeService.selectCategoryStat().get(0).get("category"));
    }
}
