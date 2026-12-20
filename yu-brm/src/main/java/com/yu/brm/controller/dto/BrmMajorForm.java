package com.yu.brm.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 专业表单，只声明客户端可写字段。
 *
 * <p>刻意排除：deptName 为 brm_department 联表查询时装配的展示字段，insertBrmMajor/updateBrmMajor 不写它；
 * createBy/createTime/updateBy/updateTime/params/searchValue 来自 BaseEntity，
 * 由服务端审计与数据权限填充，params 是数据权限容器，可写即等于可篡改查询条件。</p>
 */
public class BrmMajorForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 专业ID（编辑时必传） */
    private Long majorId;

    /** 专业编码 */
    @NotBlank(message = "专业编码不能为空")
    @Size(min = 0, max = 50, message = "专业编码长度不能超过50个字符")
    private String majorCode;

    /** 专业名称 */
    @NotBlank(message = "专业名称不能为空")
    @Size(min = 0, max = 100, message = "专业名称长度不能超过100个字符")
    private String majorName;

    /** 所属院系ID */
    @NotNull(message = "所属院系不能为空")
    private Long deptId;

    /** 学历层次 */
    private String educationLevel;

    /** 学制（年） */
    private Integer duration;

    /** 状态 */
    private String status;

    /** 备注 */
    private String remark;

    public Long getMajorId() { return majorId; }
    public void setMajorId(Long majorId) { this.majorId = majorId; }

    public String getMajorCode() { return majorCode; }
    public void setMajorCode(String majorCode) { this.majorCode = majorCode; }

    public String getMajorName() { return majorName; }
    public void setMajorName(String majorName) { this.majorName = majorName; }

    public Long getDeptId() { return deptId; }
    public void setDeptId(Long deptId) { this.deptId = deptId; }

    public String getEducationLevel() { return educationLevel; }
    public void setEducationLevel(String educationLevel) { this.educationLevel = educationLevel; }

    public Integer getDuration() { return duration; }
    public void setDuration(Integer duration) { this.duration = duration; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
