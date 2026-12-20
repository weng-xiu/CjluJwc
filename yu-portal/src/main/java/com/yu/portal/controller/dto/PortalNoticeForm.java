package com.yu.portal.controller.dto;

import java.io.Serializable;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 教务通知表单，只声明客户端可写字段。
 *
 * <p>教务通知没有独立的「发布/审核」端点，发布状态、发布日期与浏览量都是后台编辑表单直接录入的
 * 业务字段（insert/update 均落库），剥离会让页面上的下拉与日期静默失效，故保留；
 * createBy/createTime/updateBy/updateTime/params/searchValue 来自 BaseEntity，
 * 由服务端审计与数据权限填充（列表 SQL 引用了 ${params.dataScope}，必须留在服务端）。
 * publishDate 的 @JsonFormat(yyyy-MM-dd) 与实体一致，必须保留 —— 全局 date-format 是
 * yyyy-MM-dd HH:mm:ss，缺了它前端提交的纯日期无法反序列化。校验注解与实体 getter 一致。</p>
 */
public class PortalNoticeForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 通知ID（编辑时必传） */
    private Long noticeId;

    /** 通知标题 */
    @NotBlank(message = "通知标题不能为空")
    @Size(min = 0, max = 200, message = "通知标题长度不能超过200个字符")
    private String noticeTitle;

    /** 通知类型（1选课通知 2考试通知 3学籍通知 4综合通知） */
    @NotBlank(message = "通知类型不能为空")
    @Size(min = 0, max = 1, message = "通知类型长度不能超过1个字符")
    private String noticeType;

    /** 通知内容 */
    private String noticeContent;

    /** 发布部门ID */
    private Long publishDeptId;

    /** 发布部门名称 */
    private String publishDeptName;

    /** 发布状态（0草稿 1已发布 2已撤回） */
    @NotBlank(message = "发布状态不能为空")
    @Size(min = 0, max = 1, message = "发布状态长度不能超过1个字符")
    private String publishStatus;

    /** 发布日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date publishDate;

    /** 目标角色（0所有人 1学生 2教师） */
    @NotBlank(message = "目标角色不能为空")
    @Size(min = 0, max = 1, message = "目标角色长度不能超过1个字符")
    private String targetRole;

    /** 是否置顶（0否 1是） */
    @NotBlank(message = "是否置顶不能为空")
    @Size(min = 0, max = 1, message = "是否置顶长度不能超过1个字符")
    private String isTop;

    /** 浏览次数 */
    private Integer viewCount;

    /** 状态（0正常 1停用） */
    @Size(min = 0, max = 1, message = "状态长度不能超过1个字符")
    private String status;

    /** 备注 */
    private String remark;

    public Long getNoticeId() { return noticeId; }
    public void setNoticeId(Long noticeId) { this.noticeId = noticeId; }

    public String getNoticeTitle() { return noticeTitle; }
    public void setNoticeTitle(String noticeTitle) { this.noticeTitle = noticeTitle; }

    public String getNoticeType() { return noticeType; }
    public void setNoticeType(String noticeType) { this.noticeType = noticeType; }

    public String getNoticeContent() { return noticeContent; }
    public void setNoticeContent(String noticeContent) { this.noticeContent = noticeContent; }

    public Long getPublishDeptId() { return publishDeptId; }
    public void setPublishDeptId(Long publishDeptId) { this.publishDeptId = publishDeptId; }

    public String getPublishDeptName() { return publishDeptName; }
    public void setPublishDeptName(String publishDeptName) { this.publishDeptName = publishDeptName; }

    public String getPublishStatus() { return publishStatus; }
    public void setPublishStatus(String publishStatus) { this.publishStatus = publishStatus; }

    public Date getPublishDate() { return publishDate; }
    public void setPublishDate(Date publishDate) { this.publishDate = publishDate; }

    public String getTargetRole() { return targetRole; }
    public void setTargetRole(String targetRole) { this.targetRole = targetRole; }

    public String getIsTop() { return isTop; }
    public void setIsTop(String isTop) { this.isTop = isTop; }

    public Integer getViewCount() { return viewCount; }
    public void setViewCount(Integer viewCount) { this.viewCount = viewCount; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
