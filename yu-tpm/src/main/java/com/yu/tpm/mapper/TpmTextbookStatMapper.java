package com.yu.tpm.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;

/**
 * 教材统计看板Mapper接口。
 */
public interface TpmTextbookStatMapper
{
    public int countTextbooks();

    public int countSelections(@Param("semesterId") Long semesterId, @Param("status") String status);

    public int sumOrderCount(@Param("semesterId") Long semesterId);

    public int sumReceiveQuantity(@Param("semesterId") Long semesterId);

    public List<Map<String, Object>> selectUnusedCourses(@Param("semesterId") Long semesterId);
}
