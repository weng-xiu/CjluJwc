package com.yu.tpm.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.common.exception.ServiceException;
import com.yu.tpm.domain.TpmTextbook;
import com.yu.tpm.mapper.TpmTextbookMapper;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TpmTextbookServiceImplTest {

    @Mock
    private TpmTextbookMapper tpmTextbookMapper;

    @InjectMocks
    private TpmTextbookServiceImpl service;

    private TpmTextbook book() {
        TpmTextbook book = new TpmTextbook();
        book.setTextbookId(1L);
        book.setTextbookCode("TB001");
        book.setTitle("高等数学（上册）");
        return book;
    }

    @Test
    @DisplayName("查询与删除直通 Mapper")
    void queriesAndDeletes() {
        when(tpmTextbookMapper.selectTpmTextbookByTextbookId(1L)).thenReturn(book());
        when(tpmTextbookMapper.selectTpmTextbookList(any())).thenReturn(Collections.singletonList(book()));
        when(tpmTextbookMapper.deleteTpmTextbookByTextbookId(1L)).thenReturn(1);
        when(tpmTextbookMapper.deleteTpmTextbookByTextbookIds(any(Long[].class))).thenReturn(2);

        assertEquals("TB001", service.selectTpmTextbookByTextbookId(1L).getTextbookCode());
        assertEquals(1, service.selectTpmTextbookList(new TpmTextbook()).size());
        assertEquals(1, service.deleteTpmTextbookByTextbookId(1L));
        assertEquals(2, service.deleteTpmTextbookByTextbookIds(new Long[] { 1L, 2L }));
    }

    @Test
    @DisplayName("新增：编码重复拒绝；正常补齐状态、删除标志与创建时间")
    void insert() {
        when(tpmTextbookMapper.selectTpmTextbookByTextbookCode("TB001")).thenReturn(book());
        assertTrue(assertThrows(ServiceException.class, () -> service.insertTpmTextbook(book()))
                .getMessage().contains("TB001"));
        verify(tpmTextbookMapper, never()).insertTpmTextbook(any());

        when(tpmTextbookMapper.selectTpmTextbookByTextbookCode("TB001")).thenReturn(null);
        when(tpmTextbookMapper.insertTpmTextbook(any(TpmTextbook.class))).thenReturn(1);
        TpmTextbook fresh = book();
        assertEquals(1, service.insertTpmTextbook(fresh));
        assertEquals("0", fresh.getStatus());
        assertEquals("0", fresh.getDelFlag());
        assertNotNull(fresh.getCreateTime());

        TpmTextbook disabled = book();
        disabled.setTextbookCode("TB002");
        disabled.setStatus("1");
        when(tpmTextbookMapper.selectTpmTextbookByTextbookCode("TB002")).thenReturn(null);
        service.insertTpmTextbook(disabled);
        assertEquals("1", disabled.getStatus());
    }

    @Test
    @DisplayName("修改：编码命中他人拒绝，命中自身或无重复放行")
    void update() {
        when(tpmTextbookMapper.selectTpmTextbookByTextbookCode("TB001")).thenReturn(book());
        TpmTextbook other = book();
        other.setTextbookId(2L);
        assertThrows(ServiceException.class, () -> service.updateTpmTextbook(other));

        TpmTextbook self = book();
        when(tpmTextbookMapper.updateTpmTextbook(any(TpmTextbook.class))).thenReturn(1);
        assertEquals(1, service.updateTpmTextbook(self));
        assertNotNull(self.getUpdateTime());

        when(tpmTextbookMapper.selectTpmTextbookByTextbookCode("TB001")).thenReturn(null);
        assertEquals(1, service.updateTpmTextbook(book()));
    }

    @Test
    @DisplayName("导入：空列表拒绝")
    void importEmpty() {
        assertThrows(ServiceException.class, () -> service.importTextbook(null, "admin", false));
        assertThrows(ServiceException.class, () -> service.importTextbook(Collections.emptyList(), "admin", false));
    }

    @Test
    @DisplayName("导入：逐行必填与负价校验，全部失败抛业务异常")
    void importValidationFailures() {
        TpmTextbook noCode = new TpmTextbook();
        noCode.setTitle("A");
        TpmTextbook noTitle = new TpmTextbook();
        noTitle.setTextbookCode("C2");
        TpmTextbook negative = new TpmTextbook();
        negative.setTextbookCode("C3");
        negative.setTitle("B");
        negative.setPrice(new BigDecimal("-1"));
        TpmTextbook existing = new TpmTextbook();
        existing.setTextbookCode("C4");
        existing.setTitle("C");
        when(tpmTextbookMapper.selectTpmTextbookByTextbookCode("C4")).thenReturn(book());

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.importTextbook(Arrays.asList(noCode, noTitle, negative, existing), "admin", false));
        assertTrue(ex.getMessage().contains("教材编码不能为空"));
        assertTrue(ex.getMessage().contains("教材名称不能为空"));
        assertTrue(ex.getMessage().contains("单价不能为负数"));
        assertTrue(ex.getMessage().contains("已存在"));
    }

    @Test
    @DisplayName("导入：新增/更新/异常捕获与部分失败汇总")
    void importSuccessAndMixed() {
        when(tpmTextbookMapper.selectTpmTextbookByTextbookCode("NEW")).thenReturn(null);
        when(tpmTextbookMapper.insertTpmTextbook(any(TpmTextbook.class))).thenReturn(1);
        TpmTextbook fresh = new TpmTextbook();
        fresh.setTextbookCode("NEW");
        fresh.setTitle("新教材");
        String ok = service.importTextbook(Collections.singletonList(fresh), "admin", false);
        assertTrue(ok.contains("全部导入成功"));
        assertEquals("0", fresh.getStatus());
        assertEquals("admin", fresh.getCreateBy());

        when(tpmTextbookMapper.selectTpmTextbookByTextbookCode("UPD")).thenReturn(book());
        when(tpmTextbookMapper.updateTpmTextbook(any(TpmTextbook.class))).thenReturn(1);
        TpmTextbook upd = new TpmTextbook();
        upd.setTextbookCode("UPD");
        upd.setTitle("更新教材");
        String upOk = service.importTextbook(Collections.singletonList(upd), "admin", true);
        assertTrue(upOk.contains("更新成功"));
        assertEquals(1L, upd.getTextbookId());

        when(tpmTextbookMapper.selectTpmTextbookByTextbookCode("BOOM")).thenThrow(new IllegalStateException("db down"));
        TpmTextbook boom = new TpmTextbook();
        boom.setTextbookCode("BOOM");
        boom.setTitle("异常");
        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.importTextbook(Collections.singletonList(boom), "admin", false));
        assertTrue(ex.getMessage().contains("db down"));

        TpmTextbook existingSkip = new TpmTextbook();
        existingSkip.setTextbookCode("NEW");
        existingSkip.setTitle("重复");
        TpmTextbook good = new TpmTextbook();
        good.setTextbookCode("NEW2");
        good.setTitle("好数据");
        when(tpmTextbookMapper.selectTpmTextbookByTextbookCode("NEW")).thenReturn(book());
        when(tpmTextbookMapper.selectTpmTextbookByTextbookCode("NEW2")).thenReturn(null);
        List<TpmTextbook> mixed = Arrays.asList(existingSkip, good);
        String msg = service.importTextbook(mixed, "admin", false);
        assertTrue(msg.contains("成功 1 条"));
        assertTrue(msg.contains("失败 1 条"));
    }
}
