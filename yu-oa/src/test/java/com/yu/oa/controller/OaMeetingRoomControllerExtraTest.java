package com.yu.oa.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Date;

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
import com.yu.oa.controller.dto.OaMeetingRoomForm;
import com.yu.oa.domain.OaMeetingRoom;
import com.yu.oa.service.impl.OaMeetingRoomServiceImpl;
import com.yu.oa.service.impl.OaMeetingServiceImpl;

/**
 * 会议室控制器补充测试：占用日历默认日期、导出、编辑映射与删除。
 */
@ExtendWith(MockitoExtension.class)
@SuppressWarnings({ "rawtypes", "unchecked" })
class OaMeetingRoomControllerExtraTest
{
    @Mock
    private OaMeetingRoomServiceImpl oaMeetingRoomService;

    @Mock
    private OaMeetingServiceImpl oaMeetingService;

    private OaMeetingRoomController controller()
    {
        OaMeetingRoomController ctrl = new OaMeetingRoomController();
        ReflectionTestUtils.setField(ctrl, "oaMeetingRoomService", oaMeetingRoomService);
        ReflectionTestUtils.setField(ctrl, "oaMeetingService", oaMeetingService);
        return ctrl;
    }

    @Test
    @DisplayName("occupancy：未传日期或空串按当天查询占用")
    void occupancyDefaultsToToday()
    {
        when(oaMeetingService.roomOccupancy(eq(7L), any(Date.class), any(Date.class)))
                .thenReturn(new ArrayList<>());
        OaMeetingRoomController ctrl = controller();

        assertTrue(ctrl.occupancy(7L, null).isSuccess());
        assertTrue(ctrl.occupancy(7L, "").isSuccess());
        assertTrue(ctrl.occupancy(7L, "2026-12-28").isSuccess());
        verify(oaMeetingService, org.mockito.Mockito.times(3))
                .roomOccupancy(eq(7L), any(Date.class), any(Date.class));
    }

    @Test
    @DisplayName("export：委托服务查数并构造 ExcelUtil 导出")
    void exportUsesExcelUtil()
    {
        when(oaMeetingRoomService.selectOaMeetingRoomList(any(OaMeetingRoom.class)))
                .thenReturn(new ArrayList<>());
        try (MockedConstruction<ExcelUtil> construction = mockConstruction(ExcelUtil.class))
        {
            controller().export(new MockHttpServletResponse(), new OaMeetingRoom());
            assertEquals(1, construction.constructed().size());
        }
    }

    @Test
    @DisplayName("edit/remove：表单属性拷贝后委托更新与批量删除")
    void editAndRemove()
    {
        OaMeetingRoomForm form = new OaMeetingRoomForm();
        form.setRoomId(9L);
        form.setRoomName("第一会议室");
        form.setRoomLocation("行政楼101");
        form.setCapacity(30);
        when(oaMeetingRoomService.updateOaMeetingRoom(any(OaMeetingRoom.class))).thenReturn(1);
        when(oaMeetingRoomService.deleteOaMeetingRoomByRoomIds(any())).thenReturn(2);
        OaMeetingRoomController ctrl = controller();

        AjaxResult editRes = ctrl.edit(form);
        assertTrue(editRes.isSuccess());
        ArgumentCaptor<OaMeetingRoom> captor = ArgumentCaptor.forClass(OaMeetingRoom.class);
        verify(oaMeetingRoomService).updateOaMeetingRoom(captor.capture());
        assertEquals(9L, captor.getValue().getRoomId());
        assertEquals("第一会议室", captor.getValue().getRoomName());
        assertEquals("行政楼101", captor.getValue().getRoomLocation());
        assertEquals(30, captor.getValue().getCapacity());

        AjaxResult removeRes = ctrl.remove(new Long[] { 1L, 2L });
        assertTrue(removeRes.isSuccess());
        verify(oaMeetingRoomService).deleteOaMeetingRoomByRoomIds(new Long[] { 1L, 2L });
    }
}
