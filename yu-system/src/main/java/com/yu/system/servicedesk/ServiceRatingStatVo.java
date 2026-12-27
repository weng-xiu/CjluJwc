package com.yu.system.servicedesk;

import com.fasterxml.jackson.annotation.JsonIgnore;

/**
 * 服务大厅好差评统计视图（F6）。
 *
 * <p>汇总全部有效评价的总数、平均分（1~5）与好评率（评分 ≥ 4 的占比，百分比）。</p>
 */
public class ServiceRatingStatVo
{
    /** 有效评价总数 */
    private int total;

    /** 好评数（评分 ≥ 4） */
    private int goodCount;

    /** 评分合计（内部聚合原始值，不对外输出） */
    @JsonIgnore
    private long totalScore;

    /** 平均分（1~5，保留 2 位小数） */
    private double avgScore;

    /** 好评率（百分比，保留 2 位小数） */
    private double goodRate;

    public int getTotal() { return total; }
    public void setTotal(int total) { this.total = total; }
    public int getGoodCount() { return goodCount; }
    public void setGoodCount(int goodCount) { this.goodCount = goodCount; }
    public long getTotalScore() { return totalScore; }
    public void setTotalScore(long totalScore) { this.totalScore = totalScore; }
    public double getAvgScore() { return avgScore; }
    public void setAvgScore(double avgScore) { this.avgScore = avgScore; }
    public double getGoodRate() { return goodRate; }
    public void setGoodRate(double goodRate) { this.goodRate = goodRate; }
}
