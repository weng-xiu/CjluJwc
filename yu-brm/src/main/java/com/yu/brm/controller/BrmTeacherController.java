package com.yu.brm.controller;

import java.util.ArrayList;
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
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.multipart.MultipartFile;
import com.yu.common.annotation.Log;
import com.yu.common.core.controller.BaseController;
import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.enums.BusinessType;
import com.yu.brm.domain.BrmTeacher;
import com.yu.brm.domain.BrmTeacherPosition;
import com.yu.brm.domain.BrmTeacherQualification;
import com.yu.brm.controller.dto.BrmTeacherForm;
import com.yu.brm.service.impl.BrmTeacherServiceImpl;
import com.yu.common.utils.poi.ExcelUtil;
import com.yu.common.core.page.TableDataInfo;

@RestController
@RequestMapping("/brm/teacher")
public class BrmTeacherController extends BaseController
{
    @Autowired
    private BrmTeacherServiceImpl brmTeacherService;

    @PreAuthorize("@ss.hasPermi('brm:teacher:list')")
    @GetMapping("/list")
    public TableDataInfo list(BrmTeacher brmTeacher)
    {
        startPage();
        List<BrmTeacher> list = brmTeacherService.selectBrmTeacherList(brmTeacher);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('brm:teacher:export')")
    @Log(title = "教师", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, BrmTeacher brmTeacher)
    {
        List<BrmTeacher> list = brmTeacherService.selectBrmTeacherList(brmTeacher);
        ExcelUtil<BrmTeacher> util = new ExcelUtil<BrmTeacher>(BrmTeacher.class);
        util.exportExcel(response, list, "教师数据");
    }

    @PreAuthorize("@ss.hasPermi('brm:teacher:query')")
    @GetMapping(value = "/{teacherId}")
    public AjaxResult getInfo(@PathVariable("teacherId") Long teacherId)
    {
        return success(brmTeacherService.selectBrmTeacherByTeacherId(teacherId));
    }

    @PreAuthorize("@ss.hasPermi('brm:teacher:add')")
    @Log(title = "教师", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody BrmTeacherForm form)
    {
        return toAjax(brmTeacherService.insertBrmTeacher(toEntity(form)));
    }

    @PreAuthorize("@ss.hasPermi('brm:teacher:edit')")
    @Log(title = "教师", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody BrmTeacherForm form)
    {
        return toAjax(brmTeacherService.updateBrmTeacher(toEntity(form)));
    }

    /**
     * 表单转实体：主表用属性拷贝，子表逐项映射。
     *
     * <p>子表（任职/授课资格）不能直接接收实体，否则客户端可顺带改写子行的 teacherId 归属与审计列；
     * 子行 teacherId 实际由 Service 用父表教师ID统一覆盖。</p>
     */
    private BrmTeacher toEntity(BrmTeacherForm form)
    {
        BrmTeacher brmTeacher = new BrmTeacher();
        BeanUtils.copyProperties(form, brmTeacher);
        if (form.getPositionList() != null)
        {
            List<BrmTeacherPosition> positions = new ArrayList<>(form.getPositionList().size());
            for (BrmTeacherForm.PositionItem item : form.getPositionList())
            {
                BrmTeacherPosition position = new BrmTeacherPosition();
                BeanUtils.copyProperties(item, position);
                positions.add(position);
            }
            brmTeacher.setPositionList(positions);
        }
        if (form.getQualificationList() != null)
        {
            List<BrmTeacherQualification> qualifications = new ArrayList<>(form.getQualificationList().size());
            for (BrmTeacherForm.QualificationItem item : form.getQualificationList())
            {
                BrmTeacherQualification qualification = new BrmTeacherQualification();
                BeanUtils.copyProperties(item, qualification);
                qualifications.add(qualification);
            }
            brmTeacher.setQualificationList(qualifications);
        }
        return brmTeacher;
    }

    @PreAuthorize("@ss.hasPermi('brm:teacher:remove')")
    @Log(title = "教师", businessType = BusinessType.DELETE)
    @DeleteMapping("/{teacherIds}")
    public AjaxResult remove(@PathVariable Long[] teacherIds)
    {
        return toAjax(brmTeacherService.deleteBrmTeacherByTeacherIds(teacherIds));
    }

    /** P7：下载教师导入模板 */
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/importTemplate")
    public void importTemplate(HttpServletResponse response)
    {
        ExcelUtil<BrmTeacher> util = new ExcelUtil<BrmTeacher>(BrmTeacher.class);
        util.importTemplateExcel(response, "教师数据");
    }

    /** P7：教师 Excel 导入（逐行校验并返回校验报告） */
    @PreAuthorize("@ss.hasPermi('brm:teacher:import')")
    @Log(title = "教师", businessType = BusinessType.IMPORT)
    @PostMapping("/importData")
    public AjaxResult importData(MultipartFile file, boolean updateSupport) throws Exception
    {
        ExcelUtil<BrmTeacher> util = new ExcelUtil<BrmTeacher>(BrmTeacher.class);
        List<BrmTeacher> teacherList = util.importExcel(file.getInputStream());
        String message = brmTeacherService.importTeacher(teacherList, getUsername(), updateSupport);
        return success(message);
    }
}
