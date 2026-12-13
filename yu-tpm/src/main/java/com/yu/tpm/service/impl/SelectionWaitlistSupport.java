package com.yu.tpm.service.impl;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.yu.common.core.cache.SelectionCacheManager;
import com.yu.tpm.domain.TpmCourseOffering;
import com.yu.tpm.domain.TpmSelectionEnrollment;
import com.yu.tpm.mapper.TpmCourseOfferingMapper;
import com.yu.tpm.mapper.TpmSelectionEnrollmentMapper;

/**
 * 候补递补（A-9：从 {@link TpmSelectionEnrollmentServiceImpl} 拆出）。
 *
 * @author yu
 */
final class SelectionWaitlistSupport
{
    private SelectionWaitlistSupport()
    {
    }

    /**
     * T6：候补递补。当中签人数低于容量时，按候补排名顺序将落选学生递补为中签。
     * T-3：递补前先做一次 DB 条件更新占名额（occupySeat），占到才改记录；占不到说明名额被并发抢走，
     * 立即停止递补（剩余候补等下一次触发），不会出现“记录已递补、名额没占到”的越界。
     */
    static Map<String, Object> promoteWaitlist(TpmSelectionEnrollmentMapper enrollmentMapper,
            TpmCourseOfferingMapper offeringMapper, SelectionCacheManager cacheManager, Long offeringId)
    {
        Map<String, Object> result = new HashMap<>();
        TpmCourseOffering offering = offeringMapper.selectTpmCourseOfferingByOfferingId(offeringId);
        if (offering == null || offering.getMaxStudents() == null)
        {
            result.put("promoted", 0);
            result.put("message", "开课不存在或容量未配置");
            return result;
        }
        int maxCapacity = offering.getMaxStudents();
        int admitted = enrollmentMapper.countAdmittedByOffering(offeringId);
        int free = maxCapacity - admitted;
        if (free <= 0)
        {
            result.put("promoted", 0);
            result.put("admitted", admitted);
            result.put("capacity", maxCapacity);
            result.put("message", "无空余容量，无需递补");
            return result;
        }
        List<TpmSelectionEnrollment> waitlist = enrollmentMapper.selectWaitlistByOffering(offeringId);
        if (waitlist == null || waitlist.isEmpty())
        {
            result.put("promoted", 0);
            result.put("admitted", admitted);
            result.put("capacity", maxCapacity);
            result.put("message", "无候补学生");
            return result;
        }
        int promoted = 0;
        Date now = new Date();
        for (TpmSelectionEnrollment e : waitlist)
        {
            if (promoted >= free)
            {
                break;
            }
            // 先占名额再改记录：占不到（返回 0）说明并发请求已把这批空位吃掉，本轮到此为止
            if (offeringMapper.occupySeat(offeringId) == 0)
            {
                break;
            }
            // T-3 并发收口：递补本身也是条件迁移（仅 result_status='2' 可升）。
            // 两个并发退课会各自触发一次本方法，同一条候补行只应该被递补一次；
            // 改不到说明该行已被另一路抢先递补/退掉，刚占到的名额必须当场归还，否则空位永久消失。
            if (enrollmentMapper.promoteFromWaitlist(e.getEnrollId(), now) == 0)
            {
                offeringMapper.releaseSeat(offeringId);
                break;
            }
            cacheManager.clearStudentCache(e.getStudentId(), e.getRoundId());
            promoted++;
        }
        result.put("promoted", promoted);
        result.put("admitted", admitted + promoted);
        result.put("capacity", maxCapacity);
        result.put("message", String.format("候补递补完成：本次递补%d人，累计中签%d人（容量%d）", promoted, admitted + promoted, maxCapacity));
        return result;
    }
}
