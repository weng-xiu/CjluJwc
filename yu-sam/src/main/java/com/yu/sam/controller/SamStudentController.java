package com.yu.sam.controller;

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
import org.springframework.validation.annotation.Validated;
import org.springframework.web.multipart.MultipartFile;
import com.yu.common.annotation.Log;
import com.yu.common.core.controller.BaseController;
import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.enums.BusinessType;
import com.yu.common.exception.ServiceException;
import com.yu.common.office.OfficeTask;
import com.yu.common.office.OfficeTaskService;
import com.yu.sam.domain.SamStudent;
import com.yu.sam.controller.dto.SamStudentForm;
import com.yu.sam.service.impl.SamStudentServiceImpl;
import com.yu.sam.task.SamStudentImportTaskHandler;
import com.yu.common.utils.poi.ExcelUtil;
import com.yu.common.core.page.TableDataInfo;

/**
 * 学生学籍Controller
 *
 * @author ruoyi
 * @date 2026-05-13
 */
@RestController
@RequestMapping("/sam/student")
public class SamStudentController extends BaseController
{
    @Autowired
    private SamStudentServiceImpl samStudentService;

    @Autowired
    private OfficeTaskService officeTaskService;

    @PreAuthorize("@ss.hasPermi('sam:student:list')")
    @GetMapping("/list")
    public TableDataInfo list(SamStudent samStudent)
    {
        startPage();
        List<SamStudent> list = samStudentService.selectSamStudentList(samStudent);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('sam:student:export')")
    @Log(title = "学生学籍", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, SamStudent samStudent)
    {
        List<SamStudent> list = samStudentService.selectSamStudentList(samStudent);
        ExcelUtil<SamStudent> util = new ExcelUtil<SamStudent>(SamStudent.class);
        util.exportExcel(response, list, "学生学籍数据");
    }

    @PreAuthorize("@ss.hasPermi('sam:student:query')")
    @GetMapping(value = "/{studentId}")
    public AjaxResult getInfo(@PathVariable("studentId") Long studentId)
    {
        return success(samStudentService.selectSamStudentByStudentId(studentId));
    }

    @PreAuthorize("@ss.hasPermi('sam:student:add')")
    @Log(title = "学生学籍", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody SamStudentForm form)
    {
        SamStudent samStudent = new SamStudent();
        BeanUtils.copyProperties(form, samStudent);
        return toAjax(samStudentService.insertSamStudent(samStudent));
    }

    @PreAuthorize("@ss.hasPermi('sam:student:edit')")
    @Log(title = "学生学籍", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody SamStudentForm form)
    {
        SamStudent samStudent = new SamStudent();
        BeanUtils.copyProperties(form, samStudent);
        return toAjax(samStudentService.updateSamStudent(samStudent));
    }

    @PreAuthorize("@ss.hasPermi('sam:student:remove')")
    @Log(title = "学生学籍", businessType = BusinessType.DELETE)
    @DeleteMapping("/{studentIds}")
    public AjaxResult remove(@PathVariable Long[] studentIds)
    {
        return toAjax(samStudentService.deleteSamStudentByStudentIds(studentIds));
    }

    /** P7：下载学籍导入模板 */
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/importTemplate")
    public void importTemplate(HttpServletResponse response)
    {
        ExcelUtil<SamStudent> util = new ExcelUtil<SamStudent>(SamStudent.class);
        util.importTemplateExcel(response, "学籍数据");
    }

    /** P7：学籍 Excel 导入（逐行校验并返回校验报告） */
    @PreAuthorize("@ss.hasPermi('sam:student:import')")
    @Log(title = "学生学籍", businessType = BusinessType.IMPORT)
    @PostMapping("/importData")
    public AjaxResult importData(MultipartFile file, boolean updateSupport) throws Exception
    {
        ExcelUtil<SamStudent> util = new ExcelUtil<SamStudent>(SamStudent.class);
        List<SamStudent> studentList = util.importExcel(file.getInputStream());
        String message = samStudentService.importStudent(studentList, getUsername(), updateSupport);
        return success(message);
    }

    /** 异步导入学籍：立即返回 taskId，由通用任务端点查询逐行进度与结果。 */
    @PreAuthorize("@ss.hasPermi('sam:student:import')")
    @Log(title = "学生学籍", businessType = BusinessType.IMPORT)
    @PostMapping("/importDataAsync")
    public AjaxResult importDataAsync(MultipartFile file,
                                      @RequestParam(required = false) Boolean updateSupport) throws Exception
    {
        if (file == null || file.isEmpty())
        {
            throw new ServiceException("请选择要导入的学籍文件");
        }
        if (file.getSize() > 10L * 1024 * 1024)
        {
            throw new ServiceException("导入文件不能超过 10MB");
        }
        SamStudentImportTaskHandler.Request request = new SamStudentImportTaskHandler.Request();
        request.setUpdateSupport(Boolean.TRUE.equals(updateSupport));
        OfficeTask task = officeTaskService.submit(SamStudentImportTaskHandler.TYPE,
                SamStudentImportTaskHandler.BIZ_KEY, file.getOriginalFilename(), file.getBytes(), request);
        return AjaxResult.success("学籍导入任务已提交", task);
    }
}
