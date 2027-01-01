package com.yu.tpm.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Collections;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.yu.common.utils.poi.ExcelUtil;
import com.yu.tpm.domain.TpmTextbookOrder;
import com.yu.tpm.service.impl.TpmTextbookOrderServiceImpl;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TpmTextbookOrderControllerTest {

    @Mock
    private TpmTextbookOrderServiceImpl service;

    @InjectMocks
    private TpmTextbookOrderController controller;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    private TpmTextbookOrder order() {
        TpmTextbookOrder o = new TpmTextbookOrder();
        o.setOrderId(1L);
        o.setSemesterId(10L);
        o.setClassId(20L);
        o.setTextbookId(30L);
        o.setOrderCount(40);
        return o;
    }

    @Test
    @DisplayName("list/getInfo：路由与查询绑定")
    void listAndGetInfo() throws Exception {
        when(service.selectTpmTextbookOrderList(any())).thenReturn(Collections.singletonList(order()));
        when(service.selectTpmTextbookOrderByOrderId(1L)).thenReturn(order());
        mockMvc.perform(get("/tpm/textbookOrder/list").param("classId", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rows[0].orderId").value(1));
        ArgumentCaptor<TpmTextbookOrder> captor = ArgumentCaptor.forClass(TpmTextbookOrder.class);
        verify(service).selectTpmTextbookOrderList(captor.capture());
        assertEquals(20L, captor.getValue().getClassId());

        mockMvc.perform(get("/tpm/textbookOrder/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderCount").value(40));
    }

    @Test
    @DisplayName("add/edit/remove：必填校验、属性复制与批量删除")
    void addEditRemove() throws Exception {
        when(service.insertTpmTextbookOrder(any())).thenReturn(1);
        mockMvc.perform(post("/tpm/textbookOrder")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"semesterId\":10,\"classId\":20,\"textbookId\":30,\"orderCount\":40}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        ArgumentCaptor<TpmTextbookOrder> captor = ArgumentCaptor.forClass(TpmTextbookOrder.class);
        verify(service).insertTpmTextbookOrder(captor.capture());
        assertEquals(40, captor.getValue().getOrderCount());

        mockMvc.perform(post("/tpm/textbookOrder").contentType(MediaType.APPLICATION_JSON).content("{\"classId\":20}"))
                .andExpect(status().isBadRequest());

        when(service.updateTpmTextbookOrder(any())).thenReturn(1);
        mockMvc.perform(put("/tpm/textbookOrder")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderId\":1,\"semesterId\":10,\"classId\":20,\"textbookId\":30,\"status\":\"1\"}"))
                .andExpect(status().isOk());
        verify(service).updateTpmTextbookOrder(any());

        when(service.deleteTpmTextbookOrderByOrderIds(any(Long[].class))).thenReturn(2);
        mockMvc.perform(delete("/tpm/textbookOrder/1,2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("export：构造 ExcelUtil 并委托查数")
    void export() {
        when(service.selectTpmTextbookOrderList(any())).thenReturn(Collections.emptyList());
        try (MockedConstruction<ExcelUtil> construction = mockConstruction(ExcelUtil.class)) {
            controller.export(new MockHttpServletResponse(), new TpmTextbookOrder());
            assertEquals(1, construction.constructed().size());
        }
        verify(service).selectTpmTextbookOrderList(any(TpmTextbookOrder.class));
    }
}
