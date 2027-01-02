package com.yu.portal.controller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;
import com.yu.common.annotation.Log;
import com.yu.common.annotation.RateLimiter;
import com.yu.common.core.controller.BaseController;
import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.core.page.TableDataInfo;
import com.yu.common.enums.BusinessType;
import com.yu.common.enums.LimitType;
import com.yu.common.security.PortalDataScope;
import com.yu.common.utils.poi.ExcelUtil;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.portal.controller.dto.PortalGradeEntryForm;
import com.yu.portal.controller.dto.PortalGradeSubmitForm;
import com.yu.aem.domain.AemGradeRecord;
import com.yu.aem.domain.AemGradeStatistics;
import com.yu.aem.facade.AemPortalFacade;
import com.yu.tpm.domain.TpmCourseOffering;
import com.yu.tpm.domain.TpmSelectionEnrollment;
import com.yu.tpm.facade.TpmPortalFacade;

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

    @Autowired
    private TpmPortalFacade tpmPortalFacade;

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

    /**
     * 教师端：单条录入下拉数据（本人教学班 + 该教学班选课学生）。
     *
     * <p>aem_grade_record 的 student_id/course_id/semester_id 均为必填，而单条录入弹窗原先只有
     * 课程名/学生名两个自由文本，提交时拿不到 ID。此端点把「教学班 → 学生」的两级选项供给弹窗：
     * 不传 offeringId 只回教学班列表，传了再附该班选课成功（result_status=1）的学生名单。
     * 教学班按登录教师收敛（管理员放行全部），避免越权看到他人课堂。</p>
     */
    @PreAuthorize("@ss.hasPermi('portal:gradeEntry:list') and @ss.hasAnyRoles('admin,teacher')")
    @GetMapping("/entryOptions")
    public AjaxResult entryOptions(@RequestParam(value = "semesterId", required = false) Long semesterId,
                                   @RequestParam(value = "offeringId", required = false) Long offeringId)
    {
        Map<String, Object> result = new LinkedHashMap<>();
        TpmCourseOffering offeringQuery = new TpmCourseOffering();
        offeringQuery.setSemesterId(semesterId);
        offeringQuery.setStatus("0");
        if (!SecurityUtils.isAdmin(getUserId()))
        {
            offeringQuery.setTeacherId(getUserId());
        }
        List<Map<String, Object>> offerings = new ArrayList<>();
        for (TpmCourseOffering offering : tpmPortalFacade.selectTpmCourseOfferingList(offeringQuery))
        {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("offeringId", offering.getOfferingId());
            item.put("courseId", offering.getCourseId());
            item.put("courseName", offering.getCourseName());
            item.put("courseCode", offering.getCourseCode());
            item.put("semesterId", offering.getSemesterId());
            item.put("semesterName", offering.getSemesterName());
            offerings.add(item);
        }
        result.put("offerings", offerings);

        List<Map<String, Object>> students = new ArrayList<>();
        if (offeringId != null)
        {
            TpmSelectionEnrollment enrollmentQuery = new TpmSelectionEnrollment();
            enrollmentQuery.setCourseOfferingId(offeringId);
            enrollmentQuery.setResultStatus("1");
            for (TpmSelectionEnrollment enrollment : tpmPortalFacade.selectTpmSelectionEnrollmentList(enrollmentQuery))
            {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("studentId", enrollment.getStudentId());
                item.put("studentNo", enrollment.getStudentCode());
                item.put("studentName", enrollment.getStudentName());
                students.add(item);
            }
        }
        result.put("students", students);
        return success(result);
    }

    /** 教师端：录入成绩 */
    @PreAuthorize("@ss.hasPermi('portal:gradeEntry:add') and @ss.hasAnyRoles('admin,teacher')")
    // V4.0 §7.3/A1：成绩录入写接口限流（IP 维度 120 次/分，容纳录入矩阵逐格保存）
    @RateLimiter(time = 60, count = 120, limitType = LimitType.IP)
    @Log(title = "成绩录入", businessType = BusinessType.INSERT)
    @PostMapping("/entry")
    public AjaxResult entry(@Validated @RequestBody PortalGradeEntryForm form)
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
    public AjaxResult editEntry(@Validated @RequestBody PortalGradeEntryForm form)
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
    public AjaxResult submit(@Validated @RequestBody PortalGradeSubmitForm form)
    {
        AemGradeRecord record = new AemGradeRecord();
        record.setGradeId(form.getRecordId());
        record.setRegularScore(form.getRegularScore());
        record.setExamScore(form.getFinalScore());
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
