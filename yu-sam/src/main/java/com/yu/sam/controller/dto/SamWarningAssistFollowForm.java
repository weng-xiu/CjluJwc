package com.yu.sam.controller.dto;

import java.io.Serializable;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * 帮扶跟踪记录登记表单，只声明客户端可写字段。
 *
 * <p>assistId 取自路径变量，operatorId/operatorName/createBy 由控制器按登录态回填，
 * recordId 由数据库生成，followTime 为空时由 follow 兜底为当前时间。以上字段都不需要客户端提交。</p>
 */
public class SamWarningAssistFollowForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 跟踪方式（0面谈 1电话 2线上 3家访） */
    private String followType;

    /** 跟踪内容 */
    private String followContent;

    /** 跟踪时间（留空取当前时间） */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date followTime;

    public String getFollowType() { return followType; }
    public void setFollowType(String followType) { this.followType = followType; }

    public String getFollowContent() { return followContent; }
    public void setFollowContent(String followContent) { this.followContent = followContent; }

    public Date getFollowTime() { return followTime; }
    public void setFollowTime(Date followTime) { this.followTime = followTime; }
}
