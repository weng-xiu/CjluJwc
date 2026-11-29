package com.yu.sam.domain.dto;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 学生门户学籍异动申请，学生、申请人、审批及流程字段一律由服务端回填。
 */
public class StudentStatusApplyRequest
{
    @NotBlank(message = "异动类型不能为空")
    @Pattern(regexp = "0|1|3", message = "门户端仅支持休学、复学或退学申请")
    private String changeType;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date changeDate;

    @NotBlank(message = "申请原因不能为空")
    @Size(max = 500, message = "申请原因长度不能超过500个字符")
    private String reason;

    public String getChangeType() { return changeType; }
    public void setChangeType(String changeType) { this.changeType = changeType; }
    public Date getChangeDate() { return changeDate; }
    public void setChangeDate(Date changeDate) { this.changeDate = changeDate; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
