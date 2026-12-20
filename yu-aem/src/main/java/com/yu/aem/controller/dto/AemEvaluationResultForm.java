package com.yu.aem.controller.dto;

import java.io.Serializable;
import java.util.Date;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * 评教结果表单，只声明客户端可写字段。
 *
 * <p>审计列（createBy/createTime/updateBy/updateTime）来自 BaseEntity 并由服务端赋值，
 * params 是数据权限容器，searchValue 为查询辅助字段，三者均不出现在本表单。
 * insertAemEvaluationResult/updateAemEvaluationResult 只写问卷/课程/教师/学生归属与评分评语，
 * 与本表单字段逐一对应。</p>
 */
public class AemEvaluationResultForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 结果ID（编辑时必传） */
    private Long resultId;

    /** 问卷ID */
    @NotNull(message = "问卷ID不能为空")
    private Long questionnaireId;

    /** 课程ID */
    @NotNull(message = "课程ID不能为空")
    private Long courseId;

    /** 教师ID */
    @NotNull(message = "教师ID不能为空")
    private Long teacherId;

    /** 学生ID */
    private Long studentId;

    /** 总评分 */
    private Double totalScore;

    /** 评教时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date evalDate;

    /** 评语建议 */
    @Size(min = 0, max = 500, message = "评语建议长度不能超过500个字符")
    private String comment;

    /** 状态 */
    private String status;

    /** 备注 */
    private String remark;

    public Long getResultId() { return resultId; }
    public void setResultId(Long resultId) { this.resultId = resultId; }

    public Long getQuestionnaireId() { return questionnaireId; }
    public void setQuestionnaireId(Long questionnaireId) { this.questionnaireId = questionnaireId; }

    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }

    public Long getTeacherId() { return teacherId; }
    public void setTeacherId(Long teacherId) { this.teacherId = teacherId; }

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public Double getTotalScore() { return totalScore; }
    public void setTotalScore(Double totalScore) { this.totalScore = totalScore; }

    public Date getEvalDate() { return evalDate; }
    public void setEvalDate(Date evalDate) { this.evalDate = evalDate; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
