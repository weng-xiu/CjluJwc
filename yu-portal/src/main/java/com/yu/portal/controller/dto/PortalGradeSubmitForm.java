package com.yu.portal.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotNull;

/**
 * 门户成绩暂存/提交表单。
 *
 * <p>只承载「按成绩记录ID 回写平时/期末成绩」这一动作：与 {@link PortalGradeEntryForm}
 * 分开是因为二者语义不同 —— entry 是新增/修改整行成绩，submit 只更新已存在记录的分数。
 * recordId 必须显式校验：updateAemGradeRecord 的 SQL 以 grade_id 为唯一条件，
 * 缺失时既写不到任何行、也不会报错，静默丢失教师刚录的分数。</p>
 */
public class PortalGradeSubmitForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 成绩记录ID */
    @NotNull(message = "成绩记录ID不能为空")
    private Long recordId;

    /** 平时成绩 */
    private Double regularScore;

    /** 期末成绩（落库字段为 exam_score） */
    private Double finalScore;

    public Long getRecordId() { return recordId; }
    public void setRecordId(Long recordId) { this.recordId = recordId; }

    public Double getRegularScore() { return regularScore; }
    public void setRegularScore(Double regularScore) { this.regularScore = regularScore; }

    public Double getFinalScore() { return finalScore; }
    public void setFinalScore(Double finalScore) { this.finalScore = finalScore; }
}
