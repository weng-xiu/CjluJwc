package com.yu.sam.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 预警规则配置表单，只声明客户端可写字段。
 *
 * <p>规则代码/名称、阈值、级别、消息模板、启用开关与适用学期都是配置项本体，全部保留；
 * 审计列与 params（数据权限容器）来自 BaseEntity，不在本表单。</p>
 */
public class SamWarningRuleConfigForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 规则ID（编辑时必传） */
    private Long ruleId;

    /** 规则代码(GPA_LOW/CREDIT_LOW/ATTENDANCE_LOW) */
    @NotBlank(message = "规则代码不能为空")
    @Size(min = 0, max = 50, message = "规则代码长度不能超过50个字符")
    private String ruleCode;

    /** 规则名称 */
    @NotBlank(message = "规则名称不能为空")
    @Size(min = 0, max = 100, message = "规则名称长度不能超过100个字符")
    private String ruleName;

    /** 预警类型（0成绩 1学分 2出勤 3综合） */
    private String warningType;

    /** 阈值 */
    private String thresholdValue;

    /** 预警级别（0一般 1严重 2高危） */
    private String warningLevel;

    /** 消息模板 */
    private String messageTemplate;

    /** 是否启用（0否 1是） */
    private String isEnabled;

    /** 适用学期ID（空表示所有） */
    private Long semesterId;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getRuleId() { return ruleId; }
    public void setRuleId(Long ruleId) { this.ruleId = ruleId; }

    public String getRuleCode() { return ruleCode; }
    public void setRuleCode(String ruleCode) { this.ruleCode = ruleCode; }

    public String getRuleName() { return ruleName; }
    public void setRuleName(String ruleName) { this.ruleName = ruleName; }

    public String getWarningType() { return warningType; }
    public void setWarningType(String warningType) { this.warningType = warningType; }

    public String getThresholdValue() { return thresholdValue; }
    public void setThresholdValue(String thresholdValue) { this.thresholdValue = thresholdValue; }

    public String getWarningLevel() { return warningLevel; }
    public void setWarningLevel(String warningLevel) { this.warningLevel = warningLevel; }

    public String getMessageTemplate() { return messageTemplate; }
    public void setMessageTemplate(String messageTemplate) { this.messageTemplate = messageTemplate; }

    public String getIsEnabled() { return isEnabled; }
    public void setIsEnabled(String isEnabled) { this.isEnabled = isEnabled; }

    public Long getSemesterId() { return semesterId; }
    public void setSemesterId(Long semesterId) { this.semesterId = semesterId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
