package com.yu.tpm.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 班级教材征订汇总表单。
 */
public class TpmTextbookOrderForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 征订记录ID（编辑时必传） */
    private Long orderId;

    /** 学期ID */
    @NotNull(message = "学期不能为空")
    private Long semesterId;

    /** 班级ID */
    @NotNull(message = "班级不能为空")
    private Long classId;

    /** 教材ID */
    @NotNull(message = "教材不能为空")
    private Long textbookId;

    /** 班级学生数 */
    @Min(value = 0, message = "班级学生数不能为负数")
    private Integer studentCount;

    /** 征订册数 */
    @Min(value = 0, message = "征订册数不能为负数")
    private Integer orderCount;

    /** 状态（0待确认 1已确认） */
    private String status;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过500个字符")
    private String remark;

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
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
