package com.yu.tpm.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;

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

import com.yu.common.exception.ServiceException;
import com.yu.common.core.cache.SelectionCacheManager;
import com.yu.tpm.domain.TpmSelectionEnrollment;
import com.yu.tpm.domain.TpmSelectionRound;
import com.yu.tpm.domain.TpmSelectionRule;
import com.yu.tpm.mapper.TpmSelectionEnrollmentMapper;
import com.yu.tpm.mapper.TpmSelectionRoundMapper;
import com.yu.tpm.mapper.TpmSelectionRuleMapper;

/**
 * 选课轮次服务单元测试（G5 覆盖率爬坡 · V6.58）。
 *
 * <p>纯 Mockito 隔离轮次/规则/名单 Mapper 与选课缓存，覆盖删除前的规则与记录校验、
 * 开启与结束的状态机及缓存清理。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TpmSelectionRoundServiceImplTest {

    private static final Long ROUND_ID = 91L;

    @Mock
    private TpmSelectionRoundMapper tpmSelectionRoundMapper;

    @Mock
    private TpmSelectionRuleMapper tpmSelectionRuleMapper;

    @Mock
    private TpmSelectionEnrollmentMapper tpmSelectionEnrollmentMapper;

    @Mock
    private SelectionCacheManager selectionCacheManager;

    @InjectMocks
    private TpmSelectionRoundServiceImpl service;

    @BeforeEach
    void setUp() {
        when(tpmSelectionRoundMapper.insertTpmSelectionRound(any())).thenReturn(1);
        when(tpmSelectionRoundMapper.updateTpmSelectionRound(any())).thenReturn(1);
        when(tpmSelectionRoundMapper.deleteTpmSelectionRoundByRoundId(any())).thenReturn(1);
        when(tpmSelectionRoundMapper.deleteTpmSelectionRoundByRoundIds(any())).thenReturn(2);
    }

    private TpmSelectionRound round(String status) {
        TpmSelectionRound round = new TpmSelectionRound();
        round.setRoundId(ROUND_ID);
        round.setRoundStatus(status);
        return round;
    }

    @Test
    @DisplayName("详情、列表、新增与修改直通 Mapper 并补时间戳")
    void crud() {
        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(round("0"));
        when(tpmSelectionRoundMapper.selectTpmSelectionRoundList(any()))
                .thenReturn(Collections.singletonList(round("0")));

        assertEquals("0", service.selectTpmSelectionRoundByRoundId(ROUND_ID).getRoundStatus());
        assertEquals(1, service.selectTpmSelectionRoundList(new TpmSelectionRound()).size());

        TpmSelectionRound insert = round("0");
        assertEquals(1, service.insertTpmSelectionRound(insert));
        assertNotNull(insert.getCreateTime());

        TpmSelectionRound update = round("0");
        assertEquals(1, service.updateTpmSelectionRound(update));
        assertNotNull(update.getUpdateTime());
    }

    @Test
    @DisplayName("单条删除：存在选课规则时拒绝")
    void deleteByRule() {
        when(tpmSelectionRuleMapper.selectTpmSelectionRuleList(any()))
                .thenReturn(Collections.singletonList(new TpmSelectionRule()));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.deleteTpmSelectionRoundByRoundId(ROUND_ID));
        assertTrue(ex.getMessage().contains("选课规则"));
        verify(tpmSelectionRoundMapper, never()).deleteTpmSelectionRoundByRoundId(any());
    }

    @Test
    @DisplayName("单条删除：规则为空但存在选课记录时拒绝")
    void deleteByEnrollment() {
        when(tpmSelectionRuleMapper.selectTpmSelectionRuleList(any())).thenReturn(null);
        when(tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentList(any()))
                .thenReturn(Collections.singletonList(new TpmSelectionEnrollment()));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.deleteTpmSelectionRoundByRoundId(ROUND_ID));
        assertTrue(ex.getMessage().contains("选课记录"));
    }

    @Test
    @DisplayName("单条删除：无规则无记录时落库")
    void deleteSuccess() {
        when(tpmSelectionRuleMapper.selectTpmSelectionRuleList(any())).thenReturn(Collections.emptyList());
        when(tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentList(any()))
                .thenReturn(Collections.emptyList());

        assertEquals(1, service.deleteTpmSelectionRoundByRoundId(ROUND_ID));

        when(tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentList(any())).thenReturn(null);
        assertEquals(1, service.deleteTpmSelectionRoundByRoundId(ROUND_ID));
    }

    @Test
    @DisplayName("批量删除：任一存在选课规则即整体拒绝")
    void deleteBatchByRule() {
        when(tpmSelectionRuleMapper.selectTpmSelectionRuleList(any())).thenReturn(Collections.emptyList());
        when(tpmSelectionRuleMapper.selectTpmSelectionRuleList(org.mockito.ArgumentMatchers.argThat(
                q -> Long.valueOf(2L).equals(q.getRoundId()))))
                .thenReturn(Collections.singletonList(new TpmSelectionRule()));

        assertThrows(ServiceException.class,
                () -> service.deleteTpmSelectionRoundByRoundIds(new Long[] { 1L, 2L }));
        verify(tpmSelectionRoundMapper, never()).deleteTpmSelectionRoundByRoundIds(any());
    }

    @Test
    @DisplayName("批量删除：规则为空但存在选课记录时整体拒绝")
    void deleteBatchByEnrollment() {
        when(tpmSelectionRuleMapper.selectTpmSelectionRuleList(any())).thenReturn(null);
        when(tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentList(any())).thenReturn(null);
        when(tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentList(org.mockito.ArgumentMatchers.argThat(
                q -> Long.valueOf(2L).equals(q.getRoundId()))))
                .thenReturn(Collections.singletonList(new TpmSelectionEnrollment()));

        assertThrows(ServiceException.class,
                () -> service.deleteTpmSelectionRoundByRoundIds(new Long[] { 1L, 2L }));
    }

    @Test
    @DisplayName("批量删除：全部无规则无记录时批量落库")
    void deleteBatchSuccess() {
        when(tpmSelectionRuleMapper.selectTpmSelectionRuleList(any())).thenReturn(null);
        when(tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentList(any())).thenReturn(null);

        assertEquals(2, service.deleteTpmSelectionRoundByRoundIds(new Long[] { 1L, 2L }));

        when(tpmSelectionRuleMapper.selectTpmSelectionRuleList(any())).thenReturn(Collections.emptyList());
        when(tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentList(any()))
                .thenReturn(Collections.emptyList());
        assertEquals(2, service.deleteTpmSelectionRoundByRoundIds(new Long[] { 1L, 2L }));
    }

    @Test
    @DisplayName("开启：轮次不存在或非未开始状态拒绝，并回显中文状态")
    void startRoundValidation() {
        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.startRound(ROUND_ID));

        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(round("1"));
        assertTrue(assertThrows(ServiceException.class, () -> service.startRound(ROUND_ID))
                .getMessage().contains("进行中"));

        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(round("2"));
        assertTrue(assertThrows(ServiceException.class, () -> service.startRound(ROUND_ID))
                .getMessage().contains("已结束"));

        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(round("9"));
        assertTrue(assertThrows(ServiceException.class, () -> service.startRound(ROUND_ID))
                .getMessage().contains("未知"));
    }

    @Test
    @DisplayName("开启：未开始轮次置为进行中并清理缓存")
    void startRoundSuccess() {
        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(round("0"));

        assertEquals(1, service.startRound(ROUND_ID));

        ArgumentCaptor<TpmSelectionRound> captor = ArgumentCaptor.forClass(TpmSelectionRound.class);
        verify(tpmSelectionRoundMapper).updateTpmSelectionRound(captor.capture());
        assertEquals("1", captor.getValue().getRoundStatus());
        assertNotNull(captor.getValue().getUpdateTime());
        verify(selectionCacheManager).clearRoundCache(ROUND_ID);
    }

    @Test
    @DisplayName("结束：轮次不存在或已结束拒绝")
    void finishRoundValidation() {
        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.finishRound(ROUND_ID));

        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(round("2"));
        assertThrows(ServiceException.class, () -> service.finishRound(ROUND_ID));
    }

    @Test
    @DisplayName("结束：进行中轮次置为已结束并清理缓存")
    void finishRoundSuccess() {
        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(round("1"));

        assertEquals(1, service.finishRound(ROUND_ID));

        ArgumentCaptor<TpmSelectionRound> captor = ArgumentCaptor.forClass(TpmSelectionRound.class);
        verify(tpmSelectionRoundMapper).updateTpmSelectionRound(captor.capture());
        assertEquals("2", captor.getValue().getRoundStatus());
        verify(selectionCacheManager).clearRoundCache(ROUND_ID);
    }
}
