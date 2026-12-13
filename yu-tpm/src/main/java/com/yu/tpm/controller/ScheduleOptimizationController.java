package com.yu.tpm.controller;

import java.util.List;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.yu.common.annotation.Log;
import com.yu.common.annotation.RateLimiter;
import com.yu.common.core.controller.BaseController;
import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.enums.BusinessType;
import com.yu.tpm.domain.dto.AvailableClassroom;
import com.yu.tpm.domain.dto.ScheduleConflict;
import com.yu.tpm.service.impl.ScheduleOptimizationServiceImpl;

/**
 * 排课优化Controller
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/tpm/scheduleOpt")
public class ScheduleOptimizationController extends BaseController
{
    @Autowired
    private ScheduleOptimizationServiceImpl scheduleOptimizationService;

    /**
     * 检测排课冲突
     */
    @PreAuthorize("@ss.hasPermi('tpm:schedule:detectConflict')")
    @GetMapping("/detectConflicts")
    @Log(title = "排课冲突检测", businessType = BusinessType.OTHER)
    public AjaxResult detectConflicts(@RequestParam Long semesterId)
    {
        List<ScheduleConflict> conflicts = scheduleOptimizationService.detectConflicts(semesterId);
        return success(conflicts);
    }

    /**
     * 检查指定教室在某时间段是否可用
     */
    @PreAuthorize("@ss.hasPermi('tpm:schedule:findClassroom')")
    @GetMapping("/canAssign")
    public AjaxResult canAssign(@RequestParam Long classroomId, @RequestParam Integer weekDay,
                                @RequestParam Integer startPeriod, @RequestParam Integer endPeriod,
                                @RequestParam Integer startWeek, @RequestParam Integer endWeek)
    {
        boolean canAssign = scheduleOptimizationService.canAssignClassroom(
                classroomId, weekDay, startPeriod, endPeriod, startWeek, endWeek);
        return success(canAssign);
    }

    /**
     * 查询可用教室
     */
    @PreAuthorize("@ss.hasPermi('tpm:schedule:findClassroom')")
    @GetMapping("/availableClassrooms")
    public AjaxResult findAvailableClassrooms(@RequestParam Integer minCapacity, @RequestParam Integer weekDay,
                                              @RequestParam Integer startPeriod, @RequestParam Integer endPeriod,
                                              @RequestParam Integer startWeek, @RequestParam Integer endWeek)
    {
        List<AvailableClassroom> available = scheduleOptimizationService
                .findAvailableClassrooms(minCapacity, weekDay, startPeriod, endPeriod, startWeek, endWeek);
        return success(available);
    }

    /**
     * 自动分配教室
     */
    @PreAuthorize("@ss.hasPermi('tpm:schedule:autoAssign')")
    // V4.0 §7.3/A1：排课计算重（全局串行防护），同类重活限 5 次/分
    @RateLimiter(time = 60, count = 5)
    @PostMapping("/autoAssign")
    @Log(title = "自动分配教室", businessType = BusinessType.UPDATE)
    public AjaxResult autoAssign(@RequestParam Long semesterId)
    {
        Map<String, Object> result = scheduleOptimizationService.autoAssignClassrooms(semesterId);
        return success(result);
    }

    /**
     * 时间片自动排课预览（T1）：对已确认且尚无排课的开课试排，仅返回结果不落库。
     * 周课时/节次/周数等参数可选，缺省取系统配置。
     */
    @PreAuthorize("@ss.hasPermi('tpm:schedule:autoAssign')")
    @RateLimiter(time = 60, count = 20)
    @PostMapping("/autoSchedulePreview")
    public AjaxResult autoSchedulePreview(@RequestParam Long semesterId,
                                          @RequestParam(required = false) Integer daysPerWeek,
                                          @RequestParam(required = false) Integer periodsPerDay,
                                          @RequestParam(required = false) Integer periodsPerSession,
                                          @RequestParam(required = false) Integer totalWeeks,
                                          @RequestParam(required = false) String strategy)
    {
        Map<String, Object> result = strategy == null || strategy.isEmpty()
                ? scheduleOptimizationService.autoScheduleTimetable(
                        semesterId, true, daysPerWeek, periodsPerDay, periodsPerSession, totalWeeks)
                : scheduleOptimizationService.autoScheduleTimetable(
                        semesterId, true, daysPerWeek, periodsPerDay, periodsPerSession, totalWeeks, strategy);
        return success(result);
    }

    /**
     * 时间片自动排课落库（T1）：按预览算法生成排课并写入（schedule_type=auto），可在排课管理中人工调整。
     * F2-1：新增可选 strategy 参数（capacity/constrainedFirst/hoursDesc），缺省保持 T1 原口径。
     */
    @PreAuthorize("@ss.hasPermi('tpm:schedule:autoAssign')")
    // V4.0 §7.3/A1：排课落库属重写操作，限 5 次/分，避免并发重算互相踩脚
    @RateLimiter(time = 60, count = 5)
    @PostMapping("/autoScheduleApply")
    @Log(title = "时间片自动排课", businessType = BusinessType.INSERT)
    public AjaxResult autoScheduleApply(@RequestParam Long semesterId,
                                        @RequestParam(required = false) Integer daysPerWeek,
                                        @RequestParam(required = false) Integer periodsPerDay,
                                        @RequestParam(required = false) Integer periodsPerSession,
                                        @RequestParam(required = false) Integer totalWeeks,
                                        @RequestParam(required = false) String strategy)
    {
        Map<String, Object> result = strategy == null || strategy.isEmpty()
                ? scheduleOptimizationService.autoScheduleTimetable(
                        semesterId, false, daysPerWeek, periodsPerDay, periodsPerSession, totalWeeks)
                : scheduleOptimizationService.autoScheduleTimetable(
                        semesterId, false, daysPerWeek, periodsPerDay, periodsPerSession, totalWeeks, strategy);
        return success(result);
    }

    /**
     * F2-1 多方案对比：以不同排序策略各内存试排一轮（不落库），返回各方案评分与排名供择优。
     */
    @PreAuthorize("@ss.hasPermi('tpm:schedule:autoAssign')")
    @RateLimiter(time = 60, count = 20)
    @PostMapping("/comparePlans")
    public AjaxResult comparePlans(@RequestParam Long semesterId,
                                   @RequestParam(required = false) Integer daysPerWeek,
                                   @RequestParam(required = false) Integer periodsPerDay,
                                   @RequestParam(required = false) Integer periodsPerSession,
                                   @RequestParam(required = false) Integer totalWeeks)
    {
        Map<String, Object> result = scheduleOptimizationService.compareSchedulePlans(
                semesterId, daysPerWeek, periodsPerDay, periodsPerSession, totalWeeks);
        return success(result);
    }

    /**
     * T5 拖拽调整：检查将排课移动到目标星期/节次窗口是否冲突（不落库，仅返回冲突列表）。
     */
    @PreAuthorize("@ss.hasPermi('tpm:schedule:edit')")
    @GetMapping("/checkSlotConflict")
    public AjaxResult checkSlotConflict(@RequestParam Long scheduleId, @RequestParam Integer weekDay,
                                        @RequestParam Integer startPeriod, @RequestParam Integer endPeriod)
    {
        List<ScheduleConflict> conflicts = scheduleOptimizationService.checkTargetSlotConflicts(
                scheduleId, weekDay, startPeriod, endPeriod);
        return success(conflicts);
    }

    /**
     * N4 增量重排：仅重排受影响开课（其余排课锁定为占用），可选约束 DSL 调参。默认 dryRun=true 仅预览。
     */
    @PreAuthorize("@ss.hasPermi('tpm:schedule:autoAssign')")
    @RateLimiter(time = 60, count = 10)
    @PostMapping("/incrementalReschedule")
    @Log(title = "排课增量重排", businessType = BusinessType.UPDATE)
    public AjaxResult incrementalReschedule(@RequestParam Long semesterId,
                                            @RequestParam List<Long> offeringIds,
                                            @RequestParam(defaultValue = "true") boolean dryRun,
                                            @RequestParam(required = false) String constraintDsl)
    {
        Map<String, Object> result = scheduleOptimizationService.incrementalReschedule(
                semesterId, offeringIds, dryRun, constraintDsl);
        return success(result);
    }

    /**
     * N4 约束 DSL 校验：仅解析并返回校验错误列表（空即合法），供前端预检配置文本。
     */
    @PreAuthorize("@ss.hasPermi('tpm:schedule:autoAssign')")
    @GetMapping("/validateConstraintDsl")
    public AjaxResult validateConstraintDsl(@RequestParam(required = false) String constraintDsl)
    {
        List<String> errors = com.yu.tpm.schedule.dsl.ConstraintDslParser.validate(constraintDsl);
        return success(errors);
    }

    /**
     * T5 拖拽调整：将排课移动到目标星期/节次窗口并落库（force=true 时忽略冲突强制保存）。
     */
    @PreAuthorize("@ss.hasPermi('tpm:schedule:edit')")
    @PostMapping("/dragAdjust")
    @Log(title = "排课拖拽调整", businessType = BusinessType.UPDATE)
    public AjaxResult dragAdjust(@RequestParam Long scheduleId, @RequestParam Integer weekDay,
                                 @RequestParam Integer startPeriod, @RequestParam Integer endPeriod,
                                 @RequestParam(defaultValue = "false") boolean force)
    {
        Map<String, Object> result = scheduleOptimizationService.applyDragAdjust(
                scheduleId, weekDay, startPeriod, endPeriod, force);
        return success(result);
    }
}
