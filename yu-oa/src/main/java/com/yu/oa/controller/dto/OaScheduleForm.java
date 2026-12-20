package com.yu.oa.controller.dto;

import java.io.Serializable;
import java.util.Date;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.yu.oa.domain.OaScheduleShare;

/**
 * 日程安排表单，只声明客户端可写字段。
 *
 * <p>ownerId/ownerName 是「日程归属于谁」，由 insert 按登录态写入，客户端可写即等于可把日程挂到他人名下，
 * 故剥离。scheduleStatus 保留：日程的完成/取消由本人手工维护，insert/update 不做派生；
 * 共享人员明细保留（update 按明细重建）。</p>
 */
public class OaScheduleForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 日程ID（编辑时必传） */
    private Long scheduleId;

    /** 日程标题 */
    private String scheduleTitle;

    /** 日程类型（0个人 1会议 2任务 3提醒） */
    private String scheduleType;

    /** 开始时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date startTime;

    /** 结束时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date endTime;

    /** 是否全天（0否 1是） */
    private String allDay;

    /** 提醒方式（0不提醒 1系统消息 2邮件 3短信） */
    private String remindType;

    /** 提醒时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date remindTime;

    /** 颜色标记 */
    private String color;

    /** 地点 */
    private String location;

    /** 日程内容 */
    private String scheduleContent;

    /** 日程状态（0正常 1已完成 2已取消） */
    private String scheduleStatus;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    /** 共享人员 */
    private List<OaScheduleShare> shareList;

    public Long getScheduleId() { return scheduleId; }
    public void setScheduleId(Long scheduleId) { this.scheduleId = scheduleId; }

    public String getScheduleTitle() { return scheduleTitle; }
    public void setScheduleTitle(String scheduleTitle) { this.scheduleTitle = scheduleTitle; }

    public String getScheduleType() { return scheduleType; }
    public void setScheduleType(String scheduleType) { this.scheduleType = scheduleType; }

    public Date getStartTime() { return startTime; }
    public void setStartTime(Date startTime) { this.startTime = startTime; }

    public Date getEndTime() { return endTime; }
    public void setEndTime(Date endTime) { this.endTime = endTime; }

    public String getAllDay() { return allDay; }
    public void setAllDay(String allDay) { this.allDay = allDay; }

    public String getRemindType() { return remindType; }
    public void setRemindType(String remindType) { this.remindType = remindType; }

    public Date getRemindTime() { return remindTime; }
    public void setRemindTime(Date remindTime) { this.remindTime = remindTime; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getScheduleContent() { return scheduleContent; }
    public void setScheduleContent(String scheduleContent) { this.scheduleContent = scheduleContent; }

    public String getScheduleStatus() { return scheduleStatus; }
    public void setScheduleStatus(String scheduleStatus) { this.scheduleStatus = scheduleStatus; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public List<OaScheduleShare> getShareList() { return shareList; }
    public void setShareList(List<OaScheduleShare> shareList) { this.shareList = shareList; }
}
