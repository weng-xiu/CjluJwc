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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.validation.annotation.Validated;
import com.yu.common.annotation.Log;
import com.yu.common.core.controller.BaseController;
import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.enums.BusinessType;
import com.yu.aem.controller.dto.AemGradeRecordForm;
import com.yu.aem.domain.AemGradeImportResult;
import com.yu.aem.domain.AemGradeRecord;
import com.yu.aem.service.impl.AemGradeRecordServiceImpl;
import com.yu.aem.task.AemGradeImportTaskHandler;
import com.yu.common.exception.ServiceException;
import com.yu.common.office.OfficeTask;
import com.yu.common.office.OfficeTaskService;
import com.yu.common.utils.poi.ExcelUtil;
import com.yu.common.core.page.TableDataInfo;

/**
 * 成绩记录Controller
 * 
 * @author ruoyi
 * @date 2026-05-11
 */
@RestController
@RequestMapping("/aem/gradeRecord")
public class AemGradeRecordController extends BaseController
{
    @Autowired
    private AemGradeRecordServiceImpl aemGradeRecordService;

    @Autowired
    private OfficeTaskService officeTaskService;

    @PreAuthorize("@ss.hasPermi('aem:gradeRecord:list')")
    @GetMapping("/list")
    public TableDataInfo list(AemGradeRecord aemGradeRecord)
    {
        startPage();
        List<AemGradeRecord> list = aemGradeRecordService.selectAemGradeRecordList(aemGradeRecord);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('aem:gradeRecord:export')")
    @Log(title = "成绩记录", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, AemGradeRecord aemGradeRecord)
    {
        List<AemGradeRecord> list = aemGradeRecordService.selectAemGradeRecordList(aemGradeRecord);
        ExcelUtil<AemGradeRecord> util = new ExcelUtil<AemGradeRecord>(AemGradeRecord.class);
        util.exportExcel(response, list, "成绩记录数据");
    }

    @PreAuthorize("@ss.hasPermi('aem:gradeRecord:query')")
    @GetMapping(value = "/{gradeId}")
    public AjaxResult getInfo(@PathVariable("gradeId") Long gradeId)
    {
        return success(aemGradeRecordService.selectAemGradeRecordByGradeId(gradeId));
    }

    /**
     * 查询成绩记录明细（含复核记录子表），用于主子表联动展开
     */
    @PreAuthorize("@ss.hasPermi('aem:gradeRecord:query')")
    @GetMapping(value = "/detail/{gradeId}")
    public AjaxResult getDetail(@PathVariable("gradeId") Long gradeId)
    {
        return success(aemGradeRecordService.selectAemGradeRecordDetail(gradeId));
    }

    @PreAuthorize("@ss.hasPermi('aem:gradeRecord:add')")
    @Log(title = "成绩记录", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody AemGradeRecordForm form)
    {
        AemGradeRecord aemGradeRecord = new AemGradeRecord();
        BeanUtils.copyProperties(form, aemGradeRecord);
        return toAjax(aemGradeRecordService.insertAemGradeRecord(aemGradeRecord));
    }

    @PreAuthorize("@ss.hasPermi('aem:gradeRecord:edit')")
    @Log(title = "成绩记录", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody AemGradeRecordForm form)
    {
        AemGradeRecord aemGradeRecord = new AemGradeRecord();
        BeanUtils.copyProperties(form, aemGradeRecord);
        return toAjax(aemGradeRecordService.updateAemGradeRecord(aemGradeRecord));
    }

    @PreAuthorize("@ss.hasPermi('aem:gradeRecord:remove')")
    @Log(title = "成绩记录", businessType = BusinessType.DELETE)
    @DeleteMapping("/{gradeIds}")
    public AjaxResult remove(@PathVariable Long[] gradeIds)
    {
        return toAjax(aemGradeRecordService.deleteAemGradeRecordByGradeIds(gradeIds));
    }

    /**
     * 批量导入成绩（Excel）
     * @param file          Excel文件
     * @param algorithmCode GPA算法代码（可选，空则使用默认算法）
     */
    @PreAuthorize("@ss.hasPermi('aem:gradeRecord:import')")
    @Log(title = "成绩记录", businessType = BusinessType.IMPORT)
    @PostMapping("/importData")
    public AjaxResult importData(MultipartFile file,
                                 @RequestParam(required = false) String algorithmCode) throws Exception
    {
        ExcelUtil<AemGradeRecord> util = new ExcelUtil<AemGradeRecord>(AemGradeRecord.class);
        List<AemGradeRecord> list = util.importExcel(file.getInputStream());
        AemGradeImportResult result = aemGradeRecordService.importGrade(list, getUsername(), algorithmCode);
        return success(result.summaryMessage());
    }

    /**
     * 异步导入成绩：立即返回 taskId，由通用任务端点查询进度与结果。
     */
    @PreAuthorize("@ss.hasPermi('aem:gradeRecord:import')")
    @Log(title = "成绩记录", businessType = BusinessType.IMPORT)
    @PostMapping("/importDataAsync")
    public AjaxResult importDataAsync(MultipartFile file,
                                      @RequestParam(required = false) String algorithmCode) throws Exception
    {
        if (file == null || file.isEmpty())
        {
            throw new ServiceException("请选择要导入的成绩文件");
        }
        if (file.getSize() > 10L * 1024 * 1024)
        {
            throw new ServiceException("导入文件不能超过 10MB");
        }
        AemGradeImportTaskHandler.Request request = new AemGradeImportTaskHandler.Request();
        request.setAlgorithmCode(algorithmCode);
        OfficeTask task = officeTaskService.submit(AemGradeImportTaskHandler.TYPE,
                AemGradeImportTaskHandler.BIZ_KEY, file.getOriginalFilename(), file.getBytes(), request);
        return AjaxResult.success("成绩导入任务已提交", task);
    }

    /**
     * 下载成绩导入模板
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/importTemplate")
    public void importTemplate(HttpServletResponse response)
    {
        ExcelUtil<AemGradeRecord> util = new ExcelUtil<AemGradeRecord>(AemGradeRecord.class);
        util.importTemplateExcel(response, "成绩数据");
    }

    /**
     * A5：查询成绩录入开放期状态（供前端提示）
     */
    @PreAuthorize("@ss.hasPermi('aem:gradeRecord:list')")
    @GetMapping("/entryWindow")
    public AjaxResult entryWindow()
    {
        return success(aemGradeRecordService.getEntryWindowStatus());
    }

    /**
     * A5：教师提交成绩（批量）
     */
    @PreAuthorize("@ss.hasPermi('aem:gradeRecord:submit')")
    @Log(title = "成绩提交", businessType = BusinessType.UPDATE)
    @PutMapping("/submit/{gradeIds}")
    public AjaxResult submit(@PathVariable Long[] gradeIds)
    {
        return toAjax(aemGradeRecordService.submitGrade(gradeIds, getUsername()));
    }

    /**
     * A5：教研室审核成绩（approved=true 锁定，false 驳回）
     */
    @PreAuthorize("@ss.hasPermi('aem:gradeRecord:audit')")
    @Log(title = "成绩审核锁定", businessType = BusinessType.UPDATE)
    @PutMapping("/audit/{gradeIds}")
    public AjaxResult audit(@PathVariable Long[] gradeIds, @RequestParam(defaultValue = "true") boolean approved)
    {
        return toAjax(aemGradeRecordService.auditGrade(gradeIds, approved, getUsername()));
    }

    /**
     * A5：管理解锁已锁定成绩（异常纠正）
     */
    @PreAuthorize("@ss.hasPermi('aem:gradeRecord:unlock')")
    @Log(title = "成绩解锁", businessType = BusinessType.UPDATE)
    @PutMapping("/unlock/{gradeIds}")
    public AjaxResult unlock(@PathVariable Long[] gradeIds)
    {
        return toAjax(aemGradeRecordService.unlockGrade(gradeIds, getUsername()));
    }
}
