package com.yu.dis.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletResponse;

import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.utils.poi.ExcelUtil;
import com.yu.dis.controller.dto.DisSyncTaskForm;
import com.yu.dis.domain.DisSyncTask;
import com.yu.dis.service.impl.DisSyncTaskServiceImpl;

/**
 * 同步任务控制器补充测试：导出端点与编辑表单映射。
 */
@ExtendWith(MockitoExtension.class)
@SuppressWarnings({ "rawtypes", "unchecked" })
class DisSyncTaskControllerExtraTest
{
    @Mock
    private DisSyncTaskServiceImpl disSyncTaskService;

    private DisSyncTaskController controller()
    {
        DisSyncTaskController ctrl = new DisSyncTaskController();
        org.springframework.test.util.ReflectionTestUtils.setField(ctrl, "disSyncTaskService", disSyncTaskService);
        return ctrl;
    }

    @Test
    @DisplayName("export：委托服务查数并构造 ExcelUtil 写出导出")
    void exportUsesExcelUtil()
    {
        when(disSyncTaskService.selectDisSyncTaskList(any())).thenReturn(new ArrayList<>());
        MockHttpServletResponse response = new MockHttpServletResponse();

        try (MockedConstruction<ExcelUtil> construction = mockConstruction(ExcelUtil.class))
        {
            controller().export(response, new DisSyncTask());
            assertEquals(1, construction.constructed().size());
        }
        verify(disSyncTaskService).selectDisSyncTaskList(any(DisSyncTask.class));
    }

    @Test
    @DisplayName("edit：表单属性拷贝为领域对象后委托更新")
    void editCopiesFormFields()
    {
        DisSyncTaskForm form = new DisSyncTaskForm();
        form.setTaskId(9L);
        form.setTaskName("学籍同步");
        form.setTaskCode("SYNC_STUDENT");
        form.setSystemId(3L);
        form.setInterfaceId(5L);
        form.setCronExpression("0 0 2 * * ?");
        form.setSyncMode("INCR");
        form.setStatus("0");
        form.setRemark("r");
        when(disSyncTaskService.updateDisSyncTask(any(DisSyncTask.class))).thenReturn(1);

        AjaxResult result = controller().edit(form);

        assertTrue(result.isSuccess());
        ArgumentCaptor<DisSyncTask> captor = ArgumentCaptor.forClass(DisSyncTask.class);
        verify(disSyncTaskService).updateDisSyncTask(captor.capture());
        DisSyncTask entity = captor.getValue();
        assertEquals(9L, entity.getTaskId());
        assertEquals("学籍同步", entity.getTaskName());
        assertEquals("SYNC_STUDENT", entity.getTaskCode());
        assertEquals(3L, entity.getSystemId());
        assertEquals(5L, entity.getInterfaceId());
        assertEquals("0 0 2 * * ?", entity.getCronExpression());
        assertEquals("INCR", entity.getSyncMode());
        assertEquals("0", entity.getStatus());
        assertEquals("r", entity.getRemark());
    }
}
