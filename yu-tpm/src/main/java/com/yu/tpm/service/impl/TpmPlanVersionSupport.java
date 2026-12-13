package com.yu.tpm.service.impl;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.yu.common.utils.text.StringUtils;
import com.yu.tpm.domain.TpmTrainingPlan;
import com.yu.tpm.mapper.TpmTrainingPlanMapper;

/**
 * 培养方案版本号推导（A-9：从 {@link TpmTrainingPlanServiceImpl} 拆出）。
 *
 * @author yu
 */
final class TpmPlanVersionSupport
{
    private TpmPlanVersionSupport()
    {
    }

    /**
     * T3：取同专业同学年全部方案的版本号（含已废止），用于递推不重复的新版本。
     */
    static String maxVersionOfSiblings(TpmTrainingPlanMapper mapper, TpmTrainingPlan src)
    {
        String max = src.getVersion();
        if (src.getMajorId() == null)
        {
            return max;
        }
        TpmTrainingPlan query = new TpmTrainingPlan();
        query.setMajorId(src.getMajorId());
        query.setPlanYear(src.getPlanYear());
        List<TpmTrainingPlan> siblings = mapper.selectTpmTrainingPlanList(query);
        if (siblings != null)
        {
            for (TpmTrainingPlan sibling : siblings)
            {
                if (versionNumber(sibling.getVersion()) > versionNumber(max))
                {
                    max = sibling.getVersion();
                }
            }
        }
        return max;
    }

    /**
     * T3：解析 Vn 格式版本号的数字部分，非法/空返回 -1。
     */
    static int versionNumber(String version)
    {
        if (StringUtils.isBlank(version))
        {
            return -1;
        }
        Matcher matcher = Pattern.compile("^\\s*[Vv](\\d+)\\s*$").matcher(version);
        return matcher.matches() ? Integer.parseInt(matcher.group(1)) : -1;
    }

    /**
     * T3：版本号递增：V1 -> V2；无版本或非 V 格式时回退为 V1。
     */
    static String nextVersion(String version)
    {
        int num = versionNumber(version);
        if (num >= 0)
        {
            return "V" + (num + 1);
        }
        return "V1";
    }
}
