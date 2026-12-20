package com.yu.sam.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotNull;

/**
 * OBE课程支撑矩阵表单，只声明客户端可写字段。
 *
 * <p>审计四列（createBy/createTime/updateBy/updateTime）由 BaseEntity 与服务端赋值，delFlag 走软删接口。
 * planId 保留：insertSupport 仅在客户端未传时按 ipId 反查方案补齐，传了就以客户端值为准；
 * courseName/ipCode 是列表联查出来的展示字段（不落库），故不进表单。</p>
 */
public class SamObeCourseSupportForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 支撑关系ID（编辑时必传） */
    private Long supportId;

    /** 培养方案ID */
    private Long planId;

    /** 指标点ID */
    @NotNull(message = "指标点ID不能为空")
    private Long ipId;

    /** 课程ID */
    @NotNull(message = "课程ID不能为空")
    private Long courseId;

    /** 课程对指标点的支撑强度权重 */
    private Double supportWeight;

    /** 排序 */
    private Integer sortOrder;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getSupportId() { return supportId; }
    public void setSupportId(Long supportId) { this.supportId = supportId; }

    public Long getPlanId() { return planId; }
    public void setPlanId(Long planId) { this.planId = planId; }

    public Long getIpId() { return ipId; }
    public void setIpId(Long ipId) { this.ipId = ipId; }

    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }

    public Double getSupportWeight() { return supportWeight; }
    public void setSupportWeight(Double supportWeight) { this.supportWeight = supportWeight; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
