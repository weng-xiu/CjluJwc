package com.yu.sam.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotNull;

/**
 * 证书补办申请表单，只声明客户端可写字段。
 *
 * <p>applyStatus 由 submitApply 置为「待受理」，newCertId 由 approve 回填，
 * auditBy/auditTime/auditOpinion 是受理留痕，均由受理/驳回链路改写；
 * 学号姓名与原证书编号/类型/补办编号为联查展示字段。以上字段刻意不出现在本表单。</p>
 */
public class SamCertReissueApplyForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 学生ID */
    @NotNull(message = "学生ID不能为空")
    private Long studentId;

    /** 原证书ID */
    @NotNull(message = "原证书不能为空")
    private Long origCertId;

    /** 补办原因 */
    private String reason;

    /** 备注 */
    private String remark;

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public Long getOrigCertId() { return origCertId; }
    public void setOrigCertId(Long origCertId) { this.origCertId = origCertId; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
