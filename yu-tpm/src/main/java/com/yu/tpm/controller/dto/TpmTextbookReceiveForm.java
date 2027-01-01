package com.yu.tpm.controller.dto;

import java.io.Serializable;
import java.util.Date;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 教材领用/发放登记表单，状态（撤销）只由撤销端点维护。
 */
public class TpmTextbookReceiveForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 领用记录ID（编辑时必传） */
    private Long receiveId;

    /** 学期ID */
    @NotNull(message = "学期不能为空")
    private Long semesterId;

    /** 领用人用户ID（可选） */
    private Long receiverId;

    /** 领用人/班级代表姓名 */
    @NotBlank(message = "领用人不能为空")
    @Size(max = 64, message = "领用人长度不能超过64个字符")
    private String receiverName;

    /** 领用类型（1教师 2学生/班级代表） */
    @NotBlank(message = "领用类型不能为空")
    private String receiverType;

    /** 班级ID（可选） */
    private Long classId;

    /** 教材ID */
    @NotNull(message = "教材不能为空")
    private Long textbookId;

    /** 领用数量 */
    @NotNull(message = "领用数量不能为空")
    @Min(value = 1, message = "领用数量必须大于0")
    private Integer quantity;

    /** 领用/发放时间 */
    private Date receiveTime;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过500个字符")
    private String remark;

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
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
