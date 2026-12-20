package com.yu.tpm.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 选课规则表单，只声明客户端可写字段。
 *
 * <p>roundName 是联表装配的展示字段、delFlag 由软删接口维护，insert/update 都不写；
 * 审计四列与 params/searchValue 来自 BaseEntity。校验注解与实体 getter 一致
 * （roundId 必填、ruleName/ruleType 必填且有长度上限）。</p>
 */
public class TpmSelectionRuleForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 规则ID（编辑时必传） */
    private Long ruleId;

    /** 轮次ID */
    @NotNull(message = "轮次ID不能为空")
    private Long roundId;

    /** 规则名称 */
    @NotBlank(message = "规则名称不能为空")
    @Size(min = 0, max = 100, message = "规则名称长度不能超过100个字符")
    private String ruleName;

    /** 规则类型 */
    @NotBlank(message = "规则类型不能为空")
    @Size(min = 0, max = 50, message = "规则类型长度不能超过50个字符")
    private String ruleType;

    /** 限制目标 */
    private String restrictTarget;

    /** 限制值 */
    private String restrictValue;

    /** 优先级 */
    private Integer priority;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getRuleId() { return ruleId; }
    public void setRuleId(Long ruleId) { this.ruleId = ruleId; }

    public Long getRoundId() { return roundId; }
    public void setRoundId(Long roundId) { this.roundId = roundId; }

    public String getRuleName() { return ruleName; }
    public void setRuleName(String ruleName) { this.ruleName = ruleName; }

    public String getRuleType() { return ruleType; }
    public void setRuleType(String ruleType) { this.ruleType = ruleType; }

    public String getRestrictTarget() { return restrictTarget; }
    public void setRestrictTarget(String restrictTarget) { this.restrictTarget = restrictTarget; }

    public String getRestrictValue() { return restrictValue; }
    public void setRestrictValue(String restrictValue) { this.restrictValue = restrictValue; }

    public Integer getPriority() { return priority; }
    public void setPriority(Integer priority) { this.priority = priority; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
