package com.yu.tpm.domain;

import java.util.Date;
import com.yu.common.annotation.Excel;
import com.yu.common.core.domain.base.BaseEntity;

/**
 * 课程教材选用与审批对象 tpm_textbook_selection（F9 首期）。
 */
public class TpmTextbookSelection extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 选用记录ID */
    private Long selectionId;

    /** 学期ID */
    private Long semesterId;

    /** 开课计划ID（可选） */
    private Long offeringId;

    /** 课程ID */
    private Long courseId;

    /** 教材ID */
    private Long textbookId;

    /** 选用类型（1主选 2备选） */
    @Excel(name = "选用类型", readConverterExp = "1=主选,2=备选")
    private String selectType;

    /** 状态（0草稿 1待院系审核 2待教务处审定 3已生效 4已退回） */
    @Excel(name = "状态", readConverterExp = "0=草稿,1=待院系审核,2=待教务处审定,3=已生效,4=已退回")
    private String status;

    /** 选用理由 */
    @Excel(name = "选用理由")
    private String applyReason;

    /** 提交人 */
    @Excel(name = "提交人")
    private String submitBy;

    /** 提交时间 */
    @Excel(name = "提交时间", dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date submitTime;

    /** 院系审核人 */
    @Excel(name = "院系审核人")
    private String deptAuditBy;

    /** 院系审核时间 */
    @Excel(name = "院系审核时间", dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date deptAuditTime;

    /** 院系审核意见 */
    @Excel(name = "院系审核意见")
    private String deptAuditRemark;

    /** 教务处审定人 */
    @Excel(name = "教务处审定人")
    private String eduAuditBy;

    /** 教务处审定时间 */
    @Excel(name = "教务处审定时间", dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date eduAuditTime;

    /** 教务处审定意见 */
    @Excel(name = "教务处审定意见")
    private String eduAuditRemark;

    /** 删除标志（0存在 2删除） */
    private String delFlag;

    /** 学期名称（联表展示） */
    @Excel(name = "学期")
    private String semesterName;

    /** 课程编码（联表展示） */
    @Excel(name = "课程编码")
    private String courseCode;

    /** 课程名称（联表展示） */
    @Excel(name = "课程名称")
    private String courseName;

    /** 教材编码（联表展示） */
    @Excel(name = "教材编码")
    private String textbookCode;

    /** 教材名称（联表展示） */
    @Excel(name = "教材名称")
    private String textbookTitle;

    public Long getSelectionId() { return selectionId; }
    public void setSelectionId(Long selectionId) { this.selectionId = selectionId; }
    public Long getSemesterId() { return semesterId; }
    public void setSemesterId(Long semesterId) { this.semesterId = semesterId; }
    public Long getOfferingId() { return offeringId; }
    public void setOfferingId(Long offeringId) { this.offeringId = offeringId; }
    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }
    public Long getTextbookId() { return textbookId; }
    public void setTextbookId(Long textbookId) { this.textbookId = textbookId; }
    public String getSelectType() { return selectType; }
    public void setSelectType(String selectType) { this.selectType = selectType; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getApplyReason() { return applyReason; }
    public void setApplyReason(String applyReason) { this.applyReason = applyReason; }
    public String getSubmitBy() { return submitBy; }
    public void setSubmitBy(String submitBy) { this.submitBy = submitBy; }
    public Date getSubmitTime() { return submitTime; }
    public void setSubmitTime(Date submitTime) { this.submitTime = submitTime; }
    public String getDeptAuditBy() { return deptAuditBy; }
    public void setDeptAuditBy(String deptAuditBy) { this.deptAuditBy = deptAuditBy; }
    public Date getDeptAuditTime() { return deptAuditTime; }
    public void setDeptAuditTime(Date deptAuditTime) { this.deptAuditTime = deptAuditTime; }
    public String getDeptAuditRemark() { return deptAuditRemark; }
    public void setDeptAuditRemark(String deptAuditRemark) { this.deptAuditRemark = deptAuditRemark; }
    public String getEduAuditBy() { return eduAuditBy; }
    public void setEduAuditBy(String eduAuditBy) { this.eduAuditBy = eduAuditBy; }
    public Date getEduAuditTime() { return eduAuditTime; }
    public void setEduAuditTime(Date eduAuditTime) { this.eduAuditTime = eduAuditTime; }
    public String getEduAuditRemark() { return eduAuditRemark; }
    public void setEduAuditRemark(String eduAuditRemark) { this.eduAuditRemark = eduAuditRemark; }
    public String getDelFlag() { return delFlag; }
    public void setDelFlag(String delFlag) { this.delFlag = delFlag; }
    public String getSemesterName() { return semesterName; }
    public void setSemesterName(String semesterName) { this.semesterName = semesterName; }
    public String getCourseCode() { return courseCode; }
    public void setCourseCode(String courseCode) { this.courseCode = courseCode; }
    public String getCourseName() { return courseName; }
    public void setCourseName(String courseName) { this.courseName = courseName; }
    public String getTextbookCode() { return textbookCode; }
    public void setTextbookCode(String textbookCode) { this.textbookCode = textbookCode; }
    public String getTextbookTitle() { return textbookTitle; }
    public void setTextbookTitle(String textbookTitle) { this.textbookTitle = textbookTitle; }
}
