package com.yu.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.yu.system.domain.SysServiceRating;
import com.yu.system.servicedesk.ServiceRatingStatVo;

/**
 * 服务大厅好差评记录 Mapper（F6）。
 */
public interface SysServiceRatingMapper
{
    /** 新增评价 */
    int insertRating(SysServiceRating rating);

    /** 查询某待办某评价人的评价记录（防重复提交） */
    SysServiceRating selectByTodoAndRater(@Param("todoId") Long todoId, @Param("raterId") Long raterId);

    /** 查询某评价人已评价的待办 ID 列表 */
    List<Long> selectRatedTodoIds(@Param("raterId") Long raterId);

    /** 汇总有效评价总数、好评数与评分合计 */
    ServiceRatingStatVo selectStat();
}
