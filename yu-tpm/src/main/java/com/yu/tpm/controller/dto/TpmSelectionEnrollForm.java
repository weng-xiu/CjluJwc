package com.yu.tpm.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotNull;

/**
 * 选课冲突检测/带验证选课表单，只声明客户端可写字段。
 *
 * <p>本表单只覆盖 {@code /tpm/enroll/validate} 与 {@code /tpm/enroll/enrollWithValidation}
 * 两个端点实际消费的入参（studentId/courseOfferingId/roundId/priority）：
 * 前者只做冲突检测，后者按「学生+开课+轮次(+志愿优先级)」走选课状态机。
 * 抽签结果 lotteryResult、结果状态 resultStatus、候补排名 waitlistRank、退课时间 dropTime
 * 由抽签/递补/dropCourse 服务端回写，是状态判定判据，故不进表单；
 * selectTime 由选课事务写入、enrollId 由库自增，同样不进；
 * studentCode/studentName/courseName/roundName 为联表展示字段，不落库；
 * 审计四列与 delFlag 由服务端/软删接口负责。
 * 这里的 studentId 与管理端代选语义一致：教务处/辅导员按名单代学生选课，
 * 门户侧的学生身份绑定见 PortalSelectionForm（studentId 取自登录态）。</p>
 */
public class TpmSelectionEnrollForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 学生ID */
    @NotNull(message = "学生ID不能为空")
    private Long studentId;

    /** 开课ID */
    @NotNull(message = "开课ID不能为空")
    private Long courseOfferingId;

    /** 轮次ID */
    @NotNull(message = "轮次ID不能为空")
    private Long roundId;

    /** F2-2：志愿优先级（1为第一志愿，数值越小优先级越高） */
    private Integer priority;

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public Long getCourseOfferingId() { return courseOfferingId; }
    public void setCourseOfferingId(Long courseOfferingId) { this.courseOfferingId = courseOfferingId; }

    public Long getRoundId() { return roundId; }
    public void setRoundId(Long roundId) { this.roundId = roundId; }

    public Integer getPriority() { return priority; }
    public void setPriority(Integer priority) { this.priority = priority; }
}
