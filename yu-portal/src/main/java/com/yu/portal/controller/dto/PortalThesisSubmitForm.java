package com.yu.portal.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 门户论文环节材料提交表单（开题、中期、答辩）。归属校验按 thesisId 判定，故必填。
 */
public class PortalThesisSubmitForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 论文档案ID */
    @NotNull(message = "论文档案ID不能为空")
    private Long thesisId;

    /** 环节（开题/中期/答辩） */
    @NotBlank(message = "环节不能为空")
    private String stage;

    /** 材料标题 */
    @Size(max = 200, message = "材料标题长度不能超过200个字符")
    private String title;

    /** 材料内容 */
    @Size(max = 2000, message = "材料内容长度不能超过2000个字符")
    private String content;

    /** 附件地址 */
    @Size(max = 500, message = "附件地址长度不能超过500个字符")
    private String attachment;

    public Long getThesisId() { return thesisId; }
    public void setThesisId(Long thesisId) { this.thesisId = thesisId; }

    public String getStage() { return stage; }
    public void setStage(String stage) { this.stage = stage; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getAttachment() { return attachment; }
    public void setAttachment(String attachment) { this.attachment = attachment; }
}
