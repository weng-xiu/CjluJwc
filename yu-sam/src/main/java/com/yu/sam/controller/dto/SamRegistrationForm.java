package com.yu.sam.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotNull;

/**
 * 学期注册记录表单，只声明客户端可写字段。
 *
 * <p>registerTime 与 registerBy 是「谁在什么时候给学生办的注册」，由 batchRegister/initRegistration
 * 写入的状态机留痕（registerBy 即经办人），客户端可写即等于可伪造代办记录，故剥离；
 * 学号姓名班级院系学期名与学籍状态是联查展示字段。registerStatus/deferReason/channel 保留：
 * 编辑入口就是人工更正注册状态与延迟原因的通道。</p>
 */
public class SamRegistrationForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 注册记录ID（编辑时必传） */
    private Long registrationId;

    /** 学生ID */
    private Long studentId;

    /** 学期ID */
    @NotNull(message = "学期不能为空")
    private Long semesterId;

    /** 注册状态（0未注册 1已注册 2延迟注册） */
    private String registerStatus;

    /** 注册渠道（0管理端代办 1学生自助） */
    private String channel;

    /** 延迟/未注册原因 */
    private String deferReason;

    /** 备注 */
    private String remark;

    public Long getRegistrationId() { return registrationId; }
    public void setRegistrationId(Long registrationId) { this.registrationId = registrationId; }

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public Long getSemesterId() { return semesterId; }
    public void setSemesterId(Long semesterId) { this.semesterId = semesterId; }

    public String getRegisterStatus() { return registerStatus; }
    public void setRegisterStatus(String registerStatus) { this.registerStatus = registerStatus; }

    public String getChannel() { return channel; }
    public void setChannel(String channel) { this.channel = channel; }

    public String getDeferReason() { return deferReason; }
    public void setDeferReason(String deferReason) { this.deferReason = deferReason; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
