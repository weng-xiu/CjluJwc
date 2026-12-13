package com.yu.tpm.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.yu.brm.mapper.BrmClassroomMapper;
import com.yu.common.exception.ServiceException;
import com.yu.common.utils.date.DateUtils;
import com.yu.tpm.domain.TpmSchedule;
import com.yu.tpm.domain.dto.AvailableClassroom;
import com.yu.tpm.domain.dto.ScheduleConflict;
import com.yu.tpm.mapper.TpmCourseOfferingMapper;
import com.yu.tpm.mapper.TpmScheduleMapper;
import com.yu.tpm.service.IScheduleOptimizationService;

/**
 * 排课优化Service实现
 *
 * @author ruoyi
 */
@Service
public class ScheduleOptimizationServiceImpl implements IScheduleOptimizationService
{
    private static final Logger log = LoggerFactory.getLogger(ScheduleOptimizationServiceImpl.class);

    @Autowired
    private TpmScheduleMapper scheduleMapper;

    @Autowired
    private BrmClassroomMapper classroomMapper;

    @Autowired
    private TpmCourseOfferingMapper courseOfferingMapper;

    /** N4 增量重排引擎（纯逻辑组件） */
    @Autowired
    private com.yu.tpm.schedule.incremental.IncrementalRescheduler incrementalRescheduler;

    /** 默认课程容量（从配置读取） */
    @org.springframework.beans.factory.annotation.Value("${tpm.schedule.defaultCapacity:30}")
    private int defaultCapacity;

    /** T1 自动排课：每周排课天数 */
    @org.springframework.beans.factory.annotation.Value("${tpm.autoSchedule.daysPerWeek:5}")
    private int cfgDaysPerWeek;

    /** T1 自动排课：每天最大节次 */
    @org.springframework.beans.factory.annotation.Value("${tpm.autoSchedule.periodsPerDay:8}")
    private int cfgPeriodsPerDay;

    /** T1 自动排课：每次连堂节数 */
    @org.springframework.beans.factory.annotation.Value("${tpm.autoSchedule.periodsPerSession:2}")
    private int cfgPeriodsPerSession;

    /** T1 自动排课：学期总周数 */
    @org.springframework.beans.factory.annotation.Value("${tpm.autoSchedule.totalWeeks:16}")
    private int cfgTotalWeeks;

    /** T1 自动排课：无学时数据时默认周课时 */
    @org.springframework.beans.factory.annotation.Value("${tpm.autoSchedule.defaultWeeklyHours:2}")
    private int cfgDefaultWeeklyHours;

    /**
     * 检测指定学期的所有排课冲突
     * 1. 查询该学期所有排课记录（含课程名、教师信息）
     * 2. 按教室分组，检测同一教室的时间冲突
     * 3. 按教师分组，检测同一教师的时间冲突（通过offeringId间接判断）
     */
    @Override
    public List<ScheduleConflict> detectConflicts(Long semesterId)
    {
        return ScheduleConflictSupport.detectSemesterConflicts(scheduleMapper, semesterId);
    }

    /**
     * 检查指定教室在某时间段是否可用
     */
    @Override
    public boolean canAssignClassroom(Long classroomId, Integer weekDay, Integer startPeriod,
                                       Integer endPeriod, Integer startWeek, Integer endWeek)
    {
        return ScheduleClassroomSupport.canAssignClassroom(scheduleMapper, classroomId, weekDay, startPeriod,
                endPeriod, startWeek, endWeek);
    }

    /**
     * 查询满足条件的可用教室列表
     * 1. 查询容量>=minCapacity的所有教室（从BrmClassroom）
     * 2. 对每个教室检查该时间段是否可用
     * 3. 返回可用教室列表
     */
    @Override
    public List<AvailableClassroom> findAvailableClassrooms(Integer minCapacity, Integer weekDay,
                                                            Integer startPeriod, Integer endPeriod,
                                                            Integer startWeek, Integer endWeek)
    {
        return ScheduleClassroomSupport.findAvailableClassrooms(scheduleMapper, classroomMapper, minCapacity,
                weekDay, startPeriod, endPeriod, startWeek, endWeek);
    }

