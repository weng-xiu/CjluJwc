package com.yu.aem.controller.dto;

import java.io.Serializable;
import java.util.Date;
import java.util.List;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.yu.aem.domain.AemEvaluationQuestion;

/**
 * 评教问卷配置表单，只声明客户端可写字段。
 *
 * <p>questionCount 由 saveQuestions 按题目集合大小回写（先插后改，客户端值必被覆盖）；
 * completed 是门户「我已评教」展示用的非数据库字段；
 * 审计列（createBy/createTime/updateBy/updateTime）与 params 来自 BaseEntity，由服务端赋值。
 * questions 是主子表联动的子表集合，updateAemEvaluationQuestion 依据它是否存在决定是否同步子表，
 * 属客户端必传项，故保留。</p>
 */
public class AemEvaluationQuestionnaireForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 问卷ID（编辑时必传） */
    private Long questionnaireId;

    /** 学期ID */
    private Long semesterId;

    /** 问卷标题 */
    @NotBlank(message = "问卷标题不能为空")
    @Size(min = 0, max = 200, message = "问卷标题长度不能超过200个字符")
    private String title;

    /** 问卷说明 */
    @Size(min = 0, max = 500, message = "问卷说明长度不能超过500个字符")
    private String description;

    /** 满分 */
    private Double fullScore;

    /** 评教开始时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date startTime;

    /** 评教结束时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date endTime;

    /** 评教状态（0未开始 1进行中 2已结束） */
    private String evalStatus;

    /** 是否匿名（0实名 1匿名） */
    private String isAnonymous;

    /** 状态 */
    private String status;

    /** 子表：评教题目 */
    private List<AemEvaluationQuestion> questions;

    /** 备注 */
    private String remark;

    public Long getQuestionnaireId() { return questionnaireId; }
    public void setQuestionnaireId(Long questionnaireId) { this.questionnaireId = questionnaireId; }

    public Long getSemesterId() { return semesterId; }
    public void setSemesterId(Long semesterId) { this.semesterId = semesterId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Double getFullScore() { return fullScore; }
    public void setFullScore(Double fullScore) { this.fullScore = fullScore; }

    public Date getStartTime() { return startTime; }
    public void setStartTime(Date startTime) { this.startTime = startTime; }

    public Date getEndTime() { return endTime; }
    public void setEndTime(Date endTime) { this.endTime = endTime; }

    public String getEvalStatus() { return evalStatus; }
    public void setEvalStatus(String evalStatus) { this.evalStatus = evalStatus; }

    public String getIsAnonymous() { return isAnonymous; }
    public void setIsAnonymous(String isAnonymous) { this.isAnonymous = isAnonymous; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public List<AemEvaluationQuestion> getQuestions() { return questions; }
    public void setQuestions(List<AemEvaluationQuestion> questions) { this.questions = questions; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
