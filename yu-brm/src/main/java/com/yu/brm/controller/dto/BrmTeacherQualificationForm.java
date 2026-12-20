package com.yu.brm.controller.dto;

import java.io.Serializable;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 教师授课资格表单，只声明客户端可写字段。
 *
 * <p>刻意排除：createBy/createTime/updateBy/updateTime/params/searchValue 来自 BaseEntity，
 * 由服务端审计与数据权限填充，params 是数据权限容器，可写即等于可篡改查询条件。
 * qualifyDate/expireDate 的 @JsonFormat 与实体保持一致 —— 全局 date-format 是
 * yyyy-MM-dd HH:mm:ss，缺了它前端提交的 yyyy-MM-dd 无法反序列化。</p>
 */
public class BrmTeacherQualificationForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 资格ID（编辑时必传） */
    private Long qualId;

    /** 教师ID */
    @NotNull(message = "教师ID不能为空")
    private Long teacherId;

    /** 可授课程类别 */
    @NotBlank(message = "可授课程类别不能为空")
    @Size(min = 0, max = 100, message = "可授课程类别长度不能超过100个字符")
    private String courseCategory;

    /** 认证机构 */
    private String certifyAuthority;

    /** 获证日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date qualifyDate;

    /** 到期日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date expireDate;

    /** 状态 */
    private String status;

    /** 备注 */
    private String remark;

    public Long getQualId() { return qualId; }
    public void setQualId(Long qualId) { this.qualId = qualId; }

    public Long getTeacherId() { return teacherId; }
    public void setTeacherId(Long teacherId) { this.teacherId = teacherId; }

    public String getCourseCategory() { return courseCategory; }
    public void setCourseCategory(String courseCategory) { this.courseCategory = courseCategory; }

    public String getCertifyAuthority() { return certifyAuthority; }
    public void setCertifyAuthority(String certifyAuthority) { this.certifyAuthority = certifyAuthority; }

    public Date getQualifyDate() { return qualifyDate; }
    public void setQualifyDate(Date qualifyDate) { this.qualifyDate = qualifyDate; }

    public Date getExpireDate() { return expireDate; }
    public void setExpireDate(Date expireDate) { this.expireDate = expireDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
