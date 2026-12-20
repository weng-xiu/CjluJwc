package com.yu.aem.controller;

import java.util.List;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;
import com.yu.common.annotation.Log;
import com.yu.common.core.controller.BaseController;
import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.enums.BusinessType;
import com.yu.aem.domain.AemExamPlan;
import com.yu.aem.controller.dto.AemExamPlanForm;
import com.yu.aem.service.impl.AemExamPlanServiceImpl;
import com.yu.aem.service.impl.AemExamSeatServiceImpl;
import com.yu.aem.service.impl.AemExamInvigilationServiceImpl;
import com.yu.common.utils.poi.ExcelUtil;
import com.yu.common.core.page.TableDataInfo;

/**
 * 考试安排Controller
 * 
 * @author ruoyi
 * @date 2026-05-11
 */
@RestController
@RequestMapping("/aem/examPlan")
public class AemExamPlanController extends BaseController
{
    @Autowired
    private AemExamPlanServiceImpl aemExamPlanService;

    @Autowired
    private AemExamSeatServiceImpl aemExamSeatService;

    @Autowired
    private AemExamInvigilationServiceImpl aemExamInvigilationService;

    @PreAuthorize("@ss.hasPermi('aem:examPlan:list')")
    @GetMapping("/list")
    public TableDataInfo list(AemExamPlan aemExamPlan)
    {
        startPage();
        List<AemExamPlan> list = aemExamPlanService.selectAemExamPlanList(aemExamPlan);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('aem:examPlan:export')")
    @Log(title = "考试安排", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, AemExamPlan aemExamPlan)
    {
        List<AemExamPlan> list = aemExamPlanService.selectAemExamPlanList(aemExamPlan);
        ExcelUtil<AemExamPlan> util = new ExcelUtil<AemExamPlan>(AemExamPlan.class);
        util.exportExcel(response, list, "考试安排数据");
    }

    @PreAuthorize("@ss.hasPermi('aem:examPlan:query')")
    @GetMapping(value = "/{examId}")
    public AjaxResult getInfo(@PathVariable("examId") Long examId)
    {
        return success(aemExamPlanService.selectAemExamPlanByExamId(examId));
    }

    /**
     * 查询考试安排明细（含座位、监考子表），用于主子表联动展开
     */
    @PreAuthorize("@ss.hasPermi('aem:examPlan:query')")
    @GetMapping(value = "/detail/{examId}")
    public AjaxResult getDetail(@PathVariable("examId") Long examId)
    {
        return success(aemExamPlanService.selectAemExamPlanDetail(examId));
    }

    @PreAuthorize("@ss.hasPermi('aem:examPlan:add')")
    @Log(title = "考试安排", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody AemExamPlanForm form)
    {
        AemExamPlan aemExamPlan = new AemExamPlan();
        BeanUtils.copyProperties(form, aemExamPlan);
        return toAjax(aemExamPlanService.insertAemExamPlan(aemExamPlan));
    }

    @PreAuthorize("@ss.hasPermi('aem:examPlan:edit')")
    @Log(title = "考试安排", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody AemExamPlanForm form)
    {
        AemExamPlan aemExamPlan = new AemExamPlan();
        BeanUtils.copyProperties(form, aemExamPlan);
        return toAjax(aemExamPlanService.updateAemExamPlan(aemExamPlan));
    }

    @PreAuthorize("@ss.hasPermi('aem:examPlan:remove')")
    @Log(title = "考试安排", businessType = BusinessType.DELETE)
    @DeleteMapping("/{examIds}")
    public AjaxResult remove(@PathVariable Long[] examIds)
    {
        return toAjax(aemExamPlanService.deleteAemExamPlanByExamIds(examIds));
    }

    /**
     * 自动编排座位
     */
    @PreAuthorize("@ss.hasPermi('aem:examSeat:edit')")
    @Log(title = "考试安排-自动排座", businessType = BusinessType.OTHER)
    @PostMapping("/autoArrangeSeat/{examId}")
    public AjaxResult autoArrangeSeat(@PathVariable Long examId,
                                      @org.springframework.web.bind.annotation.RequestParam(required = false) Long classroomId)
    {
        return success(aemExamSeatService.autoArrangeSeats(examId, classroomId));
    }

    /**
     * 自动派发监考
     */
    @PreAuthorize("@ss.hasPermi('aem:invigilation:edit')")
    @Log(title = "考试安排-自动派监考", businessType = BusinessType.OTHER)
    @PostMapping("/autoDispatch/{examId}")
    public AjaxResult autoDispatch(@PathVariable Long examId)
    {
        return success(aemExamInvigilationService.autoDispatchInvigilators(examId));
    }

    /**
     * A1：考试自动编排（多教室拆分+冲突规避）
     */
    @PreAuthorize("@ss.hasPermi('aem:examPlan:arrange')")
    @Log(title = "考试安排-自动编排", businessType = BusinessType.OTHER)
    @PostMapping("/autoArrange/{examId}")
    public AjaxResult autoArrange(@PathVariable Long examId)
    {
        return success(aemExamPlanService.autoArrangeExam(examId));
    }

    /**
     * A2：考试冲突检测
     */
    @PreAuthorize("@ss.hasPermi('aem:examPlan:list')")
    @GetMapping("/detectConflicts")
    public AjaxResult detectConflicts(@org.springframework.web.bind.annotation.RequestParam Long semesterId)
    {
        return success(aemExamPlanService.detectExamConflicts(semesterId));
    }
}
