package com.yu.system.domain;

/**
 * 待办已办时效聚合（F6）：按业务类型统计已办数量与处理耗时。
 *
 * <p>由 {@code SysTodoMapper.selectCompletedStats} 分组聚合，供服务大厅看板计算
 * 各事项「已办数 / 平均办理时长」。</p>
 */
public class SysTodoCompletedStat
{
    /** 业务类型（sys_todo.business_type） */
    private String businessType;

    /** 已办数量 */
    private int completedCount;

    /** 具备起止时间、可参与耗时计算的已办数量 */
    private int timedCount;

    /** 具备起止时间的已办耗时合计（秒） */
    private long totalSeconds;

    public String getBusinessType() { return businessType; }
    public void setBusinessType(String businessType) { this.businessType = businessType; }
    public int getCompletedCount() { return completedCount; }
    public void setCompletedCount(int completedCount) { this.completedCount = completedCount; }
    public int getTimedCount() { return timedCount; }
    public void setTimedCount(int timedCount) { this.timedCount = timedCount; }
    public long getTotalSeconds() { return totalSeconds; }
    public void setTotalSeconds(long totalSeconds) { this.totalSeconds = totalSeconds; }
}
