package com.yu.tpm.service.impl;

import java.util.List;

import com.yu.common.utils.date.DateUtils;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.tpm.domain.TpmSchedule;
import com.yu.tpm.domain.dto.AutoScheduleItem;
import com.yu.tpm.mapper.TpmScheduleMapper;

/**
 * 排课结果落库与操作人解析（A-9：从 {@link ScheduleOptimizationServiceImpl} 拆出）。
 *
 * @author yu
 */
final class SchedulePersistSupport
{
    private SchedulePersistSupport()
    {
    }

    /** 将自动编排明细批量落库为排课记录，返回实际写入条数 */
    static int insertItems(TpmScheduleMapper scheduleMapper, List<AutoScheduleItem> items)
    {
        String op = safeUsername();
        int inserted = 0;
        for (AutoScheduleItem it : items)
        {
            TpmSchedule tpmSchedule = new TpmSchedule();
            tpmSchedule.setOfferingId(it.getOfferingId());
            tpmSchedule.setClassroomId(it.getClassroomId());
            tpmSchedule.setWeekDay(it.getWeekDay());
            tpmSchedule.setStartPeriod(it.getStartPeriod());
            tpmSchedule.setEndPeriod(it.getEndPeriod());
            tpmSchedule.setStartWeek(it.getStartWeek());
            tpmSchedule.setEndWeek(it.getEndWeek());
            tpmSchedule.setScheduleType("auto");
            tpmSchedule.setStatus("0");
            tpmSchedule.setCreateBy(op);
            tpmSchedule.setCreateTime(DateUtils.getNowDate());
            inserted += scheduleMapper.insertTpmSchedule(tpmSchedule);
        }
        return inserted;
    }

    /** 取当前登录用户名；系统任务无上下文时回退 system（审计约定） */
    static String safeUsername()
    {
        try
        {
            return SecurityUtils.getUsername();
        }
        catch (Exception e)
        {
            // empty-catch-ok: 系统任务无登录上下文时按审计约定回退 system
            return "system";
        }
    }
}
