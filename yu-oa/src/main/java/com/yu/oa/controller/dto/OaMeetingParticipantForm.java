package com.yu.oa.controller.dto;

import java.io.Serializable;

/**
 * 参会状态更新表单，只声明客户端可写字段。
 *
 * <p>本端点只承担「改出席状态」：signStatus/signTime 由签到动作 signMeeting 写、meetingId 在建会时回填；
 * userId/userName/deptName 是参会人身份与部门展示信息。这些字段客户端可写即等于可代他人签到或篡改参会人。</p>
 */
public class OaMeetingParticipantForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 参会ID */
    private Long participantId;

    /** 出席状态（0待确认 1参加 2不参加 3待定） */
    private String attendStatus;

    public Long getParticipantId() { return participantId; }
    public void setParticipantId(Long participantId) { this.participantId = participantId; }

    public String getAttendStatus() { return attendStatus; }
    public void setAttendStatus(String attendStatus) { this.attendStatus = attendStatus; }
}
