package com.yu.tpm.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.yu.tpm.service.impl.TpmTextbookStatServiceImpl;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TpmTextbookStatControllerTest {

    @Mock
    private TpmTextbookStatServiceImpl service;

    @InjectMocks
    private TpmTextbookStatController controller;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    @DisplayName("summary：按学期返回汇总指标")
    void summary() throws Exception {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("textbookCount", 12);
        data.put("orderTotal", 300);
        when(service.summary(10L)).thenReturn(data);

        mockMvc.perform(get("/tpm/textbookStat/summary").param("semesterId", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.textbookCount").value(12))
                .andExpect(jsonPath("$.data.orderTotal").value(300));
        verify(service).summary(10L);
    }

    @Test
    @DisplayName("list：未选用课程清单返回表格结构")
    void list() throws Exception {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("courseCode", "CS101");
        row.put("courseName", "程序设计基础");
        when(service.listUnusedCourses(null)).thenReturn(Collections.singletonList(row));

        mockMvc.perform(get("/tpm/textbookStat/list"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rows[0].courseCode").value("CS101"));
        verify(service).listUnusedCourses(null);
    }
}
