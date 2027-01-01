package com.yu.tpm.domain;

import com.yu.common.annotation.Excel;
import com.yu.common.core.domain.base.BaseEntity;

/**
 * 班级教材征订汇总对象 tpm_textbook_order（F9 首期）。
 */
public class TpmTextbookOrder extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 征订记录ID */
    private Long orderId;

    /** 学期ID */
    private Long semesterId;

    /** 班级ID */
    private Long classId;

    /** 教材ID */
    private Long textbookId;

    /** 班级学生数 */
    @Excel(name = "班级学生数")
    private Integer studentCount;

    /** 征订册数 */
    @Excel(name = "征订册数")
    private Integer orderCount;

    /** 状态（0待确认 1已确认） */
    @Excel(name = "状态", readConverterExp = "0=待确认,1=已确认")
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

    /** 出版社（联表展示） */
    @Excel(name = "出版社")
    private String publisher;

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    public Long getSemesterId() { return semesterId; }
    public void setSemesterId(Long semesterId) { this.semesterId = semesterId; }
    public Long getClassId() { return classId; }
    public void setClassId(Long classId) { this.classId = classId; }
    public Long getTextbookId() { return textbookId; }
    public void setTextbookId(Long textbookId) { this.textbookId = textbookId; }
    public Integer getStudentCount() { return studentCount; }
    public void setStudentCount(Integer studentCount) { this.studentCount = studentCount; }
    public Integer getOrderCount() { return orderCount; }
    public void setOrderCount(Integer orderCount) { this.orderCount = orderCount; }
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
    public String getPublisher() { return publisher; }
    public void setPublisher(String publisher) { this.publisher = publisher; }
}
