package com.yu.tpm.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.common.exception.ServiceException;
import com.yu.tpm.domain.TpmTextbookOrder;
import com.yu.tpm.mapper.TpmTextbookOrderMapper;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TpmTextbookOrderServiceImplTest {

    @Mock
    private TpmTextbookOrderMapper tpmTextbookOrderMapper;

    @InjectMocks
    private TpmTextbookOrderServiceImpl service;

    private TpmTextbookOrder order() {
        TpmTextbookOrder o = new TpmTextbookOrder();
        o.setOrderId(1L);
        o.setSemesterId(10L);
        o.setClassId(20L);
        o.setTextbookId(30L);
        o.setStudentCount(40);
        return o;
    }

    @Test
    @DisplayName("查询与删除直通 Mapper")
    void queriesAndDeletes() {
        when(tpmTextbookOrderMapper.selectTpmTextbookOrderByOrderId(1L)).thenReturn(order());
        when(tpmTextbookOrderMapper.selectTpmTextbookOrderList(any())).thenReturn(Collections.singletonList(order()));
        when(tpmTextbookOrderMapper.deleteTpmTextbookOrderByOrderId(1L)).thenReturn(1);
        when(tpmTextbookOrderMapper.deleteTpmTextbookOrderByOrderIds(any(Long[].class))).thenReturn(2);
        assertEquals(1L, service.selectTpmTextbookOrderByOrderId(1L).getOrderId());
        assertEquals(1, service.selectTpmTextbookOrderList(new TpmTextbookOrder()).size());
        assertEquals(1, service.deleteTpmTextbookOrderByOrderId(1L));
        assertEquals(2, service.deleteTpmTextbookOrderByOrderIds(new Long[] { 1L, 2L }));
    }

    @Test
    @DisplayName("新增：负数拒绝、重复拒绝；正常补齐征订册数与默认状态")
    void insert() {
        TpmTextbookOrder negative = order();
        negative.setStudentCount(-1);
        assertThrows(ServiceException.class, () -> service.insertTpmTextbookOrder(negative));

        TpmTextbookOrder negativeOrder = order();
        negativeOrder.setOrderCount(-1);
        assertThrows(ServiceException.class, () -> service.insertTpmTextbookOrder(negativeOrder));

        when(tpmTextbookOrderMapper.selectTpmTextbookOrderList(any()))
                .thenReturn(Collections.singletonList(order()));
        assertThrows(ServiceException.class, () -> service.insertTpmTextbookOrder(order()));
        verify(tpmTextbookOrderMapper, never()).insertTpmTextbookOrder(any());

        when(tpmTextbookOrderMapper.selectTpmTextbookOrderList(any())).thenReturn(null);
        when(tpmTextbookOrderMapper.insertTpmTextbookOrder(any())).thenReturn(1);
        TpmTextbookOrder fresh = order();
        fresh.setOrderId(null);
        assertEquals(1, service.insertTpmTextbookOrder(fresh));
        assertEquals(40, fresh.getOrderCount());
        assertEquals("0", fresh.getStatus());
        assertEquals("0", fresh.getDelFlag());
        assertNotNull(fresh.getCreateTime());

        when(tpmTextbookOrderMapper.selectTpmTextbookOrderList(any())).thenReturn(Collections.emptyList());
        TpmTextbookOrder custom = order();
        custom.setOrderId(null);
        custom.setOrderCount(60);
        custom.setStatus("1");
        service.insertTpmTextbookOrder(custom);
        assertEquals(60, custom.getOrderCount());
        assertEquals("1", custom.getStatus());
    }

    @Test
    @DisplayName("修改：不存在拒绝，重复命中他人拒绝，命中自身放行")
    void update() {
        when(tpmTextbookOrderMapper.selectTpmTextbookOrderByOrderId(1L)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.updateTpmTextbookOrder(order()));

        when(tpmTextbookOrderMapper.selectTpmTextbookOrderByOrderId(1L)).thenReturn(order());
        when(tpmTextbookOrderMapper.selectTpmTextbookOrderList(any())).thenReturn(Collections.singletonList(order()));
        when(tpmTextbookOrderMapper.updateTpmTextbookOrder(any())).thenReturn(1);
        TpmTextbookOrder self = order();
        assertEquals(1, service.updateTpmTextbookOrder(self));
        assertNotNull(self.getUpdateTime());

        TpmTextbookOrder other = order();
        other.setOrderId(2L);
        TpmTextbookOrder existing2 = order();
        existing2.setOrderId(2L);
        when(tpmTextbookOrderMapper.selectTpmTextbookOrderByOrderId(2L)).thenReturn(existing2);
        assertThrows(ServiceException.class, () -> service.updateTpmTextbookOrder(other));
    }
}