    /**
     * 自动分配教室（贪心算法：为未排教室的开课分配最佳教室）
     * 1. 查询该学期未分配教室的排课记录（classroomId为空）
     * 2. 按课程人数从大到小排序（贪心：大课优先）——SQL已按max_students DESC排序
     * 3. 对每条排课，查找满足容量且时间可用的最小教室（最佳适配）
     * 4. 分配教室，更新排课记录
     * 5. 返回分配结果统计（成功数/失败数/失败原因）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> autoAssignClassrooms(Long semesterId)
    {
        return ScheduleClassroomSupport.autoAssignClassrooms(scheduleMapper, classroomMapper, semesterId,
                defaultCapacity);
    }

    /**
     * 时间片自动排课引擎（T1）：对已确认但尚无排课的开课，自动决定星期/节次/周次并分配教室。
     * 采用"约束贪心 + 占用网格"构造式算法：按难度（容量）降序处理开课，逐次课在空闲时间片
     * 中择优（教师不冲突、教室不冲突为硬约束；类型/校区/楼宇/容量贴合、周课时均衡为软约束评分）。
     * 以 (星期,节次) 二维网格保守屏蔽占用，并用学期内已有排课预热，保证与手动课表零硬冲突。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> autoScheduleTimetable(Long semesterId, boolean dryRun,
                                                     Integer daysPerWeek, Integer periodsPerDay,
                                                     Integer periodsPerSession, Integer totalWeeks)
    {
        // 保持 T1 原口径：默认容量降序策略
        return autoScheduleTimetable(semesterId, dryRun, daysPerWeek, periodsPerDay, periodsPerSession, totalWeeks, "capacity");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> autoScheduleTimetable(Long semesterId, boolean dryRun,
                                                     Integer daysPerWeek, Integer periodsPerDay,
                                                     Integer periodsPerSession, Integer totalWeeks, String strategy)
    {
        return ScheduleTimetableSupport.autoSchedule(scheduleMapper, courseOfferingMapper, semesterId, dryRun,
                daysPerWeek, periodsPerDay, periodsPerSession, totalWeeks, strategy,
                cfgDaysPerWeek, cfgPeriodsPerDay, cfgPeriodsPerSession, cfgTotalWeeks,
                defaultCapacity, cfgDefaultWeeklyHours);
    }

    /**
     * F2-1 多方案对比：对候选排序策略各跑一轮内存试排（dryRun=true 不落库），
     * 依据编排数/失败数/软约束命中计算方案分并排名，供人工择优后按选中策略落库。
     * 复用已测试覆盖的 autoScheduleTimetable，不改动其内部逻辑，纯增量。
     */
    @Override
    public Map<String, Object> compareSchedulePlans(Long semesterId,
                                                    Integer daysPerWeek, Integer periodsPerDay,
                                                    Integer periodsPerSession, Integer totalWeeks)
    {
        Map<String, Object> result = new HashMap<>();
        String[] strategyKeys = {"capacity", "constrainedFirst", "hoursDesc"};
        Map<String, String> strategyMeta = new java.util.LinkedHashMap<>();
        strategyMeta.put("capacity", "容量降序（默认，优先保障大班/热门课资源）");
        strategyMeta.put("constrainedFirst", "受限优先（实践/实验室课先行占位，缓解稀缺教室）");
        strategyMeta.put("hoursDesc", "学时降序（总学时大的课程优先铺开，均衡周负载）");

        List<Map<String, Object>> plans = new ArrayList<>();
        for (String key : strategyKeys)
        {
            Map<String, Object> run = autoScheduleTimetable(semesterId, true,
                    daysPerWeek, periodsPerDay, periodsPerSession, totalWeeks, key);
            int scheduled = ScheduleGridSupport.toInt(run.get("scheduledOfferings"));
            int failed = ScheduleGridSupport.toInt(run.get("failedOfferings"));
            int sessions = ScheduleGridSupport.toInt(run.get("totalSessions"));
            int softScore = ScheduleGridSupport.countSoftHits(run.get("items"));
            // 方案分：编排成功权重最高，失败重罚，软约束命中作加分（不改变可行性优先级）
            int score = scheduled * 100 - failed * 80 + softScore;

            Map<String, Object> plan = new java.util.LinkedHashMap<>();
            plan.put("strategy", key);
            plan.put("strategyName", strategyMeta.get(key));
            plan.put("scheduledOfferings", scheduled);
            plan.put("failedOfferings", failed);
            plan.put("totalSessions", sessions);
            plan.put("softScore", softScore);
            plan.put("score", score);
            plan.put("failReasons", run.get("failReasons"));
            plans.add(plan);
        }
        // 按方案分降序排名
        plans.sort((a, b) -> Integer.compare(ScheduleGridSupport.toInt(b.get("score")),
                ScheduleGridSupport.toInt(a.get("score"))));
        for (int i = 0; i < plans.size(); i++)
        {
            plans.get(i).put("rank", i + 1);
        }

        result.put("plans", plans);
        result.put("strategyMeta", strategyMeta);
        result.put("bestStrategy", plans.isEmpty() ? "capacity" : plans.get(0).get("strategy"));
        result.put("message", plans.isEmpty() ? "无可用方案" :
                String.format("已对比%d个策略方案，推荐【%s】（方案分%s）",
                        plans.size(), plans.get(0).get("strategy"), plans.get(0).get("score")));
        log.info("F2-1 多方案对比：学期={} 方案数={} 推荐={}",
                semesterId, plans.size(), result.get("bestStrategy"));
        return result;
    }

