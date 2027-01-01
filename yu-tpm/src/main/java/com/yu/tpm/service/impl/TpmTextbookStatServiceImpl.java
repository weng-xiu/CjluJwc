package com.yu.tpm.service.impl;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.yu.tpm.mapper.TpmTextbookStatMapper;

/**
 * 教材统计看板Service业务层处理（F9 首期）。
 */
@Service
public class TpmTextbookStatServiceImpl
{
    @Autowired
    private TpmTextbookStatMapper tpmTextbookStatMapper;

    /** 汇总指标：教材种类、选用记录数、已生效选用数、征订册数、领用册数。 */
    public Map<String, Object> summary(Long semesterId)
    {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("textbookCount", tpmTextbookStatMapper.countTextbooks());
        result.put("selectionCount", tpmTextbookStatMapper.countSelections(semesterId, null));
        result.put("effectiveSelectionCount", tpmTextbookStatMapper.countSelections(semesterId,
                TpmTextbookSelectionServiceImpl.STATUS_EFFECTIVE));
        result.put("orderTotal", tpmTextbookStatMapper.sumOrderCount(semesterId));
        result.put("receiveTotal", tpmTextbookStatMapper.sumReceiveQuantity(semesterId));
        return result;
    }

    /** 未选用课程清单：该学期无已生效教材选用的正常课程。 */
    public List<Map<String, Object>> listUnusedCourses(Long semesterId)
    {
        return tpmTextbookStatMapper.selectUnusedCourses(semesterId);
    }
}
