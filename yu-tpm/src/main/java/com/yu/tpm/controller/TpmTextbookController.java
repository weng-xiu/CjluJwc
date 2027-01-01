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
import org.springframework.web.multipart.MultipartFile;
import com.yu.common.annotation.Log;
import com.yu.common.core.controller.BaseController;
import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.core.page.TableDataInfo;
import com.yu.common.enums.BusinessType;
import com.yu.tpm.controller.dto.TpmTextbookForm;
import com.yu.tpm.domain.TpmTextbook;
import com.yu.tpm.service.impl.TpmTextbookServiceImpl;
import com.yu.common.utils.poi.ExcelUtil;

/**
 * 教材目录Controller（F9 首期）。
 */
@RestController
@RequestMapping("/tpm/textbook")
public class TpmTextbookController extends BaseController
{
    @Autowired
    private TpmTextbookServiceImpl tpmTextbookService;

    @PreAuthorize("@ss.hasPermi('tpm:textbook:list')")
    @GetMapping("/list")
    public TableDataInfo list(TpmTextbook tpmTextbook)
    {
        startPage();
        List<TpmTextbook> list = tpmTextbookService.selectTpmTextbookList(tpmTextbook);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('tpm:textbook:export')")
    @Log(title = "教材目录", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, TpmTextbook tpmTextbook)
    {
        List<TpmTextbook> list = tpmTextbookService.selectTpmTextbookList(tpmTextbook);
        ExcelUtil<TpmTextbook> util = new ExcelUtil<>(TpmTextbook.class);
        util.exportExcel(response, list, "教材目录数据");
    }

    @PreAuthorize("@ss.hasPermi('tpm:textbook:query')")
    @GetMapping("/{textbookId}")
    public AjaxResult getInfo(@PathVariable("textbookId") Long textbookId)
    {
        return success(tpmTextbookService.selectTpmTextbookByTextbookId(textbookId));
    }

    @PreAuthorize("@ss.hasPermi('tpm:textbook:add')")
    @Log(title = "教材目录", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody TpmTextbookForm form)
    {
        TpmTextbook textbook = new TpmTextbook();
        BeanUtils.copyProperties(form, textbook);
        return toAjax(tpmTextbookService.insertTpmTextbook(textbook));
    }

    @PreAuthorize("@ss.hasPermi('tpm:textbook:edit')")
    @Log(title = "教材目录", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody TpmTextbookForm form)
    {
        TpmTextbook textbook = new TpmTextbook();
        BeanUtils.copyProperties(form, textbook);
        return toAjax(tpmTextbookService.updateTpmTextbook(textbook));
    }

    @PreAuthorize("@ss.hasPermi('tpm:textbook:remove')")
    @Log(title = "教材目录", businessType = BusinessType.DELETE)
    @DeleteMapping("/{textbookIds}")
    public AjaxResult remove(@PathVariable Long[] textbookIds)
    {
        return toAjax(tpmTextbookService.deleteTpmTextbookByTextbookIds(textbookIds));
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/importTemplate")
    public void importTemplate(HttpServletResponse response)
    {
        ExcelUtil<TpmTextbook> util = new ExcelUtil<>(TpmTextbook.class);
        util.importTemplateExcel(response, "教材数据");
    }

    @PreAuthorize("@ss.hasPermi('tpm:textbook:import')")
    @Log(title = "教材目录", businessType = BusinessType.IMPORT)
    @PostMapping("/importData")
    public AjaxResult importData(MultipartFile file, boolean updateSupport) throws Exception
    {
        ExcelUtil<TpmTextbook> util = new ExcelUtil<>(TpmTextbook.class);
        List<TpmTextbook> textbookList = util.importExcel(file.getInputStream());
        String message = tpmTextbookService.importTextbook(textbookList, getUsername(), updateSupport);
        return success(message);
    }
}
