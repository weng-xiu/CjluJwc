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
import com.yu.tpm.controller.dto.TpmTextbookOrderForm;
import com.yu.tpm.domain.TpmTextbookOrder;
import com.yu.tpm.service.impl.TpmTextbookOrderServiceImpl;

/**
 * 班级教材征订汇总Controller（F9 首期）。
 */
@RestController
@RequestMapping("/tpm/textbookOrder")
public class TpmTextbookOrderController extends BaseController
{
    @Autowired
    private TpmTextbookOrderServiceImpl tpmTextbookOrderService;

    @PreAuthorize("@ss.hasPermi('tpm:textbookOrder:list')")
    @GetMapping("/list")
    public TableDataInfo list(TpmTextbookOrder tpmTextbookOrder)
    {
        startPage();
        List<TpmTextbookOrder> list = tpmTextbookOrderService.selectTpmTextbookOrderList(tpmTextbookOrder);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('tpm:textbookOrder:export')")
    @Log(title = "班级教材征订", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, TpmTextbookOrder tpmTextbookOrder)
    {
        List<TpmTextbookOrder> list = tpmTextbookOrderService.selectTpmTextbookOrderList(tpmTextbookOrder);
        ExcelUtil<TpmTextbookOrder> util = new ExcelUtil<>(TpmTextbookOrder.class);
        util.exportExcel(response, list, "教材征订数据");
    }

    @PreAuthorize("@ss.hasPermi('tpm:textbookOrder:query')")
    @GetMapping("/{orderId}")
    public AjaxResult getInfo(@PathVariable("orderId") Long orderId)
    {
        return success(tpmTextbookOrderService.selectTpmTextbookOrderByOrderId(orderId));
    }

    @PreAuthorize("@ss.hasPermi('tpm:textbookOrder:add')")
    @Log(title = "班级教材征订", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody TpmTextbookOrderForm form)
    {
        TpmTextbookOrder order = new TpmTextbookOrder();
        BeanUtils.copyProperties(form, order);
        return toAjax(tpmTextbookOrderService.insertTpmTextbookOrder(order));
    }

    @PreAuthorize("@ss.hasPermi('tpm:textbookOrder:edit')")
    @Log(title = "班级教材征订", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody TpmTextbookOrderForm form)
    {
        TpmTextbookOrder order = new TpmTextbookOrder();
        BeanUtils.copyProperties(form, order);
        return toAjax(tpmTextbookOrderService.updateTpmTextbookOrder(order));
    }

    @PreAuthorize("@ss.hasPermi('tpm:textbookOrder:remove')")
    @Log(title = "班级教材征订", businessType = BusinessType.DELETE)
    @DeleteMapping("/{orderIds}")
    public AjaxResult remove(@PathVariable Long[] orderIds)
    {
        return toAjax(tpmTextbookOrderService.deleteTpmTextbookOrderByOrderIds(orderIds));
    }
}
