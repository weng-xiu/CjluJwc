package com.yu.brm.controller.dto;

import java.io.Serializable;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 教师任职信息表单，只声明客户端可写字段。
 *
 * <p>刻意排除：createBy/createTime/updateBy/updateTime/params/searchValue 来自 BaseEntity，
 * 由服务端审计与数据权限填充，params 是数据权限容器，可写即等于可篡改查询条件。
 * startDate/endDate 的 @JsonFormat 与实体保持一致 —— 全局 date-format 是
 * yyyy-MM-dd HH:mm:ss，缺了它前端提交的 yyyy-MM-dd 无法反序列化。</p>
 */
public class BrmTeacherPositionForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 任职ID（编辑时必传） */
    private Long posId;

    /** 教师ID */
    @NotNull(message = "教师ID不能为空")
    private Long teacherId;

    /** 任职院系ID */
    @NotNull(message = "任职院系不能为空")
    private Long deptId;

    /** 任职岗位 */
    @NotBlank(message = "任职岗位不能为空")
    @Size(min = 0, max = 100, message = "任职岗位长度不能超过100个字符")
    private String positionTitle;

    /** 任职开始日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date startDate;

    /** 任职结束日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date endDate;

    /** 是否现任 */
    private String isCurrent;

    /** 备注 */
    private String remark;

    public Long getPosId() { return posId; }
    public void setPosId(Long posId) { this.posId = posId; }

    public Long getTeacherId() { return teacherId; }
    public void setTeacherId(Long teacherId) { this.teacherId = teacherId; }

    public Long getDeptId() { return deptId; }
    public void setDeptId(Long deptId) { this.deptId = deptId; }

    public String getPositionTitle() { return positionTitle; }
    public void setPositionTitle(String positionTitle) { this.positionTitle = positionTitle; }

    public Date getStartDate() { return startDate; }
    public void setStartDate(Date startDate) { this.startDate = startDate; }

    public Date getEndDate() { return endDate; }
    public void setEndDate(Date endDate) { this.endDate = endDate; }

    public String getIsCurrent() { return isCurrent; }
    public void setIsCurrent(String isCurrent) { this.isCurrent = isCurrent; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
