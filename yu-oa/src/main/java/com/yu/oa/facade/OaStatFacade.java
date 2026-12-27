package com.yu.oa.facade;

/**
 * OA 审批时效统计门面（F6）。
 *
 * <p>服务大厅看板需要 OA 审批任务的平均办理时长与退回率；跨模块只能通过本门面读取，
 * 不直接依赖 OA 的 Mapper / Service 实现。</p>
 */
public interface OaStatFacade
{
    /**
     * 查询 OA 审批任务时效统计。
     *
     * @return 统计视图（无数据时各字段为 0）
     */
    OaTaskStatVo selectTaskStat();
}
