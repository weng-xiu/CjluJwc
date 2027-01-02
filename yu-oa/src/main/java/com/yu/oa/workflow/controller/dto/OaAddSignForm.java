package com.yu.oa.workflow.controller.dto;

/**
 * 加签表单：mode 0 前加签（意见未齐不可提交）/ 1 后加签（不阻塞本人提交），缺省按 0 处理。
 */
public class OaAddSignForm extends OaHandlersForm
{
    private static final long serialVersionUID = 1L;

    /** 加签模式（0 前加签 1 后加签） */
    private String mode;

    public String getMode() { return mode; }
    public void setMode(String mode) { this.mode = mode; }
}
