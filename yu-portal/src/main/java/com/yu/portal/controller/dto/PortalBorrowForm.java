package com.yu.portal.controller.dto;

import java.io.Serializable;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;

/**
 * 门户教室借用申请表单，只声明客户端可写字段。
 *
 * <p>PortalBorrowController.apply 一律按登录态回填申请人身份：applicantUserId（越权校验
 * checkOwned 的判据）、applicant、applicantDept 与 createBy 都在控制器里覆盖，表单因此
 * 不再声明这些字段 —— 声明了只是给人「能伪造归属」的错觉；
 * approveStatus/approveBy/approveTime 以及 deptApproveBy/deptApproveTime/deptOpinion/
 * aaApproveBy/aaApproveTime/aaOpinion/procInstId 是两级审批流程的状态机与留痕，
 * 由流程服务在各节点写入，客户端可写即等于可跳级审批或伪造审核人；
 * borrowId 由提交入口置空、classroomName/buildingName 是联表展示字段（insert/update 不写）；
 * 审计四列与 params/searchValue 来自 BaseEntity。
 * borrowDate 的 @JsonFormat 与实体一致（全局 date-format 为 yyyy-MM-dd HH:mm:ss）。</p>
 */
public class PortalBorrowForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 教室ID */
    @NotNull(message = "教室ID不能为空")
    private Long classroomId;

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

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getClassroomId() { return classroomId; }
    public void setClassroomId(Long classroomId) { this.classroomId = classroomId; }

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
