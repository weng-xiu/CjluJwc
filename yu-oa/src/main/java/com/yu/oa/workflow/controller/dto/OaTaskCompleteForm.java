package com.yu.oa.workflow.controller.dto;

import java.io.Serializable;
import java.util.Map;

/**
 * 完成任务表单。整个请求体可缺省（纯「同意」不留言），故字段全部可选。
 */
public class OaTaskCompleteForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 审批意见 */
    private String comment;

    /** 流程变量，透传给 Flowable */
    private Map<String, Object> variables;

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public Map<String, Object> getVariables() { return variables; }
    public void setVariables(Map<String, Object> variables) { this.variables = variables; }
}
