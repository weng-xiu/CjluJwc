package com.yu.system.domain;

import com.yu.common.core.domain.base.BaseEntity;

/**
 * 服务大厅好差评记录对象 sys_service_rating（F6）。
 *
 * <p>门户「我的待办」办结后由接收人提交评价，管理端看板汇总平均分与好评率。</p>
 */
public class SysServiceRating extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 评价ID */
    private Long ratingId;

    /** 关联待办ID（sys_todo.todo_id） */
    private Long todoId;

    /** 服务事项编码（sys_todo.business_type） */
    private String businessType;

    /** 关联业务ID（sys_todo.business_id） */
    private Long businessId;

    /** 被评价办理人用户ID（sys_todo.receiver_id） */
    private Long receiverId;

    /** 评价人用户ID */
    private Long raterId;

    /** 评分（1~5，5为非常满意） */
    private Integer score;

    /** 评价内容 */
    private String content;

    public Long getRatingId() { return ratingId; }
    public void setRatingId(Long ratingId) { this.ratingId = ratingId; }
    public Long getTodoId() { return todoId; }
    public void setTodoId(Long todoId) { this.todoId = todoId; }
    public String getBusinessType() { return businessType; }
    public void setBusinessType(String businessType) { this.businessType = businessType; }
    public Long getBusinessId() { return businessId; }
    public void setBusinessId(Long businessId) { this.businessId = businessId; }
    public Long getReceiverId() { return receiverId; }
    public void setReceiverId(Long receiverId) { this.receiverId = receiverId; }
    public Long getRaterId() { return raterId; }
    public void setRaterId(Long raterId) { this.raterId = raterId; }
    public Integer getScore() { return score; }
    public void setScore(Integer score) { this.score = score; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
}
