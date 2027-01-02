package com.yu.tpm.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 教室借用审批动作表单（院系初审 / 教务处终审），只声明客户端可写字段。
 *
 * <p>审批端点实际只消费 body 里的 approved 与 opinion：审批人、审批时间由流程服务按登录态写入，
 * 审批阶段由端点路径（deptApprove/aaApprove）决定，因此这些字段一概不进表单——
 * 客户端若能传审批人或阶段，就等于可伪造「谁在哪个环节批的」。
 * approved 必填：缺失时旧实现按 {@code Boolean.parseBoolean("null")=false} 静默判为驳回，
 * 一次漏传即把申请打回，这里改为显式 400，避免「没表态等于驳回」的误判。
 * opinion 对应 tpm_borrow_request 的 dept_opinion/aa_opinion（varchar(500)）。</p>
 */
public class BrmBorrowApproveForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 审批结论（true 通过 / false 驳回） */
    @NotNull(message = "审批结论不能为空")
    private Boolean approved;

    /** 审批意见 */
    @Size(max = 500, message = "审批意见长度不能超过500个字符")
    private String opinion;

    public Boolean getApproved() { return approved; }
    public void setApproved(Boolean approved) { this.approved = approved; }

    public String getOpinion() { return opinion; }
    public void setOpinion(String opinion) { this.opinion = opinion; }
}
