package com.yu.sam.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotNull;

/**
 * OBE指标点表单，只声明客户端可写字段。
 *
 * <p>审计四列（createBy/createTime/updateBy/updateTime）由 BaseEntity 与服务端赋值，delFlag 走软删接口。
 * planId 保留：insertIndicator 仅在客户端未传时按 grId 反查方案补齐，传了就以客户端值为准，
 * 剥离会改变新增行为；planName 为前端下拉展示字段，实体上无此属性。</p>
 */
public class SamObeIndicatorPointForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 指标点ID（编辑时必传） */
    private Long ipId;

    /** 所属毕业要求ID */
    @NotNull(message = "毕业要求ID不能为空")
    private Long grId;

    /** 培养方案ID */
    private Long planId;

    /** 指标点编号 */
    @NotNull(message = "指标点编号不能为空")
    private String ipCode;

    /** 指标点名称 */
    @NotNull(message = "指标点名称不能为空")
    private String ipName;

    /** 指标点描述 */
    private String ipDesc;

    /** 在毕业要求中的权重 */
    private Double weight;

    /** 达成度目标值（0~1） */
    private Double targetValue;

    /** 排序 */
    private Integer sortOrder;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getIpId() { return ipId; }
    public void setIpId(Long ipId) { this.ipId = ipId; }

    public Long getGrId() { return grId; }
    public void setGrId(Long grId) { this.grId = grId; }

    public Long getPlanId() { return planId; }
    public void setPlanId(Long planId) { this.planId = planId; }

    public String getIpCode() { return ipCode; }
    public void setIpCode(String ipCode) { this.ipCode = ipCode; }

    public String getIpName() { return ipName; }
    public void setIpName(String ipName) { this.ipName = ipName; }

    public String getIpDesc() { return ipDesc; }
    public void setIpDesc(String ipDesc) { this.ipDesc = ipDesc; }

    public Double getWeight() { return weight; }
    public void setWeight(Double weight) { this.weight = weight; }

    public Double getTargetValue() { return targetValue; }
    public void setTargetValue(Double targetValue) { this.targetValue = targetValue; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
