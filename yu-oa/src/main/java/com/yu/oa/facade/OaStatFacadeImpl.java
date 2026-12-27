package com.yu.oa.facade;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.yu.oa.mapper.OaTaskRecordMapper;

/**
 * OA 审批时效统计门面实现（F6）：聚合原始值由 Mapper 查询，派生指标在门面内计算。
 */
@Component
public class OaStatFacadeImpl implements OaStatFacade
{
    @Autowired
    private OaTaskRecordMapper oaTaskRecordMapper;

    @Override
    public OaTaskStatVo selectTaskStat()
    {
        OaTaskStatVo vo = oaTaskRecordMapper.selectTaskStat();
        if (vo == null)
        {
            vo = new OaTaskStatVo();
        }
        int timed = vo.getTimedCount();
        vo.setAvgHandleHours(timed > 0 ? round2((double) vo.getTotalSeconds() / 3600.0D / timed) : 0D);
        int decided = vo.getPassed() + vo.getRejected();
        vo.setReturnRate(decided > 0 ? round2(vo.getRejected() * 100.0D / decided) : 0D);
        return vo;
    }

    private static double round2(double value)
    {
        return Math.round(value * 100.0D) / 100.0D;
    }
}
