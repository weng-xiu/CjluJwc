package com.yu.portal.service.impl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.yu.tpm.domain.TpmSelectionEnrollment;
import com.yu.tpm.domain.TpmSelectionRound;
import com.yu.tpm.service.impl.TpmSelectionEnrollmentServiceImpl;
import com.yu.tpm.service.impl.TpmSelectionRoundServiceImpl;

/**
 * 门户 AI 轮次与在册选课查询（A-9：从 {@link PortalAiServiceImpl} 拆出）。
 *
 * @author yu
 */
final class PortalAiSupport
{
    private PortalAiSupport()
    {
    }

    /** 进行中轮次（按开始时间取最近一条） */
    static TpmSelectionRound findOngoingRound(TpmSelectionRoundServiceImpl roundService)
    {
        TpmSelectionRound query = new TpmSelectionRound();
        query.setRoundStatus("1");
        List<TpmSelectionRound> rounds = roundService.selectTpmSelectionRoundList(query);
        if (rounds == null || rounds.isEmpty())
        {
            return null;
        }
        return rounds.get(0);
    }

    /**
     * 本人在该轮次的在册选课（result_status='1'）。
     *
     * <p>V5.27：旧实现用 {@code !"3".equals(...)} 排除退课，但这会把**落选/候补**（result_status='2'，
     * waitlist_rank 非空）也当成已选 —— 学生抽签落选后打开门户，已选清单里出现了没选上的课，
     * 门数与学分余量也被这些课占掉，于是被告知“已达门数上限，请先退课”。在册口径只认 '1'。</p>
     */
    static List<TpmSelectionEnrollment> listSelected(TpmSelectionEnrollmentServiceImpl enrollmentService,
            Long studentId, Long roundId)
    {
        TpmSelectionEnrollment query = new TpmSelectionEnrollment();
        query.setStudentId(studentId);
        query.setRoundId(roundId);
        List<TpmSelectionEnrollment> list = enrollmentService.selectTpmSelectionEnrollmentList(query);
        List<TpmSelectionEnrollment> valid = new ArrayList<>();
        if (list != null)
        {
            for (TpmSelectionEnrollment e : list)
            {
                if ("1".equals(e.getResultStatus()))
                {
                    valid.add(e);
                }
            }
        }
        return valid;
    }

    static Map<String, Object> describeRound(TpmSelectionRound round)
    {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("roundId", round.getRoundId());
        view.put("roundName", round.getRoundName());
        view.put("semesterId", round.getSemesterId());
        view.put("maxCoursesPerStudent", round.getMaxCoursesPerStudent());
        view.put("startTime", round.getStartTime());
        view.put("endTime", round.getEndTime());
        view.put("roundStatus", round.getRoundStatus());
        return view;
    }
}
