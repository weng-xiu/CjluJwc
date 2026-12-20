package com.yu.oa.controller.dto;

import java.io.Serializable;
import java.util.Date;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.yu.oa.domain.OaNoticeDept;

/**
 * 通知公告表单，只声明客户端可写字段。
 *
 * <p>publishStatus 由 insert 置草稿、publish/revoke 两处推进；publisherId/publisherName 由登录态写入；
 * publishTime 在发布时回写；readCount 由 insert 置 0 后随已读回执递增 —— 这些是发布状态机与统计结果，
 * 客户端可写即等于可自行「发布」公告或伪造阅读量，故一律剥离。指定部门范围明细保留（update 按明细重建）。</p>
 */
public class OaNoticeForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 公告ID（编辑时必传） */
    private Long noticeId;

    /** 公告标题 */
    private String noticeTitle;

    /** 公告内容 */
    private String noticeContent;

    /** 公告类型（0通知 1公告 2通报） */
    private String noticeType;

    /** 发布范围（0全体 1指定部门 2指定人员） */
    private String publishScope;

    /** 是否置顶（0否 1是） */
    private String isTop;

    /** 截止时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date endTime;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    /** 指定部门范围 */
    private List<OaNoticeDept> deptList;

    public Long getNoticeId() { return noticeId; }
    public void setNoticeId(Long noticeId) { this.noticeId = noticeId; }

    public String getNoticeTitle() { return noticeTitle; }
    public void setNoticeTitle(String noticeTitle) { this.noticeTitle = noticeTitle; }

    public String getNoticeContent() { return noticeContent; }
    public void setNoticeContent(String noticeContent) { this.noticeContent = noticeContent; }

    public String getNoticeType() { return noticeType; }
    public void setNoticeType(String noticeType) { this.noticeType = noticeType; }

    public String getPublishScope() { return publishScope; }
    public void setPublishScope(String publishScope) { this.publishScope = publishScope; }

    public String getIsTop() { return isTop; }
    public void setIsTop(String isTop) { this.isTop = isTop; }

    public Date getEndTime() { return endTime; }
    public void setEndTime(Date endTime) { this.endTime = endTime; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public List<OaNoticeDept> getDeptList() { return deptList; }
    public void setDeptList(List<OaNoticeDept> deptList) { this.deptList = deptList; }
}
