package com.yu.tpm.domain;

import java.util.Date;
import com.yu.common.annotation.Excel;
import com.yu.common.core.domain.base.BaseEntity;

/**
 * 教材领用与发放台账对象 tpm_textbook_receive（F9 首期）。
 */
public class TpmTextbookReceive extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 领用记录ID */
    private Long receiveId;

    /** 学期ID */
    private Long semesterId;

    /** 领用人用户ID（可选） */
    private Long receiverId;

    /** 领用人/班级代表姓名 */
    @Excel(name = "领用人")
    private String receiverName;

    /** 领用类型（1教师 2学生/班级代表） */
    @Excel(name = "领用类型", readConverterExp = "1=教师,2=学生/班级代表")
    private String receiverType;

    /** 班级ID（学生批量签收时填写） */
    private Long classId;

    /** 教材ID */
    private Long textbookId;

    /** 领用数量 */
    @Excel(name = "领用数量")
    private Integer quantity;

    /** 领用/发放时间 */
    @Excel(name = "领用时间", dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date receiveTime;

    /** 状态（0正常 1已撤销） */
    @Excel(name = "状态", readConverterExp = "0=正常,1=已撤销")
    private String status;

    /** 删除标志（0存在 2删除） */
    private String delFlag;

    /** 学期名称（联表展示） */
    @Excel(name = "学期")
    private String semesterName;

    /** 班级名称（联表展示） */
    @Excel(name = "班级")
    private String className;

    /** 教材编码（联表展示） */
    @Excel(name = "教材编码")
    private String textbookCode;

    /** 教材名称（联表展示） */
    @Excel(name = "教材名称")
    private String textbookTitle;

    public Long getReceiveId() { return receiveId; }
    public void setReceiveId(Long receiveId) { this.receiveId = receiveId; }
    public Long getSemesterId() { return semesterId; }
    public void setSemesterId(Long semesterId) { this.semesterId = semesterId; }
    public Long getReceiverId() { return receiverId; }
    public void setReceiverId(Long receiverId) { this.receiverId = receiverId; }
    public String getReceiverName() { return receiverName; }
    public void setReceiverName(String receiverName) { this.receiverName = receiverName; }
    public String getReceiverType() { return receiverType; }
    public void setReceiverType(String receiverType) { this.receiverType = receiverType; }
    public Long getClassId() { return classId; }
    public void setClassId(Long classId) { this.classId = classId; }
    public Long getTextbookId() { return textbookId; }
    public void setTextbookId(Long textbookId) { this.textbookId = textbookId; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public Date getReceiveTime() { return receiveTime; }
    public void setReceiveTime(Date receiveTime) { this.receiveTime = receiveTime; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getDelFlag() { return delFlag; }
    public void setDelFlag(String delFlag) { this.delFlag = delFlag; }
    public String getSemesterName() { return semesterName; }
    public void setSemesterName(String semesterName) { this.semesterName = semesterName; }
    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }
    public String getTextbookCode() { return textbookCode; }
    public void setTextbookCode(String textbookCode) { this.textbookCode = textbookCode; }
    public String getTextbookTitle() { return textbookTitle; }
    public void setTextbookTitle(String textbookTitle) { this.textbookTitle = textbookTitle; }
}
