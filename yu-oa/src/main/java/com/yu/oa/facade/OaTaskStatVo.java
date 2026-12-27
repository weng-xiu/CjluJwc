package com.yu.oa.facade;

import com.fasterxml.jackson.annotation.JsonIgnore;

/**
 * OA 审批任务时效统计视图（F6）。
 *
 * <p>从 {@code oa_task_record} 聚合：已办理任务总数、通过/驳回数、平均办理时长与退回率。
 * 退回率口径为「驳回数 / (通过数 + 驳回数)」，不含转办、会签、撤销等非裁决动作。</p>
 */
public class OaTaskStatVo
{
    /** 任务记录总数 */
    private int total;

    /** 通过数（action_type=0） */
    private int passed;

    /** 驳回数（action_type=1） */
    private int rejected;

    /** 具备起止时间的已裁决任务数（内部聚合原始值，不对外输出） */
    @JsonIgnore
    private int timedCount;

    /** 具备起止时间的已裁决任务耗时合计（秒，内部聚合原始值，不对外输出） */
    @JsonIgnore
    private long totalSeconds;

    /** 平均办理时长（小时，保留 2 位小数） */
    private double avgHandleHours;

    /** 退回率（百分比，保留 2 位小数） */
    private double returnRate;

    public int getTotal() { return total; }
    public void setTotal(int total) { this.total = total; }
    public int getPassed() { return passed; }
    public void setPassed(int passed) { this.passed = passed; }
    public int getRejected() { return rejected; }
    public void setRejected(int rejected) { this.rejected = rejected; }
    public int getTimedCount() { return timedCount; }
    public void setTimedCount(int timedCount) { this.timedCount = timedCount; }
    public long getTotalSeconds() { return totalSeconds; }
    public void setTotalSeconds(long totalSeconds) { this.totalSeconds = totalSeconds; }
    public double getAvgHandleHours() { return avgHandleHours; }
    public void setAvgHandleHours(double avgHandleHours) { this.avgHandleHours = avgHandleHours; }
    public double getReturnRate() { return returnRate; }
    public void setReturnRate(double returnRate) { this.returnRate = returnRate; }
}
