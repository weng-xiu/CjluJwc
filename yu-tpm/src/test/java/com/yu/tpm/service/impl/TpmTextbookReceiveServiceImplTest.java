package com.yu.tpm.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.Date;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.common.exception.ServiceException;
import com.yu.tpm.domain.TpmTextbookReceive;
import com.yu.tpm.mapper.TpmTextbookReceiveMapper;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TpmTextbookReceiveServiceImplTest {

    @Mock
    private TpmTextbookReceiveMapper tpmTextbookReceiveMapper;

    @InjectMocks
    private TpmTextbookReceiveServiceImpl service;

    private TpmTextbookReceive receive(String status) {
        TpmTextbookReceive r = new TpmTextbookReceive();
        r.setReceiveId(1L);
        r.setSemesterId(10L);
        r.setReceiverName("张老师");
        r.setReceiverType("1");
        r.setTextbookId(30L);
        r.setQuantity(2);
        r.setStatus(status);
        return r;
    }

    @Test
    @DisplayName("查询与删除直通 Mapper")
    void queriesAndDeletes() {
        when(tpmTextbookReceiveMapper.selectTpmTextbookReceiveByReceiveId(1L)).thenReturn(receive("0"));
        when(tpmTextbookReceiveMapper.selectTpmTextbookReceiveList(any())).thenReturn(Collections.singletonList(receive("0")));
        when(tpmTextbookReceiveMapper.deleteTpmTextbookReceiveByReceiveId(1L)).thenReturn(1);
        when(tpmTextbookReceiveMapper.deleteTpmTextbookReceiveByReceiveIds(any(Long[].class))).thenReturn(2);
        assertEquals("张老师", service.selectTpmTextbookReceiveByReceiveId(1L).getReceiverName());
        assertEquals(1, service.selectTpmTextbookReceiveList(new TpmTextbookReceive()).size());
        assertEquals(1, service.deleteTpmTextbookReceiveByReceiveId(1L));
        assertEquals(2, service.deleteTpmTextbookReceiveByReceiveIds(new Long[] { 1L, 2L }));
    }

    @Test
    @DisplayName("登记：数量必须大于0；默认补充类型/状态/领用时间/创建时间")
    void insert() {
        TpmTextbookReceive nullQty = receive(null);
        nullQty.setQuantity(null);
        assertThrows(ServiceException.class, () -> service.insertTpmTextbookReceive(nullQty));
        TpmTextbookReceive zeroQty = receive(null);
        zeroQty.setQuantity(0);
        assertThrows(ServiceException.class, () -> service.insertTpmTextbookReceive(zeroQty));

        when(tpmTextbookReceiveMapper.insertTpmTextbookReceive(any())).thenReturn(1);
        TpmTextbookReceive fresh = receive(null);
        fresh.setReceiverType(null);
        assertEquals(1, service.insertTpmTextbookReceive(fresh));
        assertEquals("1", fresh.getReceiverType());
        assertEquals("0", fresh.getStatus());
        assertEquals("0", fresh.getDelFlag());
        assertNotNull(fresh.getReceiveTime());
        assertNotNull(fresh.getCreateTime());

        Date fixed = new Date(1700000000000L);
        TpmTextbookReceive withTime = receive(null);
        withTime.setReceiveTime(fixed);
        service.insertTpmTextbookReceive(withTime);
        assertEquals(fixed, withTime.getReceiveTime());
        assertEquals("1", withTime.getReceiverType());
    }

    @Test
    @DisplayName("修改：不存在/已撤销拒绝；数量非法拒绝；正常更新写入时间")
    void update() {
        when(tpmTextbookReceiveMapper.selectTpmTextbookReceiveByReceiveId(1L)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.updateTpmTextbookReceive(receive("0")));

        when(tpmTextbookReceiveMapper.selectTpmTextbookReceiveByReceiveId(1L)).thenReturn(receive("1"));
        assertThrows(ServiceException.class, () -> service.updateTpmTextbookReceive(receive("0")));

        when(tpmTextbookReceiveMapper.selectTpmTextbookReceiveByReceiveId(1L)).thenReturn(receive("0"));
        TpmTextbookReceive badQty = receive("0");
        badQty.setQuantity(0);
        assertThrows(ServiceException.class, () -> service.updateTpmTextbookReceive(badQty));

        when(tpmTextbookReceiveMapper.updateTpmTextbookReceive(any())).thenReturn(1);
        TpmTextbookReceive update = receive("0");
        assertEquals(1, service.updateTpmTextbookReceive(update));
        assertNotNull(update.getUpdateTime());

        TpmTextbookReceive noQty = receive("0");
        noQty.setQuantity(null);
        assertEquals(1, service.updateTpmTextbookReceive(noQty));
    }

    @Test
    @DisplayName("撤销：不存在/已撤销拒绝；正常记录置为已撤销并留痕操作人")
    void revoke() {
        when(tpmTextbookReceiveMapper.selectTpmTextbookReceiveByReceiveId(1L)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.revoke(1L, "admin"));

        when(tpmTextbookReceiveMapper.selectTpmTextbookReceiveByReceiveId(1L)).thenReturn(receive("1"));
        assertThrows(ServiceException.class, () -> service.revoke(1L, "admin"));

        when(tpmTextbookReceiveMapper.selectTpmTextbookReceiveByReceiveId(1L)).thenReturn(receive("0"));
        when(tpmTextbookReceiveMapper.updateTpmTextbookReceive(any())).thenReturn(1);
        assertEquals(1, service.revoke(1L, "admin"));
        verify(tpmTextbookReceiveMapper).updateTpmTextbookReceive(org.mockito.ArgumentMatchers.argThat(r ->
                "1".equals(r.getStatus()) && "admin".equals(r.getUpdateBy()) && r.getUpdateTime() != null));
    }
}
