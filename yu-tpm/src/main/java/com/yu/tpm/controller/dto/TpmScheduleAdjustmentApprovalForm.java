package com.yu.tpm.controller.dto;

import java.io.Serializable;

/**
 * 调停课审批动作表单（approve/reject），只声明客户端可写字段。
 *
 * <p>approve/reject 实际只消费 body 里的 approveComment —— 审批人 approveBy 取登录态、
 * 审批时间 approveTime 取服务端当前时间、approveStatus 由状态机置 1/2、adjustId 取路径变量，
 * 因此这些字段一概不进表单：客户端若能传 approveStatus/approveBy，就等于可自行宣布审批通过
 * 或伪造审批人。表单只留审批意见，与服务实现
 * {@code approve(adjustId, approveComment)} / {@code reject(adjustId, approveComment)} 对齐。</p>
 */
public class TpmScheduleAdjustmentApprovalForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 审批意见 */
    private String approveComment;

    public String getApproveComment() { return approveComment; }
    public void setApproveComment(String approveComment) { this.approveComment = approveComment; }
}
