package com.yu.portal.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 门户评教提交表单，只声明客户端可写字段。
 *
 * <p>studentId 由 PortalEvaluationController.submit 按登录态（getUserId）覆盖绑定 ——
 * 表单若声明它，学生就能以他人学号提交评教（重复提交校验也是按 studentId 判的，
 * 可写即等于绕过「同一学生对同一问卷只评一次」）；evalDate 评教时间由服务端取当前时间；
 * 审计四列与 params/searchValue 来自 BaseEntity，由服务端审计与数据权限填充。
 * questionnaireId/courseId/teacherId 是学生评教时选择的问卷、课程与任课教师，
 * 服务端不回填，故保留（校验注解与实体 getter 一致，均为必填）。</p>
 */
public class PortalEvaluationForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 问卷ID */
    @NotNull(message = "问卷ID不能为空")
    private Long questionnaireId;

    /** 课程ID */
    @NotNull(message = "课程ID不能为空")
    private Long courseId;

    /** 教师ID */
    @NotNull(message = "教师ID不能为空")
    private Long teacherId;

    /** 总评分 */
    private Double totalScore;

    /** 评语建议 */
    @Size(min = 0, max = 500, message = "评语建议长度不能超过500个字符")
    private String comment;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getQuestionnaireId() { return questionnaireId; }
    public void setQuestionnaireId(Long questionnaireId) { this.questionnaireId = questionnaireId; }

    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }

    public Long getTeacherId() { return teacherId; }
    public void setTeacherId(Long teacherId) { this.teacherId = teacherId; }

    public Double getTotalScore() { return totalScore; }
    public void setTotalScore(Double totalScore) { this.totalScore = totalScore; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
