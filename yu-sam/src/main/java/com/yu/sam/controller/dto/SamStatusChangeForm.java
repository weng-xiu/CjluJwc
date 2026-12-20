package com.yu.sam.controller.dto;

import java.io.Serializable;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 学籍异动表单，只声明客户端可写字段。
 *
 * <p>审批与流程字段（approveStatus/approveBy/approveTime/approveOpinion/procInstId）
 * 由服务端在 insert（固定置待审 0）、submitForApproval、approveChange、rejectChange、
 * cancelByApplicant 中改写，客户端提交即可伪造审批通过或抢占流程实例；
 * 审计列（createBy/createTime/updateBy/updateTime）由服务端赋值；
 * createByExact 仅作门户查询条件、不映射数据库列。以上字段刻意不出现在本表单。</p>
 */
public class SamStatusChangeForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 异动ID（编辑时必传） */
    private Long changeId;

    /** 学生ID */
    @NotNull(message = "学生ID不能为空")
    private Long studentId;

    /** 异动类型（0休学 1复学 2转学 3退学 4保留学籍） */
    @NotBlank(message = "异动类型不能为空")
    @Size(min = 0, max = 1, message = "异动类型长度不能超过1个字符")
    private String changeType;

    /** 异动日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date changeDate;

    /** 原学籍状态 */
    private String originalStatus;

    /** 新学籍状态 */
    private String newStatus;

    /** 申请原因 */
    @Size(min = 0, max = 500, message = "申请原因长度不能超过500个字符")
    private String reason;

    /** 申请人 */
    private String applicant;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getChangeId() { return changeId; }
    public void setChangeId(Long changeId) { this.changeId = changeId; }

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public String getChangeType() { return changeType; }
    public void setChangeType(String changeType) { this.changeType = changeType; }

    public Date getChangeDate() { return changeDate; }
    public void setChangeDate(Date changeDate) { this.changeDate = changeDate; }

    public String getOriginalStatus() { return originalStatus; }
    public void setOriginalStatus(String originalStatus) { this.originalStatus = originalStatus; }

    public String getNewStatus() { return newStatus; }
    public void setNewStatus(String newStatus) { this.newStatus = newStatus; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getApplicant() { return applicant; }
    public void setApplicant(String applicant) { this.applicant = applicant; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
