package com.yu.portal.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 门户论文查重结果登记表单。查重结果只记录分数与查重单附件，不涉及环节通过判定。
 */
public class PortalThesisCheckForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 论文档案ID */
    @NotNull(message = "论文档案ID不能为空")
    private Long thesisId;

    /** 查重率/查重分数 */
    private Double score;

    /** 查重单附件地址 */
    @Size(max = 500, message = "附件地址长度不能超过500个字符")
    private String attachment;

    /** 登记说明 */
    @Size(max = 500, message = "登记说明长度不能超过500个字符")
    private String opinion;

    public Long getThesisId() { return thesisId; }
    public void setThesisId(Long thesisId) { this.thesisId = thesisId; }

    public Double getScore() { return score; }
    public void setScore(Double score) { this.score = score; }

    public String getAttachment() { return attachment; }
    public void setAttachment(String attachment) { this.attachment = attachment; }

    public String getOpinion() { return opinion; }
    public void setOpinion(String opinion) { this.opinion = opinion; }
}
