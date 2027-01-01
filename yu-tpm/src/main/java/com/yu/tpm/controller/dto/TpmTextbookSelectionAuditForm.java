package com.yu.tpm.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 教材选用审核表单（院系初审 / 教务处审定共用）。
 */
public class TpmTextbookSelectionAuditForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 选用记录ID */
    @NotNull(message = "选用记录ID不能为空")
    private Long selectionId;

    /** 是否通过（true 通过，false 退回） */
    @NotNull(message = "审核结论不能为空")
    private Boolean approved;

    /** 审核意见 */
    @Size(max = 500, message = "审核意见长度不能超过500个字符")
    private String remark;

    public Long getSelectionId() { return selectionId; }
    public void setSelectionId(Long selectionId) { this.selectionId = selectionId; }
    public Boolean getApproved() { return approved; }
    public void setApproved(Boolean approved) { this.approved = approved; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
