package com.yu.portal.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 门户文章表单，只声明客户端可写字段。
 *
 * <p>publishStatus/publishDate 是发布审批状态机的结果：submitForReview 置 1、
 * approveArticle 置 2 并盖发布日期、rejectArticle 置回 0、withdrawArticle 置 3，
 * 各步都有前置状态校验；客户端可写即等于跳过审核直接发布或伪造发布日期。
 * reviewerId/reviewComment/reviewTime 是审核留痕，由 approveArticle/rejectArticle 取登录态写入，
 * 客户端可写即等于伪造审核人；viewCount 只能由 incrementViewCount 递增，可写即覆盖浏览量。
 * columnName/columnCode 是联表展示字段，insert/update 都不写；
 * 审计四列与 params/searchValue 来自 BaseEntity。校验注解与实体 getter 一致（title 必填）。</p>
 */
public class PortalArticleForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 文章ID（编辑时必传） */
    private Long articleId;

    /** 所属栏目ID */
    private Long columnId;

    /** 文章标题 */
    @NotBlank(message = "文章标题不能为空")
    @Size(min = 0, max = 200, message = "文章标题长度不能超过200个字符")
    private String title;

    /** 摘要 */
    @Size(min = 0, max = 500, message = "摘要长度不能超过500个字符")
    private String summary;

    /** 文章内容(富文本) */
    private String content;

    /** 封面图URL */
    @Size(min = 0, max = 500, message = "封面图URL长度不能超过500个字符")
    private String coverUrl;

    /** 来源 */
    @Size(min = 0, max = 100, message = "来源长度不能超过100个字符")
    private String source;

    /** 作者 */
    @Size(min = 0, max = 64, message = "作者长度不能超过64个字符")
    private String author;

    /** 是否置顶(0否 1是) */
    private String isTop;

    /** 是否推荐到首页(0否 1是) */
    private String isFeatured;

    /** 备注 */
    private String remark;

    public Long getArticleId() { return articleId; }
    public void setArticleId(Long articleId) { this.articleId = articleId; }

    public Long getColumnId() { return columnId; }
    public void setColumnId(Long columnId) { this.columnId = columnId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getCoverUrl() { return coverUrl; }
    public void setCoverUrl(String coverUrl) { this.coverUrl = coverUrl; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }

    public String getIsTop() { return isTop; }
    public void setIsTop(String isTop) { this.isTop = isTop; }

    public String getIsFeatured() { return isFeatured; }
    public void setIsFeatured(String isFeatured) { this.isFeatured = isFeatured; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
