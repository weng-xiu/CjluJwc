package com.yu.aem.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 评教问题表单，只声明客户端可写字段。
 *
 * <p>审计列（createBy/createTime/updateBy/updateTime）来自 BaseEntity 并由服务端赋值，
 * params 是数据权限容器（${params.dataScope} 的原样拼接点），searchValue 为查询辅助字段，
 * 三者均不出现在本表单。insertAemEvaluationQuestion/updateAemEvaluationQuestion 只写
 * 问卷归属、题面与排序评分等业务列，故本表单字段与之逐一对应。</p>
 */
public class AemEvaluationQuestionForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 问题ID（编辑时必传） */
    private Long questionId;

    /** 问卷ID */
    @NotNull(message = "问卷ID不能为空")
    private Long questionnaireId;

    /** 问题类型（0单选 1多选 2评分 3文本） */
    @NotBlank(message = "问题类型不能为空")
    @Size(min = 0, max = 1, message = "问题类型长度不能超过1个字符")
    private String questionType;

    /** 问题内容 */
    @NotBlank(message = "问题内容不能为空")
    @Size(min = 0, max = 500, message = "问题内容长度不能超过500个字符")
    private String questionContent;

    /** 排序号 */
    private Integer sortOrder;

    /** 最高评分 */
    private Double maxScore;

    /** 选项JSON */
    private String optionsJson;

    /** 状态 */
    private String status;

    /** 备注 */
    private String remark;

    public Long getQuestionId() { return questionId; }
    public void setQuestionId(Long questionId) { this.questionId = questionId; }

    public Long getQuestionnaireId() { return questionnaireId; }
    public void setQuestionnaireId(Long questionnaireId) { this.questionnaireId = questionnaireId; }

    public String getQuestionType() { return questionType; }
    public void setQuestionType(String questionType) { this.questionType = questionType; }

    public String getQuestionContent() { return questionContent; }
    public void setQuestionContent(String questionContent) { this.questionContent = questionContent; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public Double getMaxScore() { return maxScore; }
    public void setMaxScore(Double maxScore) { this.maxScore = maxScore; }

    public String getOptionsJson() { return optionsJson; }
    public void setOptionsJson(String optionsJson) { this.optionsJson = optionsJson; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
