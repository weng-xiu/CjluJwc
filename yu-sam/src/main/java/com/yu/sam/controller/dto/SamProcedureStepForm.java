package com.yu.sam.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 离校环节配置表单，只声明客户端可写字段。
 *
 * <p>doneCount 是「已办理该环节的学生数」统计列（非库字段），由列表查询装配，故剥离。
 * requiredFlag/autoCheckType/status 在 insert 时为空才落默认值，客户端显式提交即为配置意图，保留。</p>
 */
public class SamProcedureStepForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 环节ID（编辑时必传） */
    private Long stepId;

    /** 环节编码 */
    @NotBlank(message = "环节编码不能为空")
    @Size(min = 0, max = 50, message = "环节编码长度不能超过50个字符")
    private String stepKey;

    /** 环节名称 */
    @NotBlank(message = "环节名称不能为空")
    @Size(min = 0, max = 50, message = "环节名称长度不能超过50个字符")
    private String stepName;

    /** 排序 */
    private Integer orderNum;

    /** 是否必办（0否 1是） */
    private String requiredFlag;

    /** 自动判定数据源 */
    private String autoCheckType;

    /** 启用状态（0启用 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getStepId() { return stepId; }
    public void setStepId(Long stepId) { this.stepId = stepId; }

    public String getStepKey() { return stepKey; }
    public void setStepKey(String stepKey) { this.stepKey = stepKey; }

    public String getStepName() { return stepName; }
    public void setStepName(String stepName) { this.stepName = stepName; }

    public Integer getOrderNum() { return orderNum; }
    public void setOrderNum(Integer orderNum) { this.orderNum = orderNum; }

    public String getRequiredFlag() { return requiredFlag; }
    public void setRequiredFlag(String requiredFlag) { this.requiredFlag = requiredFlag; }

    public String getAutoCheckType() { return autoCheckType; }
    public void setAutoCheckType(String autoCheckType) { this.autoCheckType = autoCheckType; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
