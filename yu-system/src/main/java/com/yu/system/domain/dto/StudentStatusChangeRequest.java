package com.yu.system.domain.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import com.yu.common.enums.StudentStatus;
import com.yu.common.validation.EnumValue;

/**
 * 学籍状态变更请求，状态码以 StudentStatus 为唯一白名单。
 */
public class StudentStatusChangeRequest
{
    @NotNull(message = "学生ID不能为空")
    @Positive(message = "学生ID必须大于0")
    private Long studentId;

    @NotNull(message = "学籍状态不能为空")
    @EnumValue(enumClass = StudentStatus.class, message = "学籍状态不在允许的白名单内")
    private String studentStatus;

    @Size(max = 255, message = "备注长度不能超过255个字符")
    private String remark;

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }
    public String getStudentStatus() { return studentStatus; }
    public void setStudentStatus(String studentStatus) { this.studentStatus = studentStatus; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
