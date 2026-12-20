package com.yu.sam.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;

/**
 * 学位授予条件配置表单，只声明客户端可写字段。
 *
 * <p>isDefault 保留：新增首条自动置默认、客户端显式勾选默认时 insert/update 会先清掉其它默认标记，
 * 是配置项的提交意图而非服务端派生结果。审计列与 params 来自 BaseEntity，不在本表单。</p>
 */
public class SamDegreeConfigForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 配置ID（编辑时必传） */
    private Long configId;

    /** 配置名称 */
    @NotBlank(message = "配置名称不能为空")
    private String configName;

    /** GPA最低要求 */
    private Double gpaThreshold;

    /** 学位课程是否须全部合格（0否 1是） */
    private String requireDegreeCourse;

    /** 外语课程是否须无不及格（0否 1是） */
    private String requireForeignLanguage;

    /** 是否要求论文合格（0否 1是） */
    private String requireThesis;

    /** 是否要求学术成果（0否 1是） */
    private String requireAchievement;

    /** 是否默认配置（0否 1是） */
    private String isDefault;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getConfigId() { return configId; }
    public void setConfigId(Long configId) { this.configId = configId; }

    public String getConfigName() { return configName; }
    public void setConfigName(String configName) { this.configName = configName; }

    public Double getGpaThreshold() { return gpaThreshold; }
    public void setGpaThreshold(Double gpaThreshold) { this.gpaThreshold = gpaThreshold; }

    public String getRequireDegreeCourse() { return requireDegreeCourse; }
    public void setRequireDegreeCourse(String requireDegreeCourse) { this.requireDegreeCourse = requireDegreeCourse; }

    public String getRequireForeignLanguage() { return requireForeignLanguage; }
    public void setRequireForeignLanguage(String requireForeignLanguage) { this.requireForeignLanguage = requireForeignLanguage; }

    public String getRequireThesis() { return requireThesis; }
    public void setRequireThesis(String requireThesis) { this.requireThesis = requireThesis; }

    public String getRequireAchievement() { return requireAchievement; }
    public void setRequireAchievement(String requireAchievement) { this.requireAchievement = requireAchievement; }

    public String getIsDefault() { return isDefault; }
    public void setIsDefault(String isDefault) { this.isDefault = isDefault; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
