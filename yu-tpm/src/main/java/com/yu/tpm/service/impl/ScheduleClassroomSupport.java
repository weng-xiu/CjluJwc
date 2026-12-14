package com.yu.tpm.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.yu.brm.domain.BrmClassroom;
import com.yu.brm.facade.BrmCollaborationFacade;
import com.yu.common.utils.schedule.TimeSlotUtils;
import com.yu.tpm.domain.TpmSchedule;
import com.yu.tpm.domain.dto.AvailableClassroom;
import com.yu.tpm.mapper.TpmScheduleMapper;

/**
 * 教室可用性判定与贪心分配（A-9：从 {@link ScheduleOptimizationServiceImpl} 拆出）。
 *
 * @author yu
 */
final class ScheduleClassroomSupport
{
    private static final Logger log = LoggerFactory.getLogger(ScheduleClassroomSupport.class);

    private ScheduleClassroomSupport()
    {
    }

    /**
     * 检查指定教室在某时间段是否可用
     */
    static boolean canAssignClassroom(TpmScheduleMapper scheduleMapper, Long classroomId, Integer weekDay,
            Integer startPeriod, Integer endPeriod, Integer startWeek, Integer endWeek)
    {
        // 查询该教室在同一星期几且节次有重叠的排课
        List<TpmSchedule> existing = scheduleMapper.selectByClassroomAndTime(classroomId, weekDay, startPeriod,
                endPeriod);
        if (existing == null || existing.isEmpty())
        {
            return true;
        }
        // 逐条检测周次是否也冲突
        for (TpmSchedule s : existing)
        {
            if (TimeSlotUtils.hasWeeksOverlap(startWeek, endWeek, s.getStartWeek(), s.getEndWeek()))
            {
                return false;
            }
        }
        return true;
    }

    /**
     * 查询满足条件的可用教室列表
     * 1. 查询容量>=minCapacity的所有教室（从BrmClassroom）
     * 2. 对每个教室检查该时间段是否可用
     * 3. 返回可用教室列表
     */
    static List<AvailableClassroom> findAvailableClassrooms(TpmScheduleMapper scheduleMapper,
            BrmCollaborationFacade classroomService, Integer minCapacity, Integer weekDay, Integer startPeriod,
            Integer endPeriod, Integer startWeek, Integer endWeek)
    {
        // 查询满足容量的教室（按容量升序，便于最佳适配）
        List<BrmClassroom> classrooms = classroomService.selectClassroomsByMinCapacity(minCapacity);
        List<AvailableClassroom> available = new ArrayList<>();
        for (BrmClassroom cr : classrooms)
        {
            if (canAssignClassroom(scheduleMapper, cr.getClassroomId(), weekDay, startPeriod, endPeriod, startWeek,
                    endWeek))
            {
                AvailableClassroom ac = new AvailableClassroom();
                ac.setClassroomId(cr.getClassroomId());
                ac.setClassroomName(cr.getClassroomName());
                ac.setBuildingName(cr.getBuildingName());
                ac.setCapacity(cr.getCapacity());
                ac.setClassroomTypeName(cr.getTypeName());
                available.add(ac);
            }
        }
        return available;
    }

    /**
     * 自动分配教室（贪心算法：为未排教室的开课分配最佳教室）
     * 1. 查询该学期未分配教室的排课记录（classroomId为空）
     * 2. 按课程人数从大到小排序（贪心：大课优先）——SQL已按max_students DESC排序
     * 3. 对每条排课，查找满足容量且时间可用的最小教室（最佳适配）
     * 4. 分配教室，更新排课记录
     * 5. 返回分配结果统计（成功数/失败数/失败原因）
     */
    static Map<String, Object> autoAssignClassrooms(TpmScheduleMapper scheduleMapper,
            BrmCollaborationFacade classroomService, Long semesterId, int defaultCapacity)
    {
        Map<String, Object> result = new HashMap<>();
        List<String> failReasons = new ArrayList<>();
        int successCount = 0;
        int failCount = 0;

        // 查询未分配教室的排课（已按max_students降序）
        List<TpmSchedule> unassigned = scheduleMapper.selectUnassignedSchedules(semesterId);
        if (unassigned == null || unassigned.isEmpty())
        {
            result.put("successCount", 0);
            result.put("failCount", 0);
            result.put("message", "没有未分配教室的排课记录");
            return result;
        }

        log.info("开始自动分配教室，共{}条未分配排课", unassigned.size());

        for (TpmSchedule schedule : unassigned)
        {
            // 获取所需容量（取开课的maxStudents，无则默认30）
            int requiredCapacity = (schedule.getMaxStudents() != null) ? schedule.getMaxStudents() : defaultCapacity;

            // 查找满足容量且时间可用的教室
            List<AvailableClassroom> available = findAvailableClassrooms(scheduleMapper, classroomService,
                    requiredCapacity,
                    schedule.getWeekDay(), schedule.getStartPeriod(), schedule.getEndPeriod(),
                    schedule.getStartWeek(), schedule.getEndWeek());

            if (available.isEmpty())
            {
                failCount++;
                String reason = String.format("排课ID[%d]（%s）：无满足容量>= %d且时间可用的教室",
                        schedule.getScheduleId(),
                        schedule.getCourseName() != null ? schedule.getCourseName() : "未知",
                        requiredCapacity);
                failReasons.add(reason);
                log.warn(reason);
                continue;
            }

            // 最佳适配：选择容量最小的可用教室（available已按容量升序）
            AvailableClassroom bestClassroom = available.get(0);

            // 分配教室，更新排课记录
            TpmSchedule update = new TpmSchedule();
            update.setScheduleId(schedule.getScheduleId());
            update.setClassroomId(bestClassroom.getClassroomId());
            update.setScheduleType("auto");
            scheduleMapper.updateTpmSchedule(update);

            successCount++;
            log.info("排课ID[{}] 分配教室：{}（容量{}）",
                    schedule.getScheduleId(), bestClassroom.getClassroomName(), bestClassroom.getCapacity());
        }

        result.put("successCount", successCount);
        result.put("failCount", failCount);
        result.put("totalCount", unassigned.size());
        result.put("failReasons", failReasons);
        result.put("message", String.format("自动分配完成：成功%d条，失败%d条", successCount, failCount));

        log.info("自动分配教室完成：成功{}，失败{}，共{}", successCount, failCount, unassigned.size());
        return result;
    }
}
