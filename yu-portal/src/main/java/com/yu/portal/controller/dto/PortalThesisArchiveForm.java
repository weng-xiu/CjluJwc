package com.yu.portal.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 门户论文成绩归档表单。总分与答辩分由教务/指导教师录入并归档，归档后不可再改。
 */
public class PortalThesisArchiveForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 论文档案ID */
    @NotNull(message = "论文档案ID不能为空")
    private Long thesisId;

    /** 论文总分 */
    private Double totalScore;

    /** 答辩成绩 */
    private Double defenseScore;

    /** 归档意见 */
    @Size(max = 500, message = "归档意见长度不能超过500个字符")
    private String opinion;

    public Long getThesisId() { return thesisId; }
    public void setThesisId(Long thesisId) { this.thesisId = thesisId; }

    public Double getTotalScore() { return totalScore; }
    public void setTotalScore(Double totalScore) { this.totalScore = totalScore; }

    public Double getDefenseScore() { return defenseScore; }
    public void setDefenseScore(Double defenseScore) { this.defenseScore = defenseScore; }

    public String getOpinion() { return opinion; }
    public void setOpinion(String opinion) { this.opinion = opinion; }
}
