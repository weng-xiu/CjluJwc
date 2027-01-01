package com.yu.tpm.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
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

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.multipart.MultipartFile;

import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.utils.poi.ExcelUtil;
import com.yu.tpm.domain.TpmTextbook;
import com.yu.tpm.service.impl.TpmTextbookServiceImpl;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TpmTextbookControllerTest {

    @Mock
    private TpmTextbookServiceImpl tpmTextbookService;

    @InjectMocks
    private TpmTextbookController controller;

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

    private TpmTextbook book() {
        TpmTextbook b = new TpmTextbook();
        b.setTextbookId(1L);
        b.setTextbookCode("TB001");
        b.setTitle("高等数学");
        return b;
    }

    @Test
    @DisplayName("list/getInfo：路由、查询绑定与返回体")
    void listAndGetInfo() throws Exception {
        when(tpmTextbookService.selectTpmTextbookList(any())).thenReturn(Collections.singletonList(book()));
        mockMvc.perform(get("/tpm/textbook/list").param("title", "数学"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rows[0].textbookCode").value("TB001"));
        ArgumentCaptor<TpmTextbook> captor = ArgumentCaptor.forClass(TpmTextbook.class);
        verify(tpmTextbookService).selectTpmTextbookList(captor.capture());
        assertEquals("数学", captor.getValue().getTitle());

        when(tpmTextbookService.selectTpmTextbookByTextbookId(1L)).thenReturn(book());
        mockMvc.perform(get("/tpm/textbook/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.textbookId").value(1))
                .andExpect(jsonPath("$.data.title").value("高等数学"));
    }

    @Test
    @DisplayName("add/edit：合法请求体落库；缺失必填被 @Validated 拦截")
    void addAndEdit() throws Exception {
        when(tpmTextbookService.insertTpmTextbook(any())).thenReturn(1);
        mockMvc.perform(post("/tpm/textbook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"textbookCode\":\"TB001\",\"title\":\"高等数学\",\"price\":12.5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        ArgumentCaptor<TpmTextbook> addCaptor = ArgumentCaptor.forClass(TpmTextbook.class);
        verify(tpmTextbookService).insertTpmTextbook(addCaptor.capture());
        assertEquals("TB001", addCaptor.getValue().getTextbookCode());

        mockMvc.perform(post("/tpm/textbook").contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"无编码\"}"))
                .andExpect(status().isBadRequest());

        when(tpmTextbookService.updateTpmTextbook(any())).thenReturn(1);
        mockMvc.perform(put("/tpm/textbook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"textbookId\":1,\"textbookCode\":\"TB001\",\"title\":\"线性代数\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        ArgumentCaptor<TpmTextbook> editCaptor = ArgumentCaptor.forClass(TpmTextbook.class);
        verify(tpmTextbookService).updateTpmTextbook(editCaptor.capture());
        assertEquals("线性代数", editCaptor.getValue().getTitle());
    }

    @Test
    @DisplayName("remove：逗号数组批量删除绑定 Long[]")
    void remove() throws Exception {
        when(tpmTextbookService.deleteTpmTextbookByTextbookIds(any(Long[].class))).thenReturn(2);
        mockMvc.perform(delete("/tpm/textbook/5,6"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        ArgumentCaptor<Long[]> captor = ArgumentCaptor.forClass(Long[].class);
        verify(tpmTextbookService).deleteTpmTextbookByTextbookIds(captor.capture());
        assertEquals(2, captor.getValue().length);
    }

    @Test
    @DisplayName("export/importTemplate：构造 ExcelUtil 并委托查数/写模板")
    void exportAndTemplate() {
        when(tpmTextbookService.selectTpmTextbookList(any())).thenReturn(Collections.emptyList());
        MockHttpServletResponse response = new MockHttpServletResponse();
        try (MockedConstruction<ExcelUtil> construction = mockConstruction(ExcelUtil.class)) {
            controller.export(response, new TpmTextbook());
            controller.importTemplate(response);
            assertEquals(2, construction.constructed().size());
        }
        verify(tpmTextbookService).selectTpmTextbookList(any(TpmTextbook.class));
    }

    @Test
    @DisplayName("importData：解析文件、取当前登录名并回传导入结果")
    void importData() throws Exception {
        try (MockedConstruction<ExcelUtil> construction = mockConstruction(ExcelUtil.class, (mockObj, ctx) ->
                when(mockObj.importExcel(any(InputStream.class))).thenReturn(new ArrayList<>()))) {
            MultipartFile file = mock(MultipartFile.class);
            when(file.getInputStream()).thenReturn(new ByteArrayInputStream(new byte[] { 1 }));
            when(tpmTextbookService.importTextbook(anyList(), eq("tester"), eq(true))).thenReturn("教材导入完成");
            AjaxResult result = controller.importData(file, true);
            assertTrue(result.isSuccess());
            assertEquals("教材导入完成", result.get(AjaxResult.MSG_TAG));
            verify(tpmTextbookService).importTextbook(anyList(), eq("tester"), eq(true));
        }
    }

    @Test
    @DisplayName("importData：MultipartFile 路径可用 MockMultipartFile 触发")
    void importDataWithMockFile() throws Exception {
        try (MockedConstruction<ExcelUtil> construction = mockConstruction(ExcelUtil.class, (mockObj, ctx) ->
                when(mockObj.importExcel(any(InputStream.class))).thenReturn(new ArrayList<>()))) {
            MockMultipartFile file = new MockMultipartFile("file", "book.xlsx", "application/vnd.ms-excel", new byte[] { 1 });
            when(tpmTextbookService.importTextbook(anyList(), eq("tester"), eq(false))).thenReturn("ok");
            assertEquals("ok", controller.importData(file, false).get(AjaxResult.MSG_TAG));
        }
    }
}
