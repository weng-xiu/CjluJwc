package com.yu.tpm.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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

import org.junit.jupiter.api.AfterEach;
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
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.utils.poi.ExcelUtil;
import com.yu.tpm.domain.TpmTextbookReceive;
import com.yu.tpm.service.impl.TpmTextbookReceiveServiceImpl;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TpmTextbookReceiveControllerTest {

    @Mock
    private TpmTextbookReceiveServiceImpl service;

    @InjectMocks
    private TpmTextbookReceiveController controller;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
        SysUser sysUser = new SysUser();
        sysUser.setUserName("tester");
        LoginUser loginUser = new LoginUser();
        loginUser.setUser(sysUser);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(loginUser, null));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private TpmTextbookReceive receive() {
        TpmTextbookReceive r = new TpmTextbookReceive();
        r.setReceiveId(1L);
        r.setSemesterId(10L);
        r.setReceiverName("张老师");
        r.setReceiverType("1");
        r.setTextbookId(30L);
        r.setQuantity(2);
        r.setStatus("0");
        return r;
    }

    @Test
    @DisplayName("list/getInfo：路由与查询绑定")
    void listAndGetInfo() throws Exception {
        when(service.selectTpmTextbookReceiveList(any())).thenReturn(Collections.singletonList(receive()));
        when(service.selectTpmTextbookReceiveByReceiveId(1L)).thenReturn(receive());
        mockMvc.perform(get("/tpm/textbookReceive/list").param("receiverName", "张"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rows[0].receiveId").value(1));
        ArgumentCaptor<TpmTextbookReceive> captor = ArgumentCaptor.forClass(TpmTextbookReceive.class);
        verify(service).selectTpmTextbookReceiveList(captor.capture());
        assertEquals("张", captor.getValue().getReceiverName());

        mockMvc.perform(get("/tpm/textbookReceive/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.quantity").value(2));
    }

    @Test
    @DisplayName("add/edit/remove/revoke：必填校验、属性复制、批量删除与撤销登录名")
    void addEditRemoveRevoke() throws Exception {
        when(service.insertTpmTextbookReceive(any())).thenReturn(1);
        mockMvc.perform(post("/tpm/textbookReceive")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"semesterId\":10,\"receiverName\":\"张老师\",\"receiverType\":\"1\",\"textbookId\":30,\"quantity\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        ArgumentCaptor<TpmTextbookReceive> captor = ArgumentCaptor.forClass(TpmTextbookReceive.class);
        verify(service).insertTpmTextbookReceive(captor.capture());
        assertEquals(2, captor.getValue().getQuantity());

        mockMvc.perform(post("/tpm/textbookReceive")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"semesterId\":10,\"textbookId\":30,\"quantity\":2}"))
                .andExpect(status().isBadRequest());

        when(service.updateTpmTextbookReceive(any())).thenReturn(1);
        mockMvc.perform(put("/tpm/textbookReceive")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"receiveId\":1,\"semesterId\":10,\"receiverName\":\"张老师\",\"receiverType\":\"2\",\"textbookId\":30,\"quantity\":3}"))
                .andExpect(status().isOk());
        verify(service).updateTpmTextbookReceive(any());

        when(service.deleteTpmTextbookReceiveByReceiveIds(any(Long[].class))).thenReturn(2);
        mockMvc.perform(delete("/tpm/textbookReceive/1,2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        when(service.revoke(1L, "tester")).thenReturn(1);
        mockMvc.perform(post("/tpm/textbookReceive/revoke/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        verify(service).revoke(1L, "tester");
    }

    @Test
    @DisplayName("export：构造 ExcelUtil 并委托查数")
    void export() {
        when(service.selectTpmTextbookReceiveList(any())).thenReturn(Collections.emptyList());
        try (MockedConstruction<ExcelUtil> construction = mockConstruction(ExcelUtil.class)) {
            controller.export(new MockHttpServletResponse(), new TpmTextbookReceive());
            assertEquals(1, construction.constructed().size());
        }
        verify(service).selectTpmTextbookReceiveList(any(TpmTextbookReceive.class));
    }
}
