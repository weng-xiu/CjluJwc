package com.yu.oa.workflow.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;

/**
 * 转办任务表单。newAssignee 是转办目标，缺失会让任务无人承接，必须显式校验。
 */
public class OaTaskTransferForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 新办理人账号 */
    @NotBlank(message = "转办办理人不能为空")
    private String newAssignee;

    /** 转办说明 */
    private String comment;

    public String getNewAssignee() { return newAssignee; }
    public void setNewAssignee(String newAssignee) { this.newAssignee = newAssignee; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
}
