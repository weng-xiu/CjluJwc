package com.yu.sam.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotNull;

/**
 * OBE毕业要求表单，只声明客户端可写字段。
 *
 * <p>审计四列（createBy/createTime/updateBy/updateTime）由 BaseEntity 与服务端赋值，
 * delFlag 走软删接口；planName 是前端下拉的展示字段、实体上并无此属性，
 * 以上字段刻意不出现在本表单，故不会被请求体绑定进实体。</p>
 */
public class SamObeGraduationRequirementForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 毕业要求ID（编辑时必传） */
    private Long grId;

    /** 培养方案ID */
    @NotNull(message = "培养方案ID不能为空")
    private Long planId;

    /** 毕业要求编号 */
    @NotNull(message = "毕业要求编号不能为空")
    private String grCode;

    /** 毕业要求名称 */
    @NotNull(message = "毕业要求名称不能为空")
    private String grName;

    /** 毕业要求描述 */
    private String grDesc;

    /** 达成度目标值（0~1） */
    private Double targetValue;

    /** 排序 */
    private Integer sortOrder;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getGrId() { return grId; }
    public void setGrId(Long grId) { this.grId = grId; }

    public Long getPlanId() { return planId; }
    public void setPlanId(Long planId) { this.planId = planId; }

    public String getGrCode() { return grCode; }
    public void setGrCode(String grCode) { this.grCode = grCode; }

    public String getGrName() { return grName; }
    public void setGrName(String grName) { this.grName = grName; }

    public String getGrDesc() { return grDesc; }
    public void setGrDesc(String grDesc) { this.grDesc = grDesc; }

    public Double getTargetValue() { return targetValue; }
    public void setTargetValue(Double targetValue) { this.targetValue = targetValue; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
