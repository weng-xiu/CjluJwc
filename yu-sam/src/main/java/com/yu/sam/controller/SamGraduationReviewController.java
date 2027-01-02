package com.yu.sam.controller;

import java.util.List;
import java.util.Map;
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
import com.yu.sam.domain.SamGraduationReview;
import com.yu.sam.controller.dto.SamGraduationReviewForm;
import com.yu.sam.service.impl.SamGraduationReviewServiceImpl;
import com.yu.common.utils.poi.ExcelUtil;
import com.yu.common.core.page.TableDataInfo;

@RestController
@RequestMapping("/sam/graduationReview")
public class SamGraduationReviewController extends BaseController
{
    @Autowired
    private SamGraduationReviewServiceImpl samGraduationReviewService;

    @PreAuthorize("@ss.hasPermi('sam:graduationReview:list')")
    @GetMapping("/list")
    public TableDataInfo list(SamGraduationReview samGraduationReview) { startPage(); List<SamGraduationReview> list = samGraduationReviewService.selectSamGraduationReviewList(samGraduationReview); return getDataTable(list); }

    @PreAuthorize("@ss.hasPermi('sam:graduationReview:export')")
    @Log(title = "毕业审核", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, SamGraduationReview samGraduationReview) { List<SamGraduationReview> list = samGraduationReviewService.selectSamGraduationReviewList(samGraduationReview); ExcelUtil<SamGraduationReview> util = new ExcelUtil<SamGraduationReview>(SamGraduationReview.class); util.exportExcel(response, list, "毕业审核数据"); }

    @PreAuthorize("@ss.hasPermi('sam:graduationReview:query')")
    @GetMapping(value = "/{reviewId}")
    public AjaxResult getInfo(@PathVariable("reviewId") Long reviewId) { return success(samGraduationReviewService.selectSamGraduationReviewByReviewId(reviewId)); }

    @PreAuthorize("@ss.hasPermi('sam:graduationReview:add')")
    @Log(title = "毕业审核", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody SamGraduationReviewForm form)
    {
        SamGraduationReview samGraduationReview = new SamGraduationReview();
        BeanUtils.copyProperties(form, samGraduationReview);
        return toAjax(samGraduationReviewService.insertSamGraduationReview(samGraduationReview));
    }

    @PreAuthorize("@ss.hasPermi('sam:graduationReview:edit')")
    @Log(title = "毕业审核", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody SamGraduationReviewForm form)
    {
        SamGraduationReview samGraduationReview = new SamGraduationReview();
        BeanUtils.copyProperties(form, samGraduationReview);
        return toAjax(samGraduationReviewService.updateSamGraduationReview(samGraduationReview));
    }

    @PreAuthorize("@ss.hasPermi('sam:graduationReview:remove')")
    @Log(title = "毕业审核", businessType = BusinessType.DELETE)
    @DeleteMapping("/{reviewIds}")
    public AjaxResult remove(@PathVariable Long[] reviewIds) { return toAjax(samGraduationReviewService.deleteSamGraduationReviewByReviewIds(reviewIds)); }

    /** S1：单人自动审核 */
    @PreAuthorize("@ss.hasPermi('sam:graduationReview:audit')")
    @Log(title = "毕业自动审核", businessType = BusinessType.INSERT)
    @PostMapping("/autoReview/{studentId}")
    public AjaxResult autoReview(@PathVariable("studentId") Long studentId) {
        return success(samGraduationReviewService.autoReview(studentId));
    }

    /** F2：按方案版本快照审核（应修口径取指定历史版本定格内容） */
    @PreAuthorize("@ss.hasPermi('sam:graduationReview:audit')")
    @Log(title = "毕业按版审核", businessType = BusinessType.INSERT)
    @PostMapping("/autoReview/{studentId}/version/{snapshotId}")
    public AjaxResult autoReviewByVersion(@PathVariable("studentId") Long studentId,
                                          @PathVariable("snapshotId") Long snapshotId) {
        return success(samGraduationReviewService.autoReviewBySnapshot(studentId, snapshotId));
    }

    /** F2：按版复核联动—返回学生所属方案的历史版本快照清单（供前端选择） */
    @PreAuthorize("@ss.hasPermi('sam:graduationReview:query')")
    @GetMapping("/planSnapshots/{studentId}")
    public AjaxResult planSnapshots(@PathVariable("studentId") Long studentId) {
        return success(samGraduationReviewService.planSnapshotsForStudent(studentId));
    }

    /** S1：批量自动审核（传 studentIds） */
    @PreAuthorize("@ss.hasPermi('sam:graduationReview:audit')")
    @Log(title = "毕业批量审核", businessType = BusinessType.INSERT)
    @PostMapping("/batchReview")
    public AjaxResult batchReview(@Validated @RequestBody List<Long> studentIds) {
        Map<String, Object> result = samGraduationReviewService.batchAutoReview(studentIds);
        return success(result);
    }
}
