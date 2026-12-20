package com.yu.brm.controller.dto;

import java.io.Serializable;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 学期表单，只声明客户端可写字段。
 *
 * <p>刻意排除：academicYearName 为 brm_academic_year 联表查询时装配的展示字段，
 * insertBrmSemester/updateBrmSemester 不写它；
 * createBy/createTime/updateBy/updateTime/params/searchValue 来自 BaseEntity，
 * 由服务端审计与数据权限填充，params 是数据权限容器，可写即等于可篡改查询条件。
 * startDate/endDate 的 @JsonFormat 与实体保持一致 —— 全局 date-format 是
 * yyyy-MM-dd HH:mm:ss，缺了它前端提交的 yyyy-MM-dd 无法反序列化。</p>
 */
public class BrmSemesterForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 学期ID（编辑时必传） */
    private Long semesterId;

    /** 学期名称 */
    @NotBlank(message = "学期名称不能为空")
    @Size(min = 0, max = 50, message = "学期名称长度不能超过50个字符")
    private String semesterName;

    /** 学年ID */
    @NotNull(message = "学年ID不能为空")
    private Long academicYearId;

    /** 开始日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date startDate;

    /** 结束日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date endDate;

    /** 学期排序 */
    private Integer semesterOrder;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getSemesterId() { return semesterId; }
    public void setSemesterId(Long semesterId) { this.semesterId = semesterId; }

    public String getSemesterName() { return semesterName; }
    public void setSemesterName(String semesterName) { this.semesterName = semesterName; }

    public Long getAcademicYearId() { return academicYearId; }
    public void setAcademicYearId(Long academicYearId) { this.academicYearId = academicYearId; }

    public Date getStartDate() { return startDate; }
    public void setStartDate(Date startDate) { this.startDate = startDate; }

    public Date getEndDate() { return endDate; }
    public void setEndDate(Date endDate) { this.endDate = endDate; }

    public Integer getSemesterOrder() { return semesterOrder; }
    public void setSemesterOrder(Integer semesterOrder) { this.semesterOrder = semesterOrder; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
