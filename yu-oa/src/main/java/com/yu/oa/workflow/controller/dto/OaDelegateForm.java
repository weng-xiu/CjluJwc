package com.yu.oa.workflow.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;

/**
 * 委托代办表单。handler 为受托人账号，缺失会让任务移交落空，必须显式校验。
 */
public class OaDelegateForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 受托人账号 */
    @NotBlank(message = "委托办理人不能为空")
    private String handler;

    /** 委托说明 */
    private String reason;

    public String getHandler() { return handler; }
    public void setHandler(String handler) { this.handler = handler; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
