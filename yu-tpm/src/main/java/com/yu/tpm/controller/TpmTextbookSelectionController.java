package com.yu.tpm.controller;

import java.util.List;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.yu.common.annotation.Log;
import com.yu.common.core.controller.BaseController;
import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.core.page.TableDataInfo;
import com.yu.common.enums.BusinessType;
import com.yu.common.utils.poi.ExcelUtil;
import com.yu.tpm.controller.dto.TpmTextbookSelectionAuditForm;
import com.yu.tpm.controller.dto.TpmTextbookSelectionForm;
import com.yu.tpm.domain.TpmTextbookSelection;
import com.yu.tpm.service.impl.TpmTextbookSelectionServiceImpl;

/**
 * 课程教材选用与审批Controller（F9 首期）。
 */
@RestController
@RequestMapping("/tpm/textbookSelection")
public class TpmTextbookSelectionController extends BaseController
{
    @Autowired
    private TpmTextbookSelectionServiceImpl tpmTextbookSelectionService;

    @PreAuthorize("@ss.hasPermi('tpm:textbookSelection:list')")
    @GetMapping("/list")
    public TableDataInfo list(TpmTextbookSelection tpmTextbookSelection)
    {
        startPage();
        List<TpmTextbookSelection> list = tpmTextbookSelectionService.selectTpmTextbookSelectionList(tpmTextbookSelection);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('tpm:textbookSelection:export')")
    @Log(title = "课程教材选用", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, TpmTextbookSelection tpmTextbookSelection)
    {
        List<TpmTextbookSelection> list = tpmTextbookSelectionService.selectTpmTextbookSelectionList(tpmTextbookSelection);
        ExcelUtil<TpmTextbookSelection> util = new ExcelUtil<>(TpmTextbookSelection.class);
        util.exportExcel(response, list, "教材选用数据");
    }

    @PreAuthorize("@ss.hasPermi('tpm:textbookSelection:query')")
    @GetMapping("/{selectionId}")
    public AjaxResult getInfo(@PathVariable("selectionId") Long selectionId)
    {
        return success(tpmTextbookSelectionService.selectTpmTextbookSelectionBySelectionId(selectionId));
    }

    @PreAuthorize("@ss.hasPermi('tpm:textbookSelection:add')")
    @Log(title = "课程教材选用", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody TpmTextbookSelectionForm form)
    {
        TpmTextbookSelection selection = new TpmTextbookSelection();
        BeanUtils.copyProperties(form, selection);
        return toAjax(tpmTextbookSelectionService.insertTpmTextbookSelection(selection));
    }

    @PreAuthorize("@ss.hasPermi('tpm:textbookSelection:edit')")
    @Log(title = "课程教材选用", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody TpmTextbookSelectionForm form)
    {
        TpmTextbookSelection selection = new TpmTextbookSelection();
        BeanUtils.copyProperties(form, selection);
        return toAjax(tpmTextbookSelectionService.updateTpmTextbookSelection(selection));
    }

    @PreAuthorize("@ss.hasPermi('tpm:textbookSelection:remove')")
    @Log(title = "课程教材选用", businessType = BusinessType.DELETE)
    @DeleteMapping("/{selectionIds}")
    public AjaxResult remove(@PathVariable Long[] selectionIds)
    {
        return toAjax(tpmTextbookSelectionService.deleteTpmTextbookSelectionBySelectionIds(selectionIds));
    }

    @PreAuthorize("@ss.hasPermi('tpm:textbookSelection:submit')")
    @Log(title = "课程教材选用", businessType = BusinessType.UPDATE)
    @PostMapping("/submit/{selectionId}")
    public AjaxResult submit(@PathVariable("selectionId") Long selectionId)
    {
        return toAjax(tpmTextbookSelectionService.submit(selectionId, getUsername()));
    }

    @PreAuthorize("@ss.hasPermi('tpm:textbookSelection:deptAudit')")
    @Log(title = "课程教材选用", businessType = BusinessType.UPDATE)
    @PostMapping("/deptAudit")
    public AjaxResult deptAudit(@Validated @RequestBody TpmTextbookSelectionAuditForm form)
    {
        return toAjax(tpmTextbookSelectionService.deptAudit(form, getUsername()));
    }

    @PreAuthorize("@ss.hasPermi('tpm:textbookSelection:eduAudit')")
    @Log(title = "课程教材选用", businessType = BusinessType.UPDATE)
    @PostMapping("/eduAudit")
    public AjaxResult eduAudit(@Validated @RequestBody TpmTextbookSelectionAuditForm form)
    {
        return toAjax(tpmTextbookSelectionService.eduAudit(form, getUsername()));
    }
}
