package com.yu.oa.controller.dto;

import java.io.Serializable;

/**
 * 会议纪要表单，只声明客户端可写字段。
 *
 * <p>纪要按 meetingId 定位（存在则更新、不存在则新增），minutesId 由服务端回填；
 * recorderId/recorderName 是记录人留痕，由登录态写入。以上字段客户端可写即等于可改写记录人与纪要归属。</p>
 */
public class OaMeetingMinutesForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 会议ID */
    private Long meetingId;

    /** 纪要内容 */
    private String content;

    /** 下发状态（0未下发 1已下发） */
    private String issueStatus;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getMeetingId() { return meetingId; }
    public void setMeetingId(Long meetingId) { this.meetingId = meetingId; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getIssueStatus() { return issueStatus; }
    public void setIssueStatus(String issueStatus) { this.issueStatus = issueStatus; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
