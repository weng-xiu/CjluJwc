package com.yu.oa.facade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.oa.mapper.OaTaskRecordMapper;

/**
 * F6 OA 审批时效统计门面测试：派生指标（平均办理时长、退回率）计算与空数据兜底。
 */
@ExtendWith(MockitoExtension.class)
class OaStatFacadeImplTest
{
    @Mock
    private OaTaskRecordMapper oaTaskRecordMapper;

    @InjectMocks
    private OaStatFacadeImpl facade;

    @Test
    @DisplayName("按通过/驳回裁决计算退回率与平均办理时长")
    void computesAverageAndReturnRate()
    {
        OaTaskStatVo raw = new OaTaskStatVo();
        raw.setTotal(12);
        raw.setPassed(7);
        raw.setRejected(3);
        raw.setTimedCount(4);
        raw.setTotalSeconds(14_400L);
        when(oaTaskRecordMapper.selectTaskStat()).thenReturn(raw);

        OaTaskStatVo stat = facade.selectTaskStat();

        assertEquals(12, stat.getTotal());
        assertEquals(1.0D, stat.getAvgHandleHours(), 0.001D);
        assertEquals(30.0D, stat.getReturnRate(), 0.001D);
    }

    @Test
    @DisplayName("无任务记录时各派生指标为 0")
    void emptyStatReturnsZero()
    {
        when(oaTaskRecordMapper.selectTaskStat()).thenReturn(null);

        OaTaskStatVo stat = facade.selectTaskStat();

        assertEquals(0, stat.getTotal());
        assertEquals(0D, stat.getAvgHandleHours(), 0.001D);
        assertEquals(0D, stat.getReturnRate(), 0.001D);
    }
}
