package com.yu.oa.workflow.controller.dto;

import java.io.Serializable;

/**
 * 加签/会签表态表单。agree 缺省视为不通过，由服务层统一判定。
 */
public class OaOpinionForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 是否同意 */
    private Boolean agree;

    /** 表态意见 */
    private String opinion;

    public Boolean getAgree() { return agree; }
    public void setAgree(Boolean agree) { this.agree = agree; }

    public String getOpinion() { return opinion; }
    public void setOpinion(String opinion) { this.opinion = opinion; }
}
