package com.yu.tpm.controller;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.yu.common.core.controller.BaseController;
import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.core.page.TableDataInfo;
import com.yu.tpm.service.impl.TpmTextbookStatServiceImpl;

/**
 * 教材统计看板Controller（F9 首期）。
 */
@RestController
@RequestMapping("/tpm/textbookStat")
public class TpmTextbookStatController extends BaseController
{
    @Autowired
    private TpmTextbookStatServiceImpl tpmTextbookStatService;

    /** 汇总指标（可按学期过滤）。 */
    @PreAuthorize("@ss.hasPermi('tpm:textbookStat:list')")
    @GetMapping("/summary")
    public AjaxResult summary(@RequestParam(value = "semesterId", required = false) Long semesterId)
    {
        Map<String, Object> data = tpmTextbookStatService.summary(semesterId);
        return success(data);
    }

    /** 未选用课程清单（可按学期过滤）。 */
    @PreAuthorize("@ss.hasPermi('tpm:textbookStat:list')")
    @GetMapping("/list")
    public TableDataInfo list(@RequestParam(value = "semesterId", required = false) Long semesterId)
    {
        startPage();
        List<Map<String, Object>> list = tpmTextbookStatService.listUnusedCourses(semesterId);
        return getDataTable(list);
    }
}
