package com.yu.sam.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.core.page.TableDataInfo;
import com.yu.common.utils.web.PageUtils;
import com.yu.sam.controller.dto.SamObeCourseSupportForm;
import com.yu.sam.controller.dto.SamObeGraduationRequirementForm;
import com.yu.sam.controller.dto.SamObeIndicatorPointForm;
import com.yu.sam.domain.SamObeCourseSupport;
import com.yu.sam.domain.SamObeGraduationRequirement;
import com.yu.sam.domain.SamObeIndicatorPoint;
import com.yu.sam.service.impl.SamObeAttainmentServiceImpl;

/**
 * OBE 达成度控制器测试：毕业要求/指标点/课程支撑三类资源的列表、详情、增删改与达成度计算端点。
 */
@ExtendWith(MockitoExtension.class)
class SamObeControllerCoverageTest
{
    @Mock
    private SamObeAttainmentServiceImpl obeService;

    @InjectMocks
    private SamObeController controller;

    @Test
    @DisplayName("毕业要求：列表分页、详情、新增、修改与删除")
    void requirementEndpoints()
    {
        SamObeGraduationRequirement req = new SamObeGraduationRequirement();
        when(obeService.selectRequirementList(any(SamObeGraduationRequirement.class))).thenReturn(List.of(req));
        when(obeService.selectRequirementByGrId(1L)).thenReturn(req);
        when(obeService.insertRequirement(any(SamObeGraduationRequirement.class))).thenReturn(1);
        when(obeService.updateRequirement(any(SamObeGraduationRequirement.class))).thenReturn(1);
        when(obeService.deleteRequirementByGrIds(any())).thenReturn(2);

        try (MockedStatic<PageUtils> pageUtils = mockStatic(PageUtils.class))
        {
            TableDataInfo info = controller.requirementList(new SamObeGraduationRequirement());
            assertEquals(1, info.getRows().size());
        }
        AjaxResult getRes = controller.requirementGet(1L);
        assertSame(req, getRes.get(AjaxResult.DATA_TAG));
        assertTrue(controller.requirementAdd(new SamObeGraduationRequirementForm()).isSuccess());
        assertTrue(controller.requirementEdit(new SamObeGraduationRequirementForm()).isSuccess());
        assertTrue(controller.requirementRemove(new Long[] { 1L, 2L }).isSuccess());
        verify(obeService).deleteRequirementByGrIds(new Long[] { 1L, 2L });
    }

    @Test
    @DisplayName("指标点：列表分页、详情、新增、修改与删除")
    void indicatorEndpoints()
    {
        SamObeIndicatorPoint point = new SamObeIndicatorPoint();
        when(obeService.selectIndicatorList(any(SamObeIndicatorPoint.class))).thenReturn(List.of(point));
        when(obeService.selectIndicatorByIpId(2L)).thenReturn(point);
        when(obeService.insertIndicator(any(SamObeIndicatorPoint.class))).thenReturn(1);
        when(obeService.updateIndicator(any(SamObeIndicatorPoint.class))).thenReturn(1);
        when(obeService.deleteIndicatorByIpIds(any())).thenReturn(2);

        try (MockedStatic<PageUtils> pageUtils = mockStatic(PageUtils.class))
        {
            assertEquals(1, controller.indicatorList(new SamObeIndicatorPoint()).getRows().size());
        }
        assertSame(point, controller.indicatorGet(2L).get(AjaxResult.DATA_TAG));
        assertTrue(controller.indicatorAdd(new SamObeIndicatorPointForm()).isSuccess());
        assertTrue(controller.indicatorEdit(new SamObeIndicatorPointForm()).isSuccess());
        assertTrue(controller.indicatorRemove(new Long[] { 2L }).isSuccess());
        verify(obeService).deleteIndicatorByIpIds(new Long[] { 2L });
    }

    @Test
    @DisplayName("课程支撑：列表分页、详情、新增、修改与删除")
    void supportEndpoints()
    {
        SamObeCourseSupport support = new SamObeCourseSupport();
        when(obeService.selectSupportList(any(SamObeCourseSupport.class))).thenReturn(List.of(support));
        when(obeService.selectSupportBySupportId(3L)).thenReturn(support);
        when(obeService.insertSupport(any(SamObeCourseSupport.class))).thenReturn(1);
        when(obeService.updateSupport(any(SamObeCourseSupport.class))).thenReturn(1);
        when(obeService.deleteSupportBySupportIds(any())).thenReturn(2);

        try (MockedStatic<PageUtils> pageUtils = mockStatic(PageUtils.class))
        {
            assertEquals(1, controller.supportList(new SamObeCourseSupport()).getRows().size());
        }
        assertSame(support, controller.supportGet(3L).get(AjaxResult.DATA_TAG));
        assertTrue(controller.supportAdd(new SamObeCourseSupportForm()).isSuccess());
        assertTrue(controller.supportEdit(new SamObeCourseSupportForm()).isSuccess());
        assertTrue(controller.supportRemove(new Long[] { 3L }).isSuccess());
        verify(obeService).deleteSupportBySupportIds(new Long[] { 3L });
    }

    @Test
    @DisplayName("达成度计算与看板：学生/群体/看板端点委托并返回结果")
    void calculateAndDashboardEndpoints()
    {
        List<com.yu.sam.domain.dto.ObeAttainmentVo> student = List.of(new com.yu.sam.domain.dto.ObeAttainmentVo());
        List<com.yu.sam.domain.dto.ObeAttainmentVo> cohort = List.of(new com.yu.sam.domain.dto.ObeAttainmentVo());
        Map<String, Object> dash = Map.of("totalRequirements", 5);
        when(obeService.calculateByStudent(1L, 2L)).thenReturn(student);
        when(obeService.calculateCohort(1L, 3L)).thenReturn(cohort);
        when(obeService.dashboard(1L, null)).thenReturn(dash);

        assertSame(student, controller.calculateByStudent(1L, 2L).get(AjaxResult.DATA_TAG));
        assertSame(cohort, controller.calculateCohort(1L, 3L).get(AjaxResult.DATA_TAG));
        assertSame(dash, controller.dashboard(1L, null).get(AjaxResult.DATA_TAG));
    }
}
