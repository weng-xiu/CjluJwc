package com.yu.tpm.controller.dto;

import java.io.Serializable;
import java.util.Date;
import jakarta.validation.constraints.NotNull;

/**
 * 选课名单表单，只声明客户端可写字段。
 *
 * <p>抽签结果/结果状态/选课时间/志愿优先级保留：管理端新增·修改表单本来就要录入这几个字段
 * （教务处代选、补录中签结果），且 SelectionEnrollmentWriteSupport.insert/update 只补
 * createTime/updateTime，并不 set 它们 —— 剥离会让页面上的下拉静默失效。
 * waitlistRank（候补排名）由 promoteWaitlist 按候补顺序回写、dropTime 由 dropCourse 回写，
 * 状态判定依赖这两列，故不进表单；审计四列与 delFlag 同理由服务端/软删接口负责；
 * studentCode/studentName/courseName/roundName 为联表展示字段，不落库。</p>
 */
public class TpmSelectionEnrollmentForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 选课记录ID（编辑时必传） */
    private Long enrollId;

    /** 轮次ID */
    @NotNull(message = "轮次ID不能为空")
    private Long roundId;

    /** 学生ID */
    @NotNull(message = "学生ID不能为空")
    private Long studentId;

    /** 开课ID */
    @NotNull(message = "开课ID不能为空")
    private Long courseOfferingId;

    /** 选课时间 */
    private Date selectTime;

    /** 抽签结果（0未抽签 1中签 2未中签） */
    private String lotteryResult;

    /** 结果状态（1选中 2落选 3退课） */
    private String resultStatus;

    /** F2-2：志愿优先级（1为第一志愿，数值越小优先级越高） */
    private Integer priority;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getEnrollId() { return enrollId; }
    public void setEnrollId(Long enrollId) { this.enrollId = enrollId; }

    public Long getRoundId() { return roundId; }
    public void setRoundId(Long roundId) { this.roundId = roundId; }

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public Long getCourseOfferingId() { return courseOfferingId; }
    public void setCourseOfferingId(Long courseOfferingId) { this.courseOfferingId = courseOfferingId; }

    public Date getSelectTime() { return selectTime; }
    public void setSelectTime(Date selectTime) { this.selectTime = selectTime; }

    public String getLotteryResult() { return lotteryResult; }
    public void setLotteryResult(String lotteryResult) { this.lotteryResult = lotteryResult; }

    public String getResultStatus() { return resultStatus; }
    public void setResultStatus(String resultStatus) { this.resultStatus = resultStatus; }

    public Integer getPriority() { return priority; }
    public void setPriority(Integer priority) { this.priority = priority; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
