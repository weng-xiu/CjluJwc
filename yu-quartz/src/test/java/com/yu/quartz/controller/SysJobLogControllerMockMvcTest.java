package com.yu.quartz.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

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

import com.yu.quartz.domain.SysJobLog;
import com.yu.quartz.service.impl.SysJobLogServiceImpl;

/**
 * 调度日志接口层测试（G5 覆盖率爬坡 · V6.30 · yu-quartz，MockMvc standalone）。
 *
 * <p>标准只读/删除控制器，未使用登录上下文。校验路由 {@code /monitor/jobLog}、
 * list 查询条件绑定与表格分页结构、getInfo 路径变量、remove 逗号数组批量删除、clean 清空。
 * Excel 导出依赖真实 POI 输出流，不属纯接口层契约故不模拟（同 yu-brm MockMvc 惯例）。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SysJobLogControllerMockMvcTest
{
    @Mock
    private SysJobLogServiceImpl jobLogService;

    @InjectMocks
    private SysJobLogController controller;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp()
    {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    @DisplayName("list：查询条件绑定进域对象并返回表格分页结构")
    void list_bindsQueryFields() throws Exception
    {
        when(jobLogService.selectJobLogList(any(SysJobLog.class))).thenReturn(List.of());

        mockMvc.perform(get("/monitor/jobLog/list").param("jobName", "同步任务"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.rows").isArray());

        verify(jobLogService).selectJobLogList(any(SysJobLog.class));
    }

    @Test
    @DisplayName("getInfo：路径变量绑定 jobLogId 并返回日志对象")
    void getInfo_returnsJobLog() throws Exception
    {
        SysJobLog jobLog = new SysJobLog();
        jobLog.setJobLogId(3L);
        jobLog.setJobName("同步任务");
        when(jobLogService.selectJobLogById(3L)).thenReturn(jobLog);

        mockMvc.perform(get("/monitor/jobLog/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.jobLogId").value(3))
                .andExpect(jsonPath("$.data.jobName").value("同步任务"));
    }

    @Test
    @DisplayName("remove：逗号路径变量批量删除绑定 Long[]")
    void remove_bindsCommaArray() throws Exception
    {
        when(jobLogService.deleteJobLogByIds(any(Long[].class))).thenReturn(2);

        mockMvc.perform(delete("/monitor/jobLog/1,2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(jobLogService).deleteJobLogByIds(any(Long[].class));
    }

    @Test
    @DisplayName("clean：清空调度日志返回成功")
    void clean_returnsSuccess() throws Exception
    {
        mockMvc.perform(delete("/monitor/jobLog/clean"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(jobLogService).cleanJobLog();
    }
}
