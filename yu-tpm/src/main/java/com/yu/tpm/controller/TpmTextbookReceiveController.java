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
import com.yu.tpm.controller.dto.TpmTextbookReceiveForm;
import com.yu.tpm.domain.TpmTextbookReceive;
import com.yu.tpm.service.impl.TpmTextbookReceiveServiceImpl;

/**
 * 教材领用发放台账Controller（F9 首期）。
 */
@RestController
@RequestMapping("/tpm/textbookReceive")
public class TpmTextbookReceiveController extends BaseController
{
    @Autowired
    private TpmTextbookReceiveServiceImpl tpmTextbookReceiveService;

    @PreAuthorize("@ss.hasPermi('tpm:textbookReceive:list')")
    @GetMapping("/list")
    public TableDataInfo list(TpmTextbookReceive tpmTextbookReceive)
    {
        startPage();
        List<TpmTextbookReceive> list = tpmTextbookReceiveService.selectTpmTextbookReceiveList(tpmTextbookReceive);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('tpm:textbookReceive:export')")
    @Log(title = "教材领用发放", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, TpmTextbookReceive tpmTextbookReceive)
    {
        List<TpmTextbookReceive> list = tpmTextbookReceiveService.selectTpmTextbookReceiveList(tpmTextbookReceive);
        ExcelUtil<TpmTextbookReceive> util = new ExcelUtil<>(TpmTextbookReceive.class);
        util.exportExcel(response, list, "教材领用数据");
    }

    @PreAuthorize("@ss.hasPermi('tpm:textbookReceive:query')")
    @GetMapping("/{receiveId}")
    public AjaxResult getInfo(@PathVariable("receiveId") Long receiveId)
    {
        return success(tpmTextbookReceiveService.selectTpmTextbookReceiveByReceiveId(receiveId));
    }

    @PreAuthorize("@ss.hasPermi('tpm:textbookReceive:add')")
    @Log(title = "教材领用发放", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody TpmTextbookReceiveForm form)
    {
        TpmTextbookReceive receive = new TpmTextbookReceive();
        BeanUtils.copyProperties(form, receive);
        return toAjax(tpmTextbookReceiveService.insertTpmTextbookReceive(receive));
    }

    @PreAuthorize("@ss.hasPermi('tpm:textbookReceive:edit')")
    @Log(title = "教材领用发放", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody TpmTextbookReceiveForm form)
    {
        TpmTextbookReceive receive = new TpmTextbookReceive();
        BeanUtils.copyProperties(form, receive);
        return toAjax(tpmTextbookReceiveService.updateTpmTextbookReceive(receive));
    }

    @PreAuthorize("@ss.hasPermi('tpm:textbookReceive:remove')")
    @Log(title = "教材领用发放", businessType = BusinessType.DELETE)
    @DeleteMapping("/{receiveIds}")
    public AjaxResult remove(@PathVariable Long[] receiveIds)
    {
        return toAjax(tpmTextbookReceiveService.deleteTpmTextbookReceiveByReceiveIds(receiveIds));
    }

    @PreAuthorize("@ss.hasPermi('tpm:textbookReceive:revoke')")
    @Log(title = "教材领用发放", businessType = BusinessType.UPDATE)
    @PostMapping("/revoke/{receiveId}")
    public AjaxResult revoke(@PathVariable("receiveId") Long receiveId)
    {
        return toAjax(tpmTextbookReceiveService.revoke(receiveId, getUsername()));
    }
}
