package com.yu.tpm.controller;

import java.util.ArrayList;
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
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.yu.common.annotation.Log;
import com.yu.common.core.controller.BaseController;
import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.enums.BusinessType;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.tpm.controller.dto.TpmCourseLibraryForm;
import com.yu.tpm.controller.dto.TpmCreditStructureForm;
import com.yu.tpm.controller.dto.TpmPlanSaveForm;
import com.yu.tpm.controller.dto.TpmTrainingPlanForm;
import com.yu.tpm.domain.TpmTrainingPlan;
import com.yu.tpm.domain.TpmCourseLibrary;
import com.yu.tpm.domain.TpmCreditStructure;
import com.yu.tpm.domain.TpmPlanSnapshot;
import com.yu.tpm.domain.dto.PlanImportRow;
import com.yu.tpm.service.impl.TpmTrainingPlanServiceImpl;
import com.yu.tpm.service.impl.TpmPlanSnapshotServiceImpl;
import com.yu.common.utils.poi.ExcelUtil;
import com.yu.common.core.page.TableDataInfo;

/**
 * 培养方案Controller
 *
 * @author ruoyi
 * @date 2026-05-09
 */
@RestController
@RequestMapping("/tpm/plan")
public class TpmTrainingPlanController extends BaseController
{
    @Autowired
    private TpmTrainingPlanServiceImpl tpmTrainingPlanService;

    @Autowired
    private TpmPlanSnapshotServiceImpl tpmPlanSnapshotService;

