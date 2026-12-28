package com.yu.oa.controller;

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
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.utils.poi.ExcelUtil;
import com.yu.oa.controller.dto.OaMeetingForm;
import com.yu.oa.domain.OaMeeting;
import com.yu.oa.service.impl.OaMeetingServiceImpl;

/**
 * 会议管理控制器补充测试：导出与编辑表单映射。
 */
@ExtendWith(MockitoExtension.class)
@SuppressWarnings({ "rawtypes", "unchecked" })
class OaMeetingControllerExtraTest
{
    @Mock
    private OaMeetingServiceImpl oaMeetingService;

    private OaMeetingController controller()
    {
        OaMeetingController ctrl = new OaMeetingController();
        ReflectionTestUtils.setField(ctrl, "oaMeetingService", oaMeetingService);
        return ctrl;
    }

    @Test
    @DisplayName("export：委托服务查数并构造 ExcelUtil 导出")
    void exportUsesExcelUtil()
    {
        when(oaMeetingService.selectOaMeetingList(any(OaMeeting.class))).thenReturn(new ArrayList<>());
        try (MockedConstruction<ExcelUtil> construction = mockConstruction(ExcelUtil.class))
        {
            controller().export(new MockHttpServletResponse(), new OaMeeting());
            assertEquals(1, construction.constructed().size());
        }
        verify(oaMeetingService).selectOaMeetingList(any(OaMeeting.class));
    }

    @Test
    @DisplayName("edit：表单属性拷贝为领域对象后委托更新")
    void editCopiesFormFields()
    {
        OaMeetingForm form = new OaMeetingForm();
        form.setMeetingId(5L);
        form.setMeetingTheme("年度教学工作会议");
        form.setRoomId(3L);
        form.setMeetingType("线下");
        form.setContent("议程");
        form.setStatus("0");
        form.setRemark("备注");
        when(oaMeetingService.updateOaMeeting(any(OaMeeting.class))).thenReturn(1);

        AjaxResult result = controller().edit(form);

        assertTrue(result.isSuccess());
        ArgumentCaptor<OaMeeting> captor = ArgumentCaptor.forClass(OaMeeting.class);
        verify(oaMeetingService).updateOaMeeting(captor.capture());
        OaMeeting entity = captor.getValue();
        assertEquals(5L, entity.getMeetingId());
        assertEquals("年度教学工作会议", entity.getMeetingTheme());
        assertEquals(3L, entity.getRoomId());
        assertEquals("线下", entity.getMeetingType());
        assertEquals("议程", entity.getContent());
        assertEquals("0", entity.getStatus());
        assertEquals("备注", entity.getRemark());
    }
}
