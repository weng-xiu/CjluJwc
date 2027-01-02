package com.yu.oa.workflow.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;

/**
 * 终止流程实例表单。
 *
 * <p>reason 允许缺省，缺省时由控制器兜底为「管理员终止」，故不加约束。</p>
 */
public class OaInstanceCancelForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 流程实例ID */
    @NotBlank(message = "流程实例ID不能为空")
    private String processInstanceId;

    /** 终止原因 */
    private String reason;

    public String getProcessInstanceId() { return processInstanceId; }
    public void setProcessInstanceId(String processInstanceId) { this.processInstanceId = processInstanceId; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
