package com.yu.oa.workflow.controller.dto;

/**
 * 会签表单：rule ALL 全部同意 / ANY 一人同意即定论，缺省按 ALL 处理。
 */
public class OaCounterSignForm extends OaHandlersForm
{
    private static final long serialVersionUID = 1L;

    /** 表决规则（ALL/ANY） */
    private String rule;

    public String getRule() { return rule; }
    public void setRule(String rule) { this.rule = rule; }
}
