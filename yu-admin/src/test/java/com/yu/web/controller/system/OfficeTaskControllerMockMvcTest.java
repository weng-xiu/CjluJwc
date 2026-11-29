package com.yu.web.controller.system;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.yu.common.exception.ServiceException;
import com.yu.common.office.OfficeTask;
import com.yu.common.office.OfficeTaskService;

/**
 * 通用异步任务查询与下载接口测试。
 */
@ExtendWith(MockitoExtension.class)
class OfficeTaskControllerMockMvcTest
{
    @Mock
    private OfficeTaskService officeTaskService;

    @InjectMocks
    private OfficeTaskController controller;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp()
    {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    @DisplayName("最近任务列表透传 limit 并返回统一响应")
    void recent_returnsTaskList() throws Exception
    {
        OfficeTask task = new OfficeTask();
        task.setTaskId(1L);
        task.setTaskStatus(OfficeTask.STATUS_RUNNING);
        when(officeTaskService.listRecent(20)).thenReturn(List.of(task));

        mockMvc.perform(get("/office/task/recent"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0].taskId").value(1))
                .andExpect(jsonPath("$.data[0].principalJson").doesNotExist());

        verify(officeTaskService).listRecent(20);
    }

    @Test
    @DisplayName("任务详情返回进度和终态标记，不暴露内部文件内容")
    void detail_returnsSafeProgressContract() throws Exception
    {
        OfficeTask task = new OfficeTask();
        task.setTaskId(2L);
        task.setTaskStatus(OfficeTask.STATUS_SUCCEEDED);
        task.setTotalCount(5);
        task.setProcessedCount(5);
        task.setPrincipalJson("secret");
        task.setInputData(new byte[] {1, 2});
        when(officeTaskService.getTask(2L)).thenReturn(task);

        mockMvc.perform(get("/office/task/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.progressPercent").value(100))
                .andExpect(jsonPath("$.data.terminal").value(true))
                .andExpect(jsonPath("$.data.principalJson").doesNotExist())
                .andExpect(jsonPath("$.data.inputData").doesNotExist());
    }

    @Test
    @DisplayName("成功任务按结果字节、文件名和内容类型下载")
    void download_writesResultFile() throws Exception
    {
        OfficeTask task = new OfficeTask();
        task.setTaskId(3L);
        task.setTaskStatus(OfficeTask.STATUS_SUCCEEDED);
        task.setResultData(new byte[] {7, 8, 9});
        task.setResultFileName("grades.xlsx");
        task.setContentType(OfficeTaskResultContentType());
        when(officeTaskService.getResult(3L)).thenReturn(task);

        mockMvc.perform(get("/office/task/3/download"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.parseMediaType(OfficeTaskResultContentType())))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("grades.xlsx")))
                .andExpect(content().bytes(new byte[] {7, 8, 9}));
    }

    @Test
    @DisplayName("未成功或没有结果文件时拒绝下载")
    void download_rejectsUnavailableResult()
    {
        OfficeTask task = new OfficeTask();
        task.setTaskId(4L);
        task.setTaskStatus(OfficeTask.STATUS_RUNNING);
        when(officeTaskService.getResult(4L)).thenReturn(task);
        MockHttpServletResponse response = new MockHttpServletResponse();

        ServiceException error = assertThrows(ServiceException.class,
                () -> controller.download(4L, response));
        assertEquals("任务结果尚未生成或不是可下载文件", error.getMessage());
        assertArrayEquals(new byte[0], response.getContentAsByteArray());
    }

    private String OfficeTaskResultContentType()
    {
        return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    }
}
