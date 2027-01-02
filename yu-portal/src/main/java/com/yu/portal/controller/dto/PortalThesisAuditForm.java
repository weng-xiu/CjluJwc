package com.yu.portal.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 门户论文环节审核表单（开题、中期检查、答辩）。审核权限按 thesisId 判定，故必填。
 */
public class PortalThesisAuditForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 论文档案ID */
    @NotNull(message = "论文档案ID不能为空")
    private Long thesisId;

    /** 环节（开题/中期/答辩） */
    @NotBlank(message = "环节不能为空")
    private String stage;

    /** 是否通过 */
    private Boolean pass;

    /** 本环节成绩 */
    private Double score;

    /** 审核意见 */
    @Size(max = 500, message = "审核意见长度不能超过500个字符")
    private String opinion;

    public Long getThesisId() { return thesisId; }
    public void setThesisId(Long thesisId) { this.thesisId = thesisId; }

    public String getStage() { return stage; }
    public void setStage(String stage) { this.stage = stage; }

    public Boolean getPass() { return pass; }
    public void setPass(Boolean pass) { this.pass = pass; }

    public Double getScore() { return score; }
    public void setScore(Double score) { this.score = score; }

    public String getOpinion() { return opinion; }
    public void setOpinion(String opinion) { this.opinion = opinion; }
}
