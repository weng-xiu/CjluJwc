package com.yu.tpm.service.impl;

import java.util.ArrayList;
import java.util.List;

import com.yu.common.utils.date.DateUtils;
import com.yu.tpm.domain.TpmSelectionEnrollment;
import com.yu.tpm.mapper.TpmCourseOfferingMapper;
import com.yu.tpm.mapper.TpmSelectionEnrollmentMapper;

/**
 * 报名行增删改与占用数重算（A-9：从 {@link TpmSelectionEnrollmentServiceImpl} 拆出）。
 *
 * @author yu
 */
final class SelectionEnrollmentWriteSupport
{
    private SelectionEnrollmentWriteSupport()
    {
    }

    /** 新增报名行并重算占用 */
    static int insert(TpmSelectionEnrollmentMapper enrollmentMapper, TpmCourseOfferingMapper offeringMapper,
            TpmSelectionEnrollment enrollment)
    {
        enrollment.setCreateTime(DateUtils.getNowDate());
        int rows = enrollmentMapper.insertTpmSelectionEnrollment(enrollment);
        // T-3：管理端直接补录报名行不经过 atomic 抢名额路径，按报名表真相重算该开课的占用数
        recountSeats(offeringMapper, enrollment.getCourseOfferingId());
        return rows;
    }

    /** 修改报名行并重算新旧开课占用 */
    static int update(TpmSelectionEnrollmentMapper enrollmentMapper, TpmCourseOfferingMapper offeringMapper,
            TpmSelectionEnrollment enrollment)
    {
        // 改选/改状态可能跨开课，两个开课都要重算（旧开课改前取，删完就查不到了）
        TpmSelectionEnrollment before = enrollment.getEnrollId() == null ? null
                : enrollmentMapper.selectTpmSelectionEnrollmentByEnrollId(enrollment.getEnrollId());
        enrollment.setUpdateTime(DateUtils.getNowDate());
        int rows = enrollmentMapper.updateTpmSelectionEnrollment(enrollment);
        recountSeats(offeringMapper, enrollment.getCourseOfferingId());
        if (before != null)
        {
            recountSeats(offeringMapper, before.getCourseOfferingId());
        }
        return rows;
    }

    /** 删除单条报名行并重算占用 */
    static int deleteById(TpmSelectionEnrollmentMapper enrollmentMapper, TpmCourseOfferingMapper offeringMapper,
            Long enrollId)
    {
        TpmSelectionEnrollment before = enrollmentMapper.selectTpmSelectionEnrollmentByEnrollId(enrollId);
        int rows = enrollmentMapper.deleteTpmSelectionEnrollmentByEnrollId(enrollId);
        if (before != null)
        {
            recountSeats(offeringMapper, before.getCourseOfferingId());
        }
        return rows;
    }

    /** 批量删除报名行并重算占用 */
    static int deleteByIds(TpmSelectionEnrollmentMapper enrollmentMapper, TpmCourseOfferingMapper offeringMapper,
            Long[] enrollIds)
    {
        // 软删后查不到开课ID，先取回再删；管理端批量操作，N 为 UI 勾选行数（个位数）
        List<Long> affectedOfferingIds = new ArrayList<>();
        if (enrollIds != null)
        {
            for (Long enrollId : enrollIds)
            {
                TpmSelectionEnrollment before = enrollmentMapper.selectTpmSelectionEnrollmentByEnrollId(enrollId);
                if (before != null && before.getCourseOfferingId() != null)
                {
                    affectedOfferingIds.add(before.getCourseOfferingId());
                }
            }
        }
        int rows = enrollmentMapper.deleteTpmSelectionEnrollmentByEnrollIds(enrollIds);
        recountSeats(offeringMapper, affectedOfferingIds.toArray(new Long[0]));
        return rows;
    }

    /**
     * T-3：按报名表真相重算若干开课的占用数（幂等）。
     *
     * <p>热路径（选课/退课/改选/递补）用原子增量；管理端直接增删改报名行这类低频路径用重算，
     * 既不会把并发增量覆盖掉，也顺手修正了历史上可能的计数漂移。</p>
     */
    private static void recountSeats(TpmCourseOfferingMapper offeringMapper, Long... offeringIds)
    {
        List<Long> ids = new ArrayList<>();
        for (Long offeringId : offeringIds)
        {
            if (offeringId != null && !ids.contains(offeringId))
            {
                ids.add(offeringId);
            }
        }
        if (!ids.isEmpty())
        {
            offeringMapper.recountEnrolled(ids);
        }
    }
}
