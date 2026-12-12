package com.yu.tpm.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.yu.tpm.domain.TpmSchedule;
import com.yu.tpm.domain.dto.AutoScheduleItem;
import com.yu.tpm.domain.dto.ForbiddenSlot;
import com.yu.tpm.domain.dto.SchedulableClassroom;
import com.yu.tpm.domain.dto.ScheduleCandidate;
import com.yu.tpm.mapper.TpmCourseOfferingMapper;
import com.yu.tpm.mapper.TpmScheduleMapper;

/**
 * T1 时间片自动排课引擎：占用网格预热 + 约束贪心构造（A-9：从 {@link ScheduleOptimizationServiceImpl} 拆出）。
 *
 * @author yu
 */
final class ScheduleTimetableSupport
{
    private static final Logger log = LoggerFactory.getLogger(ScheduleTimetableSupport.class);

    private ScheduleTimetableSupport()
    {
    }

    /**
     * 时间片自动排课引擎（T1）：对已确认但尚无排课的开课，自动决定星期/节次/周次并分配教室。
     * 采用"约束贪心 + 占用网格"构造式算法：按难度（容量）降序处理开课，逐次课在空闲时间片
     * 中择优（教师不冲突、教室不冲突为硬约束；类型/校区/楼宇/容量贴合、周课时均衡为软约束评分）。
     * 以 (星期,节次) 二维网格保守屏蔽占用，并用学期内已有排课预热，保证与手动课表零硬冲突。
     */
    static Map<String, Object> autoSchedule(TpmScheduleMapper scheduleMapper,
            TpmCourseOfferingMapper courseOfferingMapper, Long semesterId, boolean dryRun,
            Integer daysPerWeek, Integer periodsPerDay, Integer periodsPerSession, Integer totalWeeks,
            String strategy, int cfgDays, int cfgPeriodsPerDay, int cfgPeriodsPerSession, int cfgWeeks,
            int defaultCapacity, int defaultWeeklyHours)
    {
        Map<String, Object> result = new HashMap<>();
        result.put("strategy", strategy != null ? strategy : "capacity");
        int days = ScheduleGridSupport.clamp(daysPerWeek != null ? daysPerWeek : cfgDays, 1, 7);
        int ppd = ScheduleGridSupport.clamp(periodsPerDay != null ? periodsPerDay : cfgPeriodsPerDay, 1, 20);
        int pps = ScheduleGridSupport.clamp(periodsPerSession != null ? periodsPerSession : cfgPeriodsPerSession, 1, ppd);
        int weeks = ScheduleGridSupport.clamp(totalWeeks != null ? totalWeeks : cfgWeeks, 1, 60);
        result.put("daysPerWeek", days);
        result.put("periodsPerDay", ppd);
        result.put("periodsPerSession", pps);
        result.put("totalWeeks", weeks);

        List<ScheduleCandidate> candidates = courseOfferingMapper.selectOfferingsToSchedule(semesterId);
        if (candidates == null || candidates.isEmpty())
        {
            result.put("totalCandidates", 0);
            result.put("scheduledOfferings", 0);
            result.put("failedOfferings", 0);
            result.put("totalSessions", 0);
            result.put("items", new ArrayList<>());
            result.put("failReasons", new ArrayList<>());
            result.put("dryRun", dryRun);
            result.put("message", "没有需要自动排课的开课（已确认且尚无排课记录）");
            return result;
        }

        List<SchedulableClassroom> rooms = scheduleMapper.selectSchedulableClassrooms();
        if (rooms == null || rooms.isEmpty())
        {
            List<String> fr = new ArrayList<>();
            fr.add("无可用教室（brm_classroom 无状态正常记录）");
            result.put("totalCandidates", candidates.size());
            result.put("scheduledOfferings", 0);
            result.put("failedOfferings", candidates.size());
            result.put("totalSessions", 0);
            result.put("items", new ArrayList<>());
            result.put("failReasons", fr);
            result.put("dryRun", dryRun);
            result.put("message", "自动排课失败：没有可用教室");
            return result;
        }

        // 占用网格：教室、教师。索引 [day(1..days)][period(1..ppd)]，保守按 (星期,节次) 屏蔽（忽略周次差异以确保零硬冲突）
        Map<Long, boolean[][]> roomGrid = new HashMap<>();
        Map<Long, boolean[][]> teacherGrid = new HashMap<>();
        List<TpmSchedule> existing = scheduleMapper.selectSchedulesBySemester(semesterId);
        if (existing != null)
        {
            for (TpmSchedule s : existing)
            {
                if (s.getWeekDay() == null || s.getStartPeriod() == null || s.getEndPeriod() == null) { continue; }
                int day = s.getWeekDay();
                if (day < 1 || day > days) { continue; }
                int sp = Math.max(1, s.getStartPeriod());
                int ep = Math.min(ppd, s.getEndPeriod());
                if (s.getClassroomId() != null)
                {
                    ScheduleGridSupport.markOccupied(
                            roomGrid.computeIfAbsent(s.getClassroomId(), k -> ScheduleGridSupport.newGrid(days, ppd)),
                            day, sp, ep);
                }
                if (s.getTeacherId() != null)
                {
                    ScheduleGridSupport.markOccupied(
                            teacherGrid.computeIfAbsent(s.getTeacherId(), k -> ScheduleGridSupport.newGrid(days, ppd)),
                            day, sp, ep);
                }
            }
        }

        // F2-1：教师禁排时间片纳入硬约束——将禁排 (星期×节次) 预置到教师占用网格（无记录/查询为空时行为与 T1 一致）
        List<ForbiddenSlot> forbiddenSlots = scheduleMapper.selectForbiddenSlotsBySemester(semesterId);
        if (forbiddenSlots != null && !forbiddenSlots.isEmpty())
        {
            for (ForbiddenSlot fs : forbiddenSlots)
            {
                if (fs.getTeacherId() == null || fs.getWeekDay() == null
                        || fs.getStartPeriod() == null || fs.getEndPeriod() == null) { continue; }
                int day = fs.getWeekDay();
                if (day < 1 || day > days) { continue; }
                int sp = Math.max(1, fs.getStartPeriod());
                int ep = Math.min(ppd, fs.getEndPeriod());
                ScheduleGridSupport.markOccupied(
                        teacherGrid.computeIfAbsent(fs.getTeacherId(), k -> ScheduleGridSupport.newGrid(days, ppd)),
                        day, sp, ep);
            }
        }

        // F2-1：候选排序策略（capacity 保持 SQL 原序即容量降序；受限优先/学时降序在内存重排）
        if ("constrainedFirst".equals(strategy))
        {
            candidates.sort((x, y) ->
            {
                boolean lx = x.getPracticeHours() != null && x.getPracticeHours() > 0;
                boolean ly = y.getPracticeHours() != null && y.getPracticeHours() > 0;
                if (lx != ly) { return lx ? -1 : 1; }
                int cx = x.getMaxStudents() != null ? x.getMaxStudents() : defaultCapacity;
                int cy = y.getMaxStudents() != null ? y.getMaxStudents() : defaultCapacity;
                return Integer.compare(cy, cx);
            });
        }
        else if ("hoursDesc".equals(strategy))
        {
            candidates.sort((x, y) ->
            {
                int hx = x.getTotalHours() != null ? x.getTotalHours() : 0;
                int hy = y.getTotalHours() != null ? y.getTotalHours() : 0;
                return Integer.compare(hy, hx);
            });
        }

        Map<Long, int[]> teacherDayLoad = new HashMap<>();
        List<AutoScheduleItem> items = new ArrayList<>();
        List<String> failReasons = new ArrayList<>();
        int scheduledOfferings = 0;
        int failedOfferings = 0;

        for (ScheduleCandidate c : candidates)
        {
            int reqCap = (c.getMaxStudents() != null && c.getMaxStudents() > 0) ? c.getMaxStudents() : defaultCapacity;
            int weeklyHours = ScheduleGridSupport.deriveWeeklyHours(c, weeks, defaultWeeklyHours);
            int sessions = ScheduleGridSupport.computeSessions(weeklyHours, pps, days);
            boolean needsLab = c.getPracticeHours() != null && c.getPracticeHours() > 0;

            Set<Integer> usedDays = new HashSet<>();
            Long primaryBuilding = null;
            int placed = 0;
            for (int sIdx = 0; sIdx < sessions; sIdx++)
            {
                List<Integer> dayOrder = ScheduleGridSupport.orderDays(days, usedDays, c.getTeacherId(),
                        teacherDayLoad);
                AutoScheduleItem item = null;
                outer:
                for (Integer day : dayOrder)
                {
                    for (int start = 1; start + pps - 1 <= ppd; start++)
                    {
                        int end = start + pps - 1;
                        if (c.getTeacherId() != null
                                && !ScheduleGridSupport.blockFree(teacherGrid.get(c.getTeacherId()), day, start, end))
                        {
                            continue;
                        }
                        SchedulableClassroom best = ScheduleGridSupport.chooseClassroom(rooms, roomGrid, day, start,
                                end, reqCap, needsLab, c.getCampusId(), primaryBuilding);
                        if (best != null)
                        {
                            item = new AutoScheduleItem();
                            item.setOfferingId(c.getOfferingId());
                            item.setCourseName(c.getCourseName());
                            item.setTeacherName(c.getTeacherName());
                            item.setWeekDay(day);
                            item.setStartPeriod(start);
                            item.setEndPeriod(end);
                            item.setStartWeek(1);
                            item.setEndWeek(weeks);
                            item.setClassroomId(best.getClassroomId());
                            item.setClassroomName(best.getClassroomName());
                            item.setNote(ScheduleGridSupport.buildNote(needsLab, best, c.getCampusId(),
                                    primaryBuilding, reqCap));
                            break outer;
                        }
                    }
                }
                if (item == null)
                {
                    break;
                }
                ScheduleGridSupport.markOccupied(
                        roomGrid.computeIfAbsent(item.getClassroomId(), k -> ScheduleGridSupport.newGrid(days, ppd)),
                        item.getWeekDay(), item.getStartPeriod(), item.getEndPeriod());
                if (c.getTeacherId() != null)
                {
                    ScheduleGridSupport.markOccupied(
                            teacherGrid.computeIfAbsent(c.getTeacherId(), k -> ScheduleGridSupport.newGrid(days, ppd)),
                            item.getWeekDay(), item.getStartPeriod(), item.getEndPeriod());
                    teacherDayLoad.computeIfAbsent(c.getTeacherId(), k -> new int[days + 1])[item.getWeekDay()]++;
                }
                usedDays.add(item.getWeekDay());
                if (primaryBuilding == null)
                {
                    SchedulableClassroom r = ScheduleGridSupport.findRoomById(rooms, item.getClassroomId());
                    if (r != null) { primaryBuilding = r.getBuildingId(); }
                }
                items.add(item);
                placed++;
            }

            String label = c.getCourseName() != null ? c.getCourseName() : ("ID" + c.getOfferingId());
            if (placed == 0)
            {
                failedOfferings++;
                failReasons.add(String.format("开课[%s]（需容量%d，%s）：无满足约束的可用时间片/教室",
                        label, reqCap, needsLab ? "实践类" : "理论类"));
            }
            else
            {
                scheduledOfferings++;
                if (placed < sessions)
                {
                    failReasons.add(String.format("开课[%s]：计划%d次/周，实际排入%d次（后续会话无可用时间片）",
                            label, sessions, placed));
                }
            }
        }

        int inserted = 0;
        if (!dryRun)
        {
            inserted = SchedulePersistSupport.insertItems(scheduleMapper, items);
        }

        result.put("totalCandidates", candidates.size());
        result.put("scheduledOfferings", scheduledOfferings);
        result.put("failedOfferings", failedOfferings);
        result.put("totalSessions", items.size());
        result.put("inserted", dryRun ? 0 : inserted);
        result.put("dryRun", dryRun);
        result.put("items", items);
        result.put("failReasons", failReasons);
        result.put("message", String.format("%s：%d个开课待排，成功编排%d个（共%d次课），失败/未满%d个%s",
                dryRun ? "预览" : "自动排课",
                candidates.size(), scheduledOfferings, items.size(), failedOfferings,
                dryRun ? "（未落库）" : ("，已写入" + inserted + "条排课")));
        log.info("T1自动排课：学期={} 候选={} 成功={} 会话={} 失败={} dryRun={}",
                semesterId, candidates.size(), scheduledOfferings, items.size(), failedOfferings, dryRun);
        return result;
    }
}
