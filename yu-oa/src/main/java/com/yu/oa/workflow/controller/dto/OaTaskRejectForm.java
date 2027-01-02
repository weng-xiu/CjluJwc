package com.yu.oa.workflow.controller.dto;

import java.io.Serializable;

/**
 * 驳回任务表单。驳回意见允许缺省，故 body 整体可选、comment 不加约束。
 */
public class OaTaskRejectForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 驳回意见 */
    private String comment;

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
}
