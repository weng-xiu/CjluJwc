package com.yu.oa.workflow.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;

/**
 * 新增流程定义表单（BPMN XML 字符串方式）。两项都是部署必需输入，缺一即无法解析流程。
 */
public class OaDefinitionCreateForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 流程名称（同时作为部署资源名） */
    @NotBlank(message = "流程名称不能为空")
    private String processName;

    /** BPMN XML 内容 */
    @NotBlank(message = "BPMN XML不能为空")
    private String bpmnXml;

    public String getProcessName() { return processName; }
    public void setProcessName(String processName) { this.processName = processName; }

    public String getBpmnXml() { return bpmnXml; }
    public void setBpmnXml(String bpmnXml) { this.bpmnXml = bpmnXml; }
}
