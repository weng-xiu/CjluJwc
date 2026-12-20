package com.yu.portal.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.yu.common.annotation.Log;
import com.yu.common.annotation.RateLimiter;
import com.yu.common.core.controller.BaseController;
import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.core.page.TableDataInfo;
import com.yu.common.enums.BusinessType;
import com.yu.common.enums.LimitType;
import com.yu.common.security.PortalDataScope;
import com.yu.common.utils.poi.ExcelUtil;
import com.yu.portal.controller.dto.PortalGradeEntryForm;
import com.yu.aem.domain.AemGradeRecord;
import com.yu.aem.domain.AemGradeStatistics;
import com.yu.aem.facade.AemPortalFacade;

/**
 * 成绩查询与录入门户Controller
 *
 * @author ruoyi
 * @date 2026-05-20
 */
@RestController
@RequestMapping("/portal/grade")
public class PortalGradeController extends BaseController
{
    @Autowired
    private AemPortalFacade aemGradeRecordService;

    @Autowired
    private AemPortalFacade aemGradeStatisticsService;

    /** 学生端：成绩查询（强制只查本人，避开部门数据范围 SQL 报错） */
    @PreAuthorize("@ss.hasPermi('portal:grade:list')")
    @GetMapping("/list")
    public TableDataInfo list(AemGradeRecord aemGradeRecord)
    {
        PortalDataScope.restrictToSelf(aemGradeRecord, AemGradeRecord::setStudentId);
        startPage();
        List<AemGradeRecord> list = aemGradeRecordService.selectAemGradeRecordListForPortal(aemGradeRecord);
        return getDataTable(list);
    }

    /** 学生端：成绩导出 */
    @PreAuthorize("@ss.hasPermi('portal:grade:export')")
    @Log(title = "个人成绩", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, AemGradeRecord aemGradeRecord)
    {
        // 集中收敛：强制仅导出本人成绩，规避此前未限定归属导致的越权导出
        PortalDataScope.restrictToSelf(aemGradeRecord, AemGradeRecord::setStudentId);
        List<AemGradeRecord> list = aemGradeRecordService.selectAemGradeRecordListForPortal(aemGradeRecord);
        ExcelUtil<AemGradeRecord> util = new ExcelUtil<AemGradeRecord>(AemGradeRecord.class);
        util.exportExcel(response, list, "个人成绩数据");
    }

    /** 教师端：成绩录入查询（教学班成绩列表） */
    @PreAuthorize("@ss.hasPermi('portal:gradeEntry:list') and @ss.hasAnyRoles('admin,teacher')")
    @GetMapping("/entryList")
    public TableDataInfo entryList(AemGradeRecord aemGradeRecord)
    {
        startPage();
        List<AemGradeRecord> list = aemGradeRecordService.selectAemGradeRecordList(aemGradeRecord);
        return getDataTable(list);
    }

    /** 教师端：录入成绩 */
    @PreAuthorize("@ss.hasPermi('portal:gradeEntry:add') and @ss.hasAnyRoles('admin,teacher')")
    // V4.0 §7.3/A1：成绩录入写接口限流（IP 维度 120 次/分，容纳录入矩阵逐格保存）
    @RateLimiter(time = 60, count = 120, limitType = LimitType.IP)
    @Log(title = "成绩录入", businessType = BusinessType.INSERT)
    @PostMapping("/entry")
    public AjaxResult entry(@RequestBody PortalGradeEntryForm form)
    {
        AemGradeRecord aemGradeRecord = new AemGradeRecord();
        BeanUtils.copyProperties(form, aemGradeRecord);
        return toAjax(aemGradeRecordService.insertAemGradeRecord(aemGradeRecord));
    }

    /** 教师端：修改成绩 */
    @PreAuthorize("@ss.hasPermi('portal:gradeEntry:edit') and @ss.hasAnyRoles('admin,teacher')")
    @RateLimiter(time = 60, count = 120, limitType = LimitType.IP)
    @Log(title = "成绩修改", businessType = BusinessType.UPDATE)
    @PutMapping("/entry")
    public AjaxResult editEntry(@RequestBody PortalGradeEntryForm form)
    {
        AemGradeRecord aemGradeRecord = new AemGradeRecord();
        BeanUtils.copyProperties(form, aemGradeRecord);
        return toAjax(aemGradeRecordService.updateAemGradeRecord(aemGradeRecord));
    }

    /** 教师端：暂存/提交成绩（含平时成绩和期末成绩） */
    @PreAuthorize("@ss.hasPermi('portal:gradeEntry:add') and @ss.hasAnyRoles('admin,teacher')")
    @RateLimiter(time = 60, count = 60, limitType = LimitType.IP)
    @Log(title = "成绩提交", businessType = BusinessType.INSERT)
    @PostMapping("/submit")
    public AjaxResult submit(@RequestBody Map<String, Object> params)
    {
        AemGradeRecord record = new AemGradeRecord();
        Object recordId = params.get("recordId");
        if (recordId != null) {
            record.setGradeId(Long.valueOf(recordId.toString()));
        }
        Object regularScore = params.get("regularScore");
        if (regularScore != null) {
            record.setRegularScore(Double.valueOf(regularScore.toString()));
        }
        Object finalScore = params.get("finalScore");
        if (finalScore != null) {
            record.setExamScore(Double.valueOf(finalScore.toString()));
        }
        return toAjax(aemGradeRecordService.updateAemGradeRecord(record));
    }

    /** 学生端：成绩统计分析 */
    /** 学生端：成绩统计（按本人成绩实时汇总 GPA/学分/均分） */
    @PreAuthorize("@ss.hasPermi('portal:grade:list')")
    @GetMapping("/statistics")
    public AjaxResult statistics()
    {
        AemGradeRecord query = new AemGradeRecord();
        query.setStudentId(getUserId());
        List<AemGradeRecord> list = aemGradeRecordService.selectAemGradeRecordListForPortal(query);
        double totalCredit = 0;
        double gpaWeightSum = 0;
        double scoreSum = 0;
        int scoreCount = 0;
        for (AemGradeRecord r : list)
        {
            Double credit = r.getCredit() != null ? r.getCredit() : 0;
            if (r.getGradePoint() != null && credit > 0)
            {
                gpaWeightSum += r.getGradePoint() * credit;
                totalCredit += credit;
            }
            if (r.getTotalScore() != null)
            {
                scoreSum += r.getTotalScore();
                scoreCount++;
            }
        }
        Map<String, Object> result = new HashMap<>();
        result.put("avgGpa", totalCredit > 0 ? Math.round(gpaWeightSum / totalCredit * 100) / 100.0 : null);
        result.put("totalCredit", totalCredit);
        result.put("courseCount", list.size());
        result.put("avgScore", scoreCount > 0 ? Math.round(scoreSum / scoreCount * 10) / 10.0 : null);
        return success(result);
    }
}