    /**
     * N4 增量重排：仅重排受影响开课，其余既有排课锁定为占用。默认策略等价既有贪心口径，
     * 可通过约束 DSL 声明式调参。dryRun 预览不落库；落库时先删除受影响开课的旧排课再写入新排课。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> incrementalReschedule(Long semesterId, List<Long> offeringIds,
                                                     boolean dryRun, String constraintDsl)
    {
        Map<String, Object> result = new HashMap<>();
        result.put("dryRun", dryRun);
        if (offeringIds == null || offeringIds.isEmpty())
        {
            throw new ServiceException("增量重排需指定受影响的开课ID集合");
        }
        // 解析 DSL（非法即抛 ServiceException，回传全部校验错误）
        com.yu.tpm.schedule.dsl.ScheduleConstraintPolicy policy;
        try
        {
            policy = com.yu.tpm.schedule.dsl.ConstraintDslParser.parse(constraintDsl);
        }
        catch (com.yu.tpm.schedule.dsl.ConstraintDslException e)
        {
            throw new ServiceException(e.getMessage());
        }
        result.put("policy", policy);

        int days = ScheduleGridSupport.clamp(cfgDaysPerWeek, 1, 7);
        int ppd = ScheduleGridSupport.clamp(cfgPeriodsPerDay, 1, 20);
        int pps = ScheduleGridSupport.clamp(cfgPeriodsPerSession, 1, ppd);
        int weeks = ScheduleGridSupport.clamp(cfgTotalWeeks, 1, 60);

        java.util.Set<Long> affected = new HashSet<>(offeringIds);
        List<com.yu.tpm.domain.dto.ScheduleCandidate> targets =
                courseOfferingMapper.selectCandidatesByOfferingIds(offeringIds);
        if (targets == null || targets.isEmpty())
        {
            result.put("rescheduledOfferings", 0);
            result.put("failedOfferings", 0);
            result.put("totalSessions", 0);
            result.put("items", new ArrayList<>());
            result.put("failReasons", new ArrayList<>());
            result.put("inserted", 0);
            result.put("message", "受影响开课集合中没有可重排的开课");
            return result;
        }

        List<com.yu.tpm.domain.dto.SchedulableClassroom> rooms = scheduleMapper.selectSchedulableClassrooms();
        List<TpmSchedule> existing = scheduleMapper.selectSchedulesBySemester(semesterId);
        List<TpmSchedule> locked = new ArrayList<>();
        List<Long> staleScheduleIds = new ArrayList<>();
        if (existing != null)
        {
            for (TpmSchedule s : existing)
            {
                if (s.getOfferingId() != null && affected.contains(s.getOfferingId()))
                {
                    if (s.getScheduleId() != null) { staleScheduleIds.add(s.getScheduleId()); }
                }
                else
                {
                    locked.add(s);
                }
            }
        }
        List<com.yu.tpm.domain.dto.ForbiddenSlot> forbidden = scheduleMapper.selectForbiddenSlotsBySemester(semesterId);

        com.yu.tpm.schedule.incremental.IncrementalRescheduler.Result rr = incrementalRescheduler.reschedule(
                locked, forbidden, targets, rooms, days, ppd, pps, weeks,
                defaultCapacity, cfgDefaultWeeklyHours, policy);

        int inserted = 0;
        if (!dryRun)
        {
            if (!staleScheduleIds.isEmpty())
            {
                scheduleMapper.deleteTpmScheduleByScheduleIds(staleScheduleIds.toArray(new Long[0]));
            }
            inserted = SchedulePersistSupport.insertItems(scheduleMapper, rr.getItems());
        }

        result.put("targets", targets.size());
        result.put("rescheduledOfferings", rr.getRescheduledOfferings());
        result.put("failedOfferings", rr.getFailedOfferings());
        result.put("totalSessions", rr.getTotalSessions());
        result.put("inserted", dryRun ? 0 : inserted);
        result.put("items", rr.getItems());
        result.put("failReasons", rr.getFailReasons());
        result.put("message", String.format("%s：受影响开课%d个，成功重排%d个（共%d次课），失败/未满%d个%s",
                dryRun ? "增量重排预览" : "增量重排",
                targets.size(), rr.getRescheduledOfferings(), rr.getTotalSessions(), rr.getFailedOfferings(),
                dryRun ? "（未落库）" : ("，已写入" + inserted + "条排课")));
        log.info("N4 增量重排：学期={} 受影响={} 重排={} 会话={} 失败={} dryRun={}",
                semesterId, targets.size(), rr.getRescheduledOfferings(), rr.getTotalSessions(),
                rr.getFailedOfferings(), dryRun);
        return result;
    }

    /**
     * T5 拖拽调整：检查将排课移动到目标星期/节次窗口（周次保持自身不变）是否产生冲突。
     * 三类检测均复用 T2 修正后的口径：教室按占用记录+周次重叠判定，教师经开课表取 teacherId，
     * 学生按选课名单精确判定（定位查询仅扫本开课学生，避免全学期量级开销）。
     */
    @Override
    public List<ScheduleConflict> checkTargetSlotConflicts(Long scheduleId, Integer weekDay, Integer startPeriod, Integer endPeriod)
    {
        return ScheduleConflictSupport.checkTargetSlotConflicts(scheduleMapper, courseOfferingMapper, scheduleId,
                weekDay, startPeriod, endPeriod);
    }

