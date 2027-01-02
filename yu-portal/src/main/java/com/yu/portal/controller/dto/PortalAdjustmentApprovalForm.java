package com.yu.portal.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.Size;

/**
 * 门户调停课审批动作表单（approve/reject），只声明客户端可写字段。
 *
 * <p>approve/reject 只消费 body 里的 approveComment —— 审批人 approveBy 由
 * TpmScheduleAdjustmentServiceImpl 取登录态、approveTime 取服务端当前时间、
 * approveStatus 由状态机置 1/2、adjustId 取路径变量，这些一概不进表单：
 * 客户端若能传 approveStatus/approveBy，就能自行宣布审批通过或伪造审批人。
 * 与 {@link PortalAdjustmentForm}（申请表单）分开，避免申请字段在审批入口被意外复用。</p>
 */
public class PortalAdjustmentApprovalForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 审批意见 */
    @Size(max = 500, message = "审批意见长度不能超过500个字符")
    private String approveComment;

    public String getApproveComment() { return approveComment; }
    public void setApproveComment(String approveComment) { this.approveComment = approveComment; }
}
