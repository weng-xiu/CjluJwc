package com.yu.portal.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotNull;

/**
 * 门户选课表单，只声明客户端可写字段。
 *
 * <p>门户选课的身份一律取自登录态（getUserId()），故 studentId 不进表单 —— 否则学生可在
 * 请求体里塞别人的学号代选；选课结果状态/抽签结果/候补排名/退课时间由
 * enrollWithValidation、抽签、dropCourse、promoteWaitlist 服务端回写，均为状态机判据，
 * 同样不进表单。roundId 不加 @NotNull：门户 /enroll 当前允许在无开放轮次时提交
 * （roundId 缺省落库为空），加必填会改变既有行为，轮次合法性仍由 Service 校验。</p>
 */
public class PortalSelectionForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 开课ID */
    @NotNull(message = "开课ID不能为空")
    private Long courseOfferingId;

    /** 轮次ID */
    private Long roundId;

    public Long getCourseOfferingId() { return courseOfferingId; }
    public void setCourseOfferingId(Long courseOfferingId) { this.courseOfferingId = courseOfferingId; }

    public Long getRoundId() { return roundId; }
    public void setRoundId(Long roundId) { this.roundId = roundId; }
}
