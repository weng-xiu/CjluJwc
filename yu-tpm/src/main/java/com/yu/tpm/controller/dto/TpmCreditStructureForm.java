package com.yu.tpm.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 学分结构表单，只声明客户端可写字段。
 *
 * <p>planName 是联表装配的展示字段、delFlag 由软删接口维护，insert/update 都不写；
 * 审计四列与 params/searchValue 来自 BaseEntity，由服务端审计与数据权限填充。
 * 校验注解与实体 getter 一致（planId 必填、creditType/creditTypeName 必填且有长度上限）。</p>
 */
public class TpmCreditStructureForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 结构ID（编辑时必传） */
    private Long structId;

    /** 所属方案ID */
    @NotNull(message = "所属方案ID不能为空")
    private Long planId;

    /** 学分类型编码 */
    @NotBlank(message = "学分类型编码不能为空")
    @Size(min = 0, max = 50, message = "学分类型编码长度不能超过50个字符")
    private String creditType;

    /** 学分类型名称 */
    @NotBlank(message = "学分类型名称不能为空")
    @Size(min = 0, max = 100, message = "学分类型名称长度不能超过100个字符")
    private String creditTypeName;

    /** 要求学分 */
    private Double requiredCredit;

    /** 最低学分 */
    private Double minCredit;

    /** 学分说明 */
    private String description;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getStructId() { return structId; }
    public void setStructId(Long structId) { this.structId = structId; }

    public Long getPlanId() { return planId; }
    public void setPlanId(Long planId) { this.planId = planId; }

    public String getCreditType() { return creditType; }
    public void setCreditType(String creditType) { this.creditType = creditType; }

    public String getCreditTypeName() { return creditTypeName; }
    public void setCreditTypeName(String creditTypeName) { this.creditTypeName = creditTypeName; }

    public Double getRequiredCredit() { return requiredCredit; }
    public void setRequiredCredit(Double requiredCredit) { this.requiredCredit = requiredCredit; }

    public Double getMinCredit() { return minCredit; }
    public void setMinCredit(Double minCredit) { this.minCredit = minCredit; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
