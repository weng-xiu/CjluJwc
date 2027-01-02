package com.yu.portal.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.Size;

/**
 * 门户文章审核动作表单（approve/reject），只声明客户端可写字段。
 *
 * <p>审核人 reviewBy 由控制器取登录态、reviewTime 由服务端当前时间、reviewStatus 由状态机置位，
 * 稿件状态 publishStatus 亦由服务端推进 —— 这些都不进表单，否则审核动作可被伪造成他人操作。
 * articleId 走路径变量。reviewComment 对应 oa/portal 文章表 review_comment varchar(500)。</p>
 */
public class PortalArticleReviewForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 审核意见 */
    @Size(max = 500, message = "审核意见长度不能超过500个字符")
    private String reviewComment;

    public String getReviewComment() { return reviewComment; }
    public void setReviewComment(String reviewComment) { this.reviewComment = reviewComment; }
}