    /**
     * T5 拖拽调整：将排课移动到目标星期/节次窗口并落库（保持连堂跨度与周次不变）。
     * 非强制模式下存在冲突即拒绝，回传冲突明细供前端提示。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> applyDragAdjust(Long scheduleId, Integer weekDay, Integer startPeriod, Integer endPeriod, boolean force)
    {
        Map<String, Object> result = new HashMap<>();
        TpmSchedule base = scheduleMapper.selectTpmScheduleByScheduleId(scheduleId);
        if (base == null)
        {
            throw new ServiceException("排课记录不存在: " + scheduleId);
        }
        ScheduleConflictSupport.validateSlotParams(weekDay, startPeriod, endPeriod);

        List<ScheduleConflict> conflicts = force ? new ArrayList<>()
                : checkTargetSlotConflicts(scheduleId, weekDay, startPeriod, endPeriod);
        result.put("conflicts", conflicts);
        if (!force && !conflicts.isEmpty())
        {
            result.put("success", false);
            result.put("message", "目标时段存在 " + conflicts.size() + " 处冲突，未执行调整；可选择不保存或忽略冲突强制保存");
            return result;
        }

        TpmSchedule update = new TpmSchedule();
        update.setScheduleId(scheduleId);
        update.setWeekDay(weekDay);
        update.setStartPeriod(startPeriod);
        update.setEndPeriod(endPeriod);
        update.setUpdateBy(SchedulePersistSupport.safeUsername());
        update.setUpdateTime(DateUtils.getNowDate());
        scheduleMapper.updateTpmSchedule(update);
        log.info("T5 拖拽调整排课 {} 至 {}（force={}）", scheduleId,
                ScheduleConflictSupport.formatSlot(weekDay, startPeriod, endPeriod, base.getStartWeek(), base.getEndWeek()), force);

        result.put("success", true);
        result.put("schedule", scheduleMapper.selectTpmScheduleByScheduleId(scheduleId));
        result.put("message", force && !conflicts.isEmpty() ? "已忽略冲突强制保存" : "调整成功");
        return result;
    }
}
