package com.yu.sam.controller.dto;

import java.io.Serializable;
import java.util.Date;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * 证书管理表单，只声明客户端可写字段。
 *
 * <p>证书编号留空由 insertSamCertificate 按院校码规则生成、非空则做全表唯一性校验；
 * reissueType 由 insert 兜底为「原始」、补办链路由 approve 置为「补办」，
 * certSourceId 为补办生成时回填的来源证书，二者均由服务端维护，故不在本表单。
 * 学号/姓名/班级/院系为联查展示字段，gradYear 仅为查询参数，同样剥离。
 * isIssued/issueDate/receiver 保留：新增/编辑对话框直接维护发放信息，
 * insert/update 会落库，/issue 只是同一组字段的快捷入口。</p>
 */
public class SamCertificateForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 证书ID（编辑时必传） */
    private Long certId;

    /** 学生ID */
    @NotNull(message = "学生ID不能为空")
    private Long studentId;

    /** 证书类型（0毕业证书 1学位证书 2结业证书） */
    @NotBlank(message = "证书类型不能为空")
    @Size(min = 0, max = 1, message = "证书类型长度不能超过1个字符")
    private String certType;

    /** 证书编号（留空由系统生成） */
    @Size(min = 0, max = 100, message = "证书编号长度不能超过100个字符")
    private String certNumber;

    /** 发证日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date certDate;

    /** 专业ID */
    private Long majorId;

    /** 学历层次 */
    private String educationLevel;

    /** 是否发放（0否 1是） */
    private String isIssued;

    /** 发放日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date issueDate;

    /** 领取人 */
    private String receiver;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getCertId() { return certId; }
    public void setCertId(Long certId) { this.certId = certId; }

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public String getCertType() { return certType; }
    public void setCertType(String certType) { this.certType = certType; }

    public String getCertNumber() { return certNumber; }
    public void setCertNumber(String certNumber) { this.certNumber = certNumber; }

    public Date getCertDate() { return certDate; }
    public void setCertDate(Date certDate) { this.certDate = certDate; }

    public Long getMajorId() { return majorId; }
    public void setMajorId(Long majorId) { this.majorId = majorId; }

    public String getEducationLevel() { return educationLevel; }
    public void setEducationLevel(String educationLevel) { this.educationLevel = educationLevel; }

    public String getIsIssued() { return isIssued; }
    public void setIsIssued(String isIssued) { this.isIssued = isIssued; }

    public Date getIssueDate() { return issueDate; }
    public void setIssueDate(Date issueDate) { this.issueDate = issueDate; }

    public String getReceiver() { return receiver; }
    public void setReceiver(String receiver) { this.receiver = receiver; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
