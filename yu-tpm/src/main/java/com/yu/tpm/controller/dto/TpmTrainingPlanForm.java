package com.yu.tpm.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 培养方案表单，只声明客户端可写字段。
 *
 * <p>publishStatus/publishDate 是发布状态机的判据：publishTrainingPlan 会先校验
 * 「重复发布」「同专业同学年冲突」再置 1，deprecateTrainingPlan 置 2 —— 客户端可写即等于
 * 直接把方案标成「已发布」跳过冲突校验，进而让 update/delete 的 checkNotPublished 守卫失效；
 * version 由新增默认 V1 / 发布补齐 / copyTrainingPlan 生成；
 * majorName/deptName 是联表展示字段、delFlag 由软删接口维护，insert/update 都不写；
 * 审计四列与 params/searchValue 来自 BaseEntity。校验注解与实体 getter 一致（planName 必填）。</p>
 */
public class TpmTrainingPlanForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 方案ID（编辑时必传） */
    private Long planId;

    /** 方案名称 */
    @NotBlank(message = "方案名称不能为空")
    @Size(min = 0, max = 200, message = "方案名称长度不能超过200个字符")
    private String planName;

    /** 所属专业ID */
    private Long majorId;

    /** 所属院系ID */
    private Long deptId;

    /** 学历层次 */
    private String educationLevel;

    /** 方案年份 */
    private String planYear;

    /** 总学分 */
    private Double totalCredits;

    /** 版本号 */
    private String version;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getPlanId() { return planId; }
    public void setPlanId(Long planId) { this.planId = planId; }

    public String getPlanName() { return planName; }
    public void setPlanName(String planName) { this.planName = planName; }

    public Long getMajorId() { return majorId; }
    public void setMajorId(Long majorId) { this.majorId = majorId; }

    public Long getDeptId() { return deptId; }
    public void setDeptId(Long deptId) { this.deptId = deptId; }

    public String getEducationLevel() { return educationLevel; }
    public void setEducationLevel(String educationLevel) { this.educationLevel = educationLevel; }

    public String getPlanYear() { return planYear; }
    public void setPlanYear(String planYear) { this.planYear = planYear; }

    public Double getTotalCredits() { return totalCredits; }
    public void setTotalCredits(Double totalCredits) { this.totalCredits = totalCredits; }

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