    @PreAuthorize("@ss.hasPermi('tpm:plan:list')")
    @GetMapping("/list")
    public TableDataInfo list(TpmTrainingPlan tpmTrainingPlan)
    {
        startPage();
        List<TpmTrainingPlan> list = tpmTrainingPlanService.selectTpmTrainingPlanList(tpmTrainingPlan);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('tpm:plan:export')")
    @Log(title = "培养方案", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, TpmTrainingPlan tpmTrainingPlan)
    {
        List<TpmTrainingPlan> list = tpmTrainingPlanService.selectTpmTrainingPlanList(tpmTrainingPlan);
        ExcelUtil<TpmTrainingPlan> util = new ExcelUtil<TpmTrainingPlan>(TpmTrainingPlan.class);
        util.exportExcel(response, list, "培养方案数据");
    }

    @PreAuthorize("@ss.hasPermi('tpm:plan:query')")
    @GetMapping(value = "/{planId}")
    public AjaxResult getInfo(@PathVariable("planId") Long planId)
    {
        return success(tpmTrainingPlanService.selectTpmTrainingPlanByPlanId(planId));
    }

    @PreAuthorize("@ss.hasPermi('tpm:plan:add')")
    @Log(title = "培养方案", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody TpmTrainingPlanForm form)
    {
        TpmTrainingPlan tpmTrainingPlan = new TpmTrainingPlan();
        BeanUtils.copyProperties(form, tpmTrainingPlan);
        return toAjax(tpmTrainingPlanService.insertTpmTrainingPlan(tpmTrainingPlan));
    }

    @PreAuthorize("@ss.hasPermi('tpm:plan:edit')")
    @Log(title = "培养方案", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody TpmTrainingPlanForm form)
    {
        TpmTrainingPlan tpmTrainingPlan = new TpmTrainingPlan();
        BeanUtils.copyProperties(form, tpmTrainingPlan);
        return toAjax(tpmTrainingPlanService.updateTpmTrainingPlan(tpmTrainingPlan));
    }

    @PreAuthorize("@ss.hasPermi('tpm:plan:remove')")
    @Log(title = "培养方案", businessType = BusinessType.DELETE)
    @DeleteMapping("/{planIds}")
    public AjaxResult remove(@PathVariable Long[] planIds)
    {
        return toAjax(tpmTrainingPlanService.deleteTpmTrainingPlanByPlanIds(planIds));
    }

    @PreAuthorize("@ss.hasPermi('tpm:plan:edit')")
    @Log(title = "培养方案", businessType = BusinessType.UPDATE)
    @PutMapping("/publish/{planId}")
    public AjaxResult publish(@PathVariable Long planId)
    {
        return toAjax(tpmTrainingPlanService.publishTrainingPlan(planId));
    }

    @PreAuthorize("@ss.hasPermi('tpm:plan:edit')")
    @Log(title = "培养方案", businessType = BusinessType.UPDATE)
    @PutMapping("/deprecate/{planId}")
    public AjaxResult deprecate(@PathVariable Long planId)
    {
        return toAjax(tpmTrainingPlanService.deprecateTrainingPlan(planId));
    }

    /** T3：复制培养方案为新草稿版本（含课程与学分结构子表） */
    @PreAuthorize("@ss.hasPermi('tpm:plan:add')")
    @Log(title = "培养方案", businessType = BusinessType.INSERT)
    @PostMapping("/copy/{planId}")
    public AjaxResult copy(@PathVariable Long planId)
    {
        Long newPlanId = tpmTrainingPlanService.copyTrainingPlan(planId);
        AjaxResult result = success("复制成功，已生成新草稿版本");
        result.put("planId", newPlanId);
        return result;
    }

    @PreAuthorize("@ss.hasAnyPermi('tpm:plan:add,tpm:plan:edit')")
    @Log(title = "培养方案", businessType = BusinessType.UPDATE)
    @PostMapping("/saveWithChildren")
    public AjaxResult saveWithChildren(@Validated @RequestBody TpmPlanSaveForm form)
    {
        TpmTrainingPlan plan = new TpmTrainingPlan();
        BeanUtils.copyProperties(form.getPlan(), plan);
        List<TpmCourseLibrary> courseList = null;
        if (form.getCourseList() != null)
        {
            courseList = new ArrayList<>(form.getCourseList().size());
            for (TpmCourseLibraryForm courseForm : form.getCourseList())
            {
                TpmCourseLibrary course = new TpmCourseLibrary();
                BeanUtils.copyProperties(courseForm, course);
                courseList.add(course);
            }
        }
        List<TpmCreditStructure> creditList = null;
        if (form.getCreditList() != null)
        {
            creditList = new ArrayList<>(form.getCreditList().size());
            for (TpmCreditStructureForm creditForm : form.getCreditList())
            {
                TpmCreditStructure credit = new TpmCreditStructure();
                BeanUtils.copyProperties(creditForm, credit);
                creditList.add(credit);
            }
        }
        String username = SecurityUtils.getUsername();
        if (plan.getPlanId() == null)
        {
            plan.setCreateBy(username);
        }
        else
        {
            plan.setUpdateBy(username);
        }
        if (courseList != null)
        {
            for (TpmCourseLibrary course : courseList)
            {
                if (course.getCourseId() == null)
                {
                    course.setCreateBy(username);
                }
                else
                {
                    course.setUpdateBy(username);
                }
            }
        }
        if (creditList != null)
        {
            for (TpmCreditStructure credit : creditList)
            {
                if (credit.getStructId() == null)
                {
                    credit.setCreateBy(username);
                }
                else
                {
                    credit.setUpdateBy(username);
                }
            }
        }
        return toAjax(tpmTrainingPlanService.savePlanWithChildren(plan, courseList, creditList));
    }

    /**
     * P7：培养方案导入模板
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/importTemplate")
    public void importTemplate(HttpServletResponse response)
    {
        ExcelUtil<PlanImportRow> util = new ExcelUtil<PlanImportRow>(PlanImportRow.class);
        util.importTemplateExcel(response, "方案数据");
    }

    /**
     * P7：培养方案导入（逐行校验报告，业务键=专业编码+方案年份+学历层次）
     */
    @PreAuthorize("@ss.hasPermi('tpm:plan:import')")
    @Log(title = "培养方案", businessType = BusinessType.IMPORT)
    @PostMapping("/importData")
    public AjaxResult importData(MultipartFile file, boolean updateSupport) throws Exception
    {
        ExcelUtil<PlanImportRow> util = new ExcelUtil<PlanImportRow>(PlanImportRow.class);
        List<PlanImportRow> rows = util.importExcel(file.getInputStream());
        String message = tpmTrainingPlanService.importPlan(rows, getUsername(), updateSupport);
        return success(message);
    }

    /**
     * F2：查询某培养方案的全部历史版本快照（最新版本在前）。
     */
    @PreAuthorize("@ss.hasPermi('tpm:plan:query')")
    @GetMapping("/snapshots/{planId}")
    public AjaxResult snapshots(@PathVariable("planId") Long planId)
    {
        List<TpmPlanSnapshot> list = tpmPlanSnapshotService.selectSnapshotsByPlanId(planId);
        return success(list);
    }

    /**
     * F2：按快照ID查看版本快照详情（含学分结构/课程清单定格 JSON）。
     */
    @PreAuthorize("@ss.hasPermi('tpm:plan:query')")
    @GetMapping(value = "/snapshot/{snapshotId}")
    public AjaxResult snapshotDetail(@PathVariable("snapshotId") Long snapshotId)
    {
        return success(tpmPlanSnapshotService.selectSnapshotBySnapshotId(snapshotId));
    }
}
