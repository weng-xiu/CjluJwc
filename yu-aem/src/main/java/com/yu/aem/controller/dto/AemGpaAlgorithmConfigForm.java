package com.yu.aem.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * GPA算法配置表单，只声明客户端可写字段。
 *
 * <p>isDefault 虽保留，但「置为默认」有独立入口 setDefault/{configId}（先清零再置 1），
 * 此处保留仅为兼容新增时直接指定默认算法的既有行为；审计列与 params 来自 BaseEntity，
 * 由服务端赋值，searchValue 为查询辅助字段，均不出现在本表单。</p>
 */
public class AemGpaAlgorithmConfigForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 配置ID（编辑时必传） */
    private Long configId;

    /** 算法代码 */
    @NotBlank(message = "算法代码不能为空")
    @Size(min = 0, max = 50, message = "算法代码长度不能超过50个字符")
    private String algorithmCode;

    /** 算法名称 */
    @NotBlank(message = "算法名称不能为空")
    @Size(min = 0, max = 100, message = "算法名称长度不能超过100个字符")
    private String algorithmName;

    /** 算法描述 */
    private String description;

    /** 是否默认（0否 1是） */
    private String isDefault;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getConfigId() { return configId; }
    public void setConfigId(Long configId) { this.configId = configId; }

    public String getAlgorithmCode() { return algorithmCode; }
    public void setAlgorithmCode(String algorithmCode) { this.algorithmCode = algorithmCode; }

    public String getAlgorithmName() { return algorithmName; }
    public void setAlgorithmName(String algorithmName) { this.algorithmName = algorithmName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getIsDefault() { return isDefault; }
    public void setIsDefault(String isDefault) { this.isDefault = isDefault; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
