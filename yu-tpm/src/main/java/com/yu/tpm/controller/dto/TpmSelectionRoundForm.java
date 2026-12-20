package com.yu.tpm.controller.dto;

import java.io.Serializable;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 选课轮次表单，只声明客户端可写字段。
 *
 * <p>lotterySeed/lotteryTime 是抽签执行的审计留痕，由 SelectionLotterySupport 在抽签成功时写入，
 * 客户端可写即等于伪造「抽签已按某种子执行」的证据；
 * semesterName 是联表装配的展示字段、delFlag 由软删接口维护，insert/update 都不写；
 * 审计四列与 params/searchValue 来自 BaseEntity。
 * startTime/endTime/dropAdjustStart/dropAdjustEnd 的 @JsonFormat 与实体一致
 * （全局 date-format 是 yyyy-MM-dd HH:mm:ss），必须保留以免前端时间反序列化失败。</p>
 */
public class TpmSelectionRoundForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 轮次ID（编辑时必传） */
    private Long roundId;

    /** 学期ID */
    @NotNull(message = "学期ID不能为空")
    private Long semesterId;

    /** 轮次名称 */
    @NotBlank(message = "轮次名称不能为空")
    @Size(min = 0, max = 100, message = "轮次名称长度不能超过100个字符")
    private String roundName;

    /** 轮次顺序 */
    private Integer roundOrder;

    /** 开始时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @NotNull(message = "开始时间不能为空")
    private Date startTime;

    /** 结束时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @NotNull(message = "结束时间不能为空")
    private Date endTime;

    /** 每人最多选课门数 */
    private Integer maxCoursesPerStudent;

    /** 轮次状态（0未开始 1进行中 2已结束） */
    private String roundStatus;

    /** 状态（0正常 1停用） */
    private String status;

    /** F2-2 抽签模式（random=公平随机，weighted=志愿优先级权重） */
    private String lotteryMode;

    /** F2-2 是否开放退改选窗口（0否 1是） */
    private String allowDropAdjust;

    /** F2-2 退改选窗口开始时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date dropAdjustStart;

    /** F2-2 退改选窗口结束时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date dropAdjustEnd;

    /** 备注 */
    private String remark;

    public Long getRoundId() { return roundId; }
    public void setRoundId(Long roundId) { this.roundId = roundId; }

    public Long getSemesterId() { return semesterId; }
    public void setSemesterId(Long semesterId) { this.semesterId = semesterId; }

    public String getRoundName() { return roundName; }
    public void setRoundName(String roundName) { this.roundName = roundName; }

    public Integer getRoundOrder() { return roundOrder; }
    public void setRoundOrder(Integer roundOrder) { this.roundOrder = roundOrder; }

    public Date getStartTime() { return startTime; }
    public void setStartTime(Date startTime) { this.startTime = startTime; }

    public Date getEndTime() { return endTime; }
    public void setEndTime(Date endTime) { this.endTime = endTime; }

    public Integer getMaxCoursesPerStudent() { return maxCoursesPerStudent; }
    public void setMaxCoursesPerStudent(Integer maxCoursesPerStudent) { this.maxCoursesPerStudent = maxCoursesPerStudent; }

    public String getRoundStatus() { return roundStatus; }
    public void setRoundStatus(String roundStatus) { this.roundStatus = roundStatus; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getLotteryMode() { return lotteryMode; }
    public void setLotteryMode(String lotteryMode) { this.lotteryMode = lotteryMode; }

    public String getAllowDropAdjust() { return allowDropAdjust; }
    public void setAllowDropAdjust(String allowDropAdjust) { this.allowDropAdjust = allowDropAdjust; }

    public Date getDropAdjustStart() { return dropAdjustStart; }
    public void setDropAdjustStart(Date dropAdjustStart) { this.dropAdjustStart = dropAdjustStart; }

    public Date getDropAdjustEnd() { return dropAdjustEnd; }
    public void setDropAdjustEnd(Date dropAdjustEnd) { this.dropAdjustEnd = dropAdjustEnd; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
