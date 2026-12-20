package com.yu.portal.controller;

import java.util.List;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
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
import com.yu.common.utils.security.SecurityUtils;
import com.yu.common.utils.text.StringUtils;
import com.yu.common.utils.poi.ExcelUtil;
import com.yu.portal.controller.dto.PortalSelectionForm;
import com.yu.tpm.domain.TpmCourseOffering;
import com.yu.tpm.domain.TpmSelectionEnrollment;
import com.yu.tpm.domain.TpmSelectionRound;
import com.yu.tpm.domain.dto.ConflictWarning;
import com.yu.tpm.facade.TpmPortalFacade;

/**
 * 选课中心门户Controller
 *
 * @author ruoyi
 * @date 2026-05-20
 */
@RestController
@RequestMapping("/portal/selection")
public class PortalSelectionController extends BaseController
{
    @Autowired
    private TpmPortalFacade tpmSelectionRoundService;

    @Autowired
    private TpmPortalFacade tpmSelectionEnrollmentService;

    @Autowired
    private TpmPortalFacade tpmCourseOfferingService;

    /** 选课轮次列表 */
    @PreAuthorize("@ss.hasPermi('portal:selection:list') and @ss.hasAnyRoles('admin,student')")
    @GetMapping("/roundList")
    public TableDataInfo roundList(TpmSelectionRound tpmSelectionRound)
    {
        startPage();
        List<TpmSelectionRound> list = tpmSelectionRoundService.selectTpmSelectionRoundList(tpmSelectionRound);
        return getDataTable(list);
    }

    /** 可选课程列表（开课计划 + 学分 + 已选人数，不套用部门数据范围） */
    @PreAuthorize("@ss.hasPermi('portal:selection:query') and @ss.hasAnyRoles('admin,student')")
    @GetMapping("/courseList")
    public TableDataInfo courseList(TpmCourseOffering tpmCourseOffering)
    {
        // 移动端只展示已确认开课
        if (StringUtils.isEmpty(tpmCourseOffering.getOfferingStatus()))
        {
            tpmCourseOffering.setOfferingStatus("1");
        }
        startPage();
        List<TpmCourseOffering> list = tpmCourseOfferingService.selectTpmCourseOfferingListForPortal(tpmCourseOffering);
        return getDataTable(list);
    }

    /** 学生端：选课冲突检测（返回冲突列表，空数组表示无冲突） */
    @PreAuthorize("@ss.hasPermi('portal:selection:enroll') and @ss.hasAnyRoles('admin,student')")
    @RateLimiter(time = 60, count = 60, limitType = LimitType.IP)
    @PostMapping("/validate")
    public AjaxResult validate(@RequestBody TpmSelectionEnrollment tpmSelectionEnrollment)
    {
        List<ConflictWarning> conflicts = tpmSelectionEnrollmentService.checkSelectionConflicts(
                getUserId(), tpmSelectionEnrollment.getCourseOfferingId(), tpmSelectionEnrollment.getRoundId());
        return success(conflicts);
    }

    /** 学生端：带验证的选课（轮次/门数/冲突校验 + Redis 并发控制，自动绑定当前学生） */
    @PreAuthorize("@ss.hasPermi('portal:selection:enroll') and @ss.hasAnyRoles('admin,student')")
    // V4.0 A1/§7.3：选课尖峰入站限流（IP 维度 30 次/分），避免无效重试打穿 Tomcat 线程与连接池
    @RateLimiter(time = 60, count = 30, limitType = LimitType.IP)
    @Log(title = "门户选课", businessType = BusinessType.INSERT)
    @PostMapping("/enrollWithValidation")
    public AjaxResult enrollWithValidation(@Validated @RequestBody PortalSelectionForm form)
    {
        return tpmSelectionEnrollmentService.enrollWithValidation(
                getUserId(), form.getCourseOfferingId(), form.getRoundId());
    }

    /** 学生选课 */
    @PreAuthorize("@ss.hasPermi('portal:selection:enroll') and @ss.hasAnyRoles('admin,student')")
    // V4.0 A1/§7.3：选课尖峰入站限流（IP 维度 30 次/分）
    @RateLimiter(time = 60, count = 30, limitType = LimitType.IP)
    @Log(title = "选课操作", businessType = BusinessType.INSERT)
    @PostMapping("/enroll")
    public AjaxResult enroll(@Validated @RequestBody PortalSelectionForm form)
    {
        TpmSelectionEnrollment tpmSelectionEnrollment = new TpmSelectionEnrollment();
        BeanUtils.copyProperties(form, tpmSelectionEnrollment);
        tpmSelectionEnrollment.setStudentId(getUserId());
        return toAjax(tpmSelectionEnrollmentService.insertTpmSelectionEnrollment(tpmSelectionEnrollment));
    }

    /** 选课结果导出（非管理员强制只导出本人选课，防越权导出全量） */
    @PreAuthorize("@ss.hasPermi('portal:selection:export') and @ss.hasAnyRoles('admin,student')")
    @Log(title = "选课记录", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, TpmSelectionEnrollment tpmSelectionEnrollment)
    {
        if (!SecurityUtils.isAdmin(getUserId()))
        {
            PortalDataScope.restrictToSelf(tpmSelectionEnrollment, TpmSelectionEnrollment::setStudentId);
        }
        List<TpmSelectionEnrollment> list = tpmSelectionEnrollmentService.selectTpmSelectionEnrollmentList(tpmSelectionEnrollment);
        ExcelUtil<TpmSelectionEnrollment> util = new ExcelUtil<TpmSelectionEnrollment>(TpmSelectionEnrollment.class);
        util.exportExcel(response, list, "选课记录数据");
    }

    /** 学生退课（仅可退本人选课记录，admin 可代管） */
    @PreAuthorize("@ss.hasPermi('portal:selection:drop') and @ss.hasAnyRoles('admin,student')")
    @Log(title = "退课操作", businessType = BusinessType.DELETE)
    @DeleteMapping("/drop/{enrollmentId}")
    public AjaxResult drop(@PathVariable Long enrollmentId)
    {
        TpmSelectionEnrollment enrollment = tpmSelectionEnrollmentService.selectTpmSelectionEnrollmentByEnrollId(enrollmentId);
        if (enrollment == null)
        {
            return error("选课记录不存在");
        }
        // 归属校验：仅可退本人选课（admin 例外），避免伪造 enrollmentId 退他人课
        PortalDataScope.assertSelf(enrollment.getStudentId());
        return toAjax(tpmSelectionEnrollmentService.deleteTpmSelectionEnrollmentByEnrollId(enrollmentId));
    }

    /** 选课结果查询（强制只查本人） */
    @PreAuthorize("@ss.hasPermi('portal:selection:result') and @ss.hasAnyRoles('admin,student')")
    @GetMapping("/result")
    public TableDataInfo result()
    {
        TpmSelectionEnrollment query = new TpmSelectionEnrollment();
        query.setStudentId(getUserId());
        startPage();
        List<TpmSelectionEnrollment> list = tpmSelectionEnrollmentService.selectTpmSelectionEnrollmentList(query);
        return getDataTable(list);
    }
}
