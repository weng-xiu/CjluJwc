package com.yu.tpm.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotNull;

/**
 * 选课冲突检测表单，只声明客户端可写字段。
 *
 * <p>与 {@link TpmSelectionEnrollForm} 的差别只在 studentId：冲突检测是「预检」，
 * 门户移动端在登录态下只传 courseOfferingId + roundId（学生身份由门户侧解析），
 * 管理端代选时才额外传 studentId 做「已选课程比对」；若此处强制 studentId 必填，
 * 门户预检会直接被 400 挡住。因此这里只要求定位开课与轮次，studentId 缺省即跳过个人已选比对。</p>
 */
public class TpmSelectionConflictCheckForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 学生ID（可选：管理端代选时用于比对已选课程） */
    private Long studentId;

    /** 开课ID */
    @NotNull(message = "开课ID不能为空")
    private Long courseOfferingId;

    /** 轮次ID */
    @NotNull(message = "轮次ID不能为空")
    private Long roundId;

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public Long getCourseOfferingId() { return courseOfferingId; }
    public void setCourseOfferingId(Long courseOfferingId) { this.courseOfferingId = courseOfferingId; }

    public Long getRoundId() { return roundId; }
    public void setRoundId(Long roundId) { this.roundId = roundId; }
}
