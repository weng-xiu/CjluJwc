package com.yu.portal.controller.dto;

import java.io.Serializable;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 门户轮播表单，只声明客户端可写字段。
 *
 * <p>PortalBannerMapper 的 insert/update 只写 title/imageUrl/linkUrl/sortOrder/isActive/
 * startTime/endTime 与审计列，故表单只需这七个业务字段；
 * bannerId 为编辑主键，createBy/createTime/updateBy/updateTime/params/searchValue 来自
 * BaseEntity，由服务端审计与数据权限填充。
 * startTime/endTime 的 @JsonFormat 与实体一致（全局 date-format 为 yyyy-MM-dd HH:mm:ss），
 * 必须保留以免前端时间反序列化失败。</p>
 */
public class PortalBannerForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 轮播ID（编辑时必传） */
    private Long bannerId;

    /** 标题 */
    @NotBlank(message = "标题不能为空")
    @Size(min = 0, max = 200, message = "标题长度不能超过200个字符")
    private String title;

    /** 图片URL */
    @NotBlank(message = "图片URL不能为空")
    @Size(min = 0, max = 500, message = "图片URL长度不能超过500个字符")
    private String imageUrl;

    /** 点击跳转链接 */
    @Size(min = 0, max = 500, message = "跳转链接长度不能超过500个字符")
    private String linkUrl;

    /** 排序 */
    private Integer sortOrder;

    /** 是否激活(0否 1是) */
    private String isActive;

    /** 开始时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date startTime;

    /** 结束时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date endTime;

    public Long getBannerId() { return bannerId; }
    public void setBannerId(Long bannerId) { this.bannerId = bannerId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getLinkUrl() { return linkUrl; }
    public void setLinkUrl(String linkUrl) { this.linkUrl = linkUrl; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public String getIsActive() { return isActive; }
    public void setIsActive(String isActive) { this.isActive = isActive; }

    public Date getStartTime() { return startTime; }
    public void setStartTime(Date startTime) { this.startTime = startTime; }

    public Date getEndTime() { return endTime; }
    public void setEndTime(Date endTime) { this.endTime = endTime; }
}
