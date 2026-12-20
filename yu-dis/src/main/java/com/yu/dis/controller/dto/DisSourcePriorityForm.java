package com.yu.dis.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 主数据裁决优先级表单，只声明客户端可写字段。
 *
 * <p>createBy 由控制器按登录态写入（改动留痕），updateBy 由控制器写入；
 * createTime/updateTime/params/searchValue 来自 BaseEntity，由服务端审计与数据权限填充，
 * 均不出现在本表单。sourceCode 与候选裁决的 sourceCode 对齐，是策略生效的键，必须可写。</p>
 */
public class DisSourcePriorityForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 优先级配置ID（编辑时必传） */
    private Long priorityId;

    /** 来源系统编码（与裁决候选 sourceCode 对齐） */
    @NotBlank(message = "来源系统编码不能为空")
    private String sourceCode;

    /** 来源系统名称 */
    private String sourceName;

    /** 权威优先级（数值越大越权威） */
    @NotNull(message = "优先级不能为空")
    private Integer priority;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getPriorityId() { return priorityId; }
    public void setPriorityId(Long priorityId) { this.priorityId = priorityId; }

    public String getSourceCode() { return sourceCode; }
    public void setSourceCode(String sourceCode) { this.sourceCode = sourceCode; }

    public String getSourceName() { return sourceName; }
    public void setSourceName(String sourceName) { this.sourceName = sourceName; }

    public Integer getPriority() { return priority; }
    public void setPriority(Integer priority) { this.priority = priority; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
