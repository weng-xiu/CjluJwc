package com.yu.oa.workflow.controller.dto;

import java.io.Serializable;

/**
 * 收回委托表单。仅携带说明，整个 body 可缺省。
 */
public class OaReclaimForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 收回说明 */
    private String reason;

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
