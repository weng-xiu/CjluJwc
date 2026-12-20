package com.yu.oa.controller.dto;

import java.io.Serializable;
import java.util.Date;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.yu.oa.domain.OaMeetingParticipant;

/**
 * 会议表单，只声明客户端可写字段。
 *
 * <p>组织者（organizerId/organizerName）由登录态写入、meetingStatus 由 insert 固定置「未开始」、
 * processInstanceId 为流程留痕，均由服务端维护，客户端可写即等于可伪造组织者与会议状态，故剥离。
 * 参会人明细保留：insert/update 会先删后建地重建参会子表，容量校验也以它计数。</p>
 */
public class OaMeetingForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 会议ID（编辑时必传） */
    private Long meetingId;

    /** 会议主题 */
    private String meetingTheme;

    /** 会议室ID */
    private Long roomId;

    /** 会议室名称 */
    private String roomName;

    /** 开始时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date startTime;

    /** 结束时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date endTime;

    /** 会议类型（0普通会议 1视频会议 2紧急会议） */
    private String meetingType;

    /** 会议内容 */
    private String content;

    /** 附件URL */
    private String attachmentUrl;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    /** 参会人员 */
    private List<OaMeetingParticipant> participantList;

    public Long getMeetingId() { return meetingId; }
    public void setMeetingId(Long meetingId) { this.meetingId = meetingId; }

    public String getMeetingTheme() { return meetingTheme; }
    public void setMeetingTheme(String meetingTheme) { this.meetingTheme = meetingTheme; }

    public Long getRoomId() { return roomId; }
    public void setRoomId(Long roomId) { this.roomId = roomId; }

    public String getRoomName() { return roomName; }
    public void setRoomName(String roomName) { this.roomName = roomName; }

    public Date getStartTime() { return startTime; }
    public void setStartTime(Date startTime) { this.startTime = startTime; }

    public Date getEndTime() { return endTime; }
    public void setEndTime(Date endTime) { this.endTime = endTime; }

    public String getMeetingType() { return meetingType; }
    public void setMeetingType(String meetingType) { this.meetingType = meetingType; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getAttachmentUrl() { return attachmentUrl; }
    public void setAttachmentUrl(String attachmentUrl) { this.attachmentUrl = attachmentUrl; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public List<OaMeetingParticipant> getParticipantList() { return participantList; }
    public void setParticipantList(List<OaMeetingParticipant> participantList) { this.participantList = participantList; }
}
