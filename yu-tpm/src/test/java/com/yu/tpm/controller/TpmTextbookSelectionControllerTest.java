package com.yu.tpm.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.never;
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

import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.utils.poi.ExcelUtil;
import com.yu.tpm.controller.dto.TpmTextbookSelectionAuditForm;
import com.yu.tpm.domain.TpmTextbookSelection;
import com.yu.tpm.service.impl.TpmTextbookSelectionServiceImpl;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TpmTextbookSelectionControllerTest {

    @Mock
    private TpmTextbookSelectionServiceImpl service;

    @InjectMocks
    private TpmTextbookSelectionController controller;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
        com.yu.common.core.domain.entity.SysUser sysUser = new com.yu.common.core.domain.entity.SysUser();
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

    private TpmTextbookSelection selection() {
        TpmTextbookSelection s = new TpmTextbookSelection();
        s.setSelectionId(1L);
        s.setSemesterId(10L);
        s.setCourseId(20L);
        s.setTextbookId(30L);
        s.setStatus("0");
        return s;
    }

    @Test
    @DisplayName("list/getInfo 路由与查询绑定")
    void listAndGetInfo() throws Exception {
        when(service.selectTpmTextbookSelectionList(any())).thenReturn(Collections.singletonList(selection()));
        when(service.selectTpmTextbookSelectionBySelectionId(1L)).thenReturn(selection());
        mockMvc.perform(get("/tpm/textbookSelection/list").param("status", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rows[0].selectionId").value(1));
        ArgumentCaptor<TpmTextbookSelection> captor = ArgumentCaptor.forClass(TpmTextbookSelection.class);
        verify(service).selectTpmTextbookSelectionList(captor.capture());
        assertEquals("0", captor.getValue().getStatus());

        mockMvc.perform(get("/tpm/textbookSelection/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.selectionId").value(1));
    }

    @Test
    @DisplayName("add/edit：必填校验与属性复制")
    void addAndEdit() throws Exception {
        when(service.insertTpmTextbookSelection(any())).thenReturn(1);
        mockMvc.perform(post("/tpm/textbookSelection")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"semesterId\":10,\"courseId\":20,\"textbookId\":30,\"selectType\":\"1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        ArgumentCaptor<TpmTextbookSelection> captor = ArgumentCaptor.forClass(TpmTextbookSelection.class);
        verify(service).insertTpmTextbookSelection(captor.capture());
        assertEquals(10L, captor.getValue().getSemesterId());

        mockMvc.perform(post("/tpm/textbookSelection")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":20,\"textbookId\":30}"))
                .andExpect(status().isBadRequest());

        when(service.updateTpmTextbookSelection(any())).thenReturn(1);
        mockMvc.perform(put("/tpm/textbookSelection")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"selectionId\":1,\"semesterId\":10,\"courseId\":20,\"textbookId\":30,\"applyReason\":\"新版\"}"))
                .andExpect(status().isOk());
        verify(service).updateTpmTextbookSelection(any());
    }

    @Test
    @DisplayName("remove/submit/deptAudit/eduAudit：路由、登录名透传与必填校验")
    void removeAndActions() throws Exception {
        when(service.deleteTpmTextbookSelectionBySelectionIds(any(Long[].class))).thenReturn(2);
        mockMvc.perform(delete("/tpm/textbookSelection/1,2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        when(service.submit(1L, "tester")).thenReturn(1);
        mockMvc.perform(post("/tpm/textbookSelection/submit/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        verify(service).submit(1L, "tester");

        when(service.deptAudit(any(), eq("tester"))).thenReturn(1);
        when(service.eduAudit(any(), eq("tester"))).thenReturn(1);
        mockMvc.perform(post("/tpm/textbookSelection/deptAudit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"selectionId\":1,\"approved\":true,\"remark\":\"同意\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        ArgumentCaptor<TpmTextbookSelectionAuditForm> captor = ArgumentCaptor.forClass(TpmTextbookSelectionAuditForm.class);
        verify(service).deptAudit(captor.capture(), eq("tester"));
        assertEquals(Boolean.TRUE, captor.getValue().getApproved());

        mockMvc.perform(post("/tpm/textbookSelection/eduAudit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"selectionId\":1,\"approved\":false}"))
                .andExpect(status().isOk());
        verify(service, org.mockito.Mockito.times(1)).eduAudit(any(), eq("tester"));

        mockMvc.perform(post("/tpm/textbookSelection/eduAudit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"selectionId\":1}"))
                .andExpect(status().isBadRequest());
        verify(service, never()).eduAudit(org.mockito.ArgumentMatchers.argThat(f -> f.getApproved() == null), any());
    }

    @Test
    @DisplayName("export：构造 ExcelUtil")
    void export() {
        when(service.selectTpmTextbookSelectionList(any())).thenReturn(Collections.emptyList());
        try (MockedConstruction<ExcelUtil> construction = mockConstruction(ExcelUtil.class)) {
            controller.export(new MockHttpServletResponse(), new TpmTextbookSelection());
            assertEquals(1, construction.constructed().size());
        }
    }
}
