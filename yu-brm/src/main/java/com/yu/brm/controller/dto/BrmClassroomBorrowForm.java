package com.yu.brm.controller.dto;

import java.io.Serializable;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 教室借用表单，只声明客户端可写字段。
 *
 * <p>刻意排除：
 * applicantUserId 由门户申请入口（PortalBorrowController）按登录用户绑定，管理端可写即等于可伪造归属、
 * 绕过借用单的越权校验；approveStatus/approveBy/approveTime 与
 * deptApproveBy/deptApproveTime/deptOpinion/aaApproveBy/aaApproveTime/aaOpinion/procInstId
 * 是审批流程留痕，由 BrmBorrowFlowServiceImpl 在审批各节点服务端写入，客户端可写即等于可跳级审批、
 * 伪造审核人或流程实例；
 * classroomName/buildingName 为联表查询时装配的展示字段，insert/update 不写；
 * createBy/createTime/updateBy/updateTime/params/searchValue 来自 BaseEntity，由服务端审计与数据权限填充。
 * borrowDate 的 @JsonFormat 与实体保持一致 —— 全局 date-format 是 yyyy-MM-dd HH:mm:ss，
 * 缺了它前端提交的 yyyy-MM-dd 无法反序列化。</p>
 */
public class BrmClassroomBorrowForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 借用ID（编辑时必传） */
    private Long borrowId;

    /** 教室ID */
    @NotNull(message = "教室ID不能为空")
    private Long classroomId;

    /** 申请人 */
    @NotBlank(message = "申请人不能为空")
    private String applicant;

    /** 申请人部门 */
    private String applicantDept;

    /** 借用日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @NotNull(message = "借用日期不能为空")
    private Date borrowDate;

    /** 开始时间 */
    private String startTime;

    /** 结束时间 */
    private String endTime;

    /** 借用用途 */
    private String purpose;

    /** 联系电话 */
    private String contactPhone;

    /** 借用人次 */
    private Integer attendeeCount;

    /** 状态 */
    private String status;

    /** 备注 */
    private String remark;

    public Long getBorrowId() { return borrowId; }
    public void setBorrowId(Long borrowId) { this.borrowId = borrowId; }

    public Long getClassroomId() { return classroomId; }
    public void setClassroomId(Long classroomId) { this.classroomId = classroomId; }

    public String getApplicant() { return applicant; }
    public void setApplicant(String applicant) { this.applicant = applicant; }

    public String getApplicantDept() { return applicantDept; }
    public void setApplicantDept(String applicantDept) { this.applicantDept = applicantDept; }

    public Date getBorrowDate() { return borrowDate; }
    public void setBorrowDate(Date borrowDate) { this.borrowDate = borrowDate; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public String getPurpose() { return purpose; }
    public void setPurpose(String purpose) { this.purpose = purpose; }

    public String getContactPhone() { return contactPhone; }
    public void setContactPhone(String contactPhone) { this.contactPhone = contactPhone; }

    public Integer getAttendeeCount() { return attendeeCount; }
    public void setAttendeeCount(Integer attendeeCount) { this.attendeeCount = attendeeCount; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
