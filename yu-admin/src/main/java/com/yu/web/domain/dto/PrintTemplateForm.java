package com.yu.web.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import com.yu.common.xss.Xss;

/**
 * 打印凭证模板新增/修改请求。
 *
 * <p>只暴露模板可编辑字段，模板ID在修改时必填；审计字段由服务端回填。</p>
 */
public class PrintTemplateForm
{
    /** 模板ID（修改时必填） */
    private Long templateId;

    /** 模板编码 */
    @NotBlank(message = "模板编码不能为空")
    @Size(max = 50, message = "模板编码长度不能超过50个字符")
    private String templateCode;

    /** 模板名称 */
    @NotBlank(message = "模板名称不能为空")
    @Size(max = 100, message = "模板名称长度不能超过100个字符")
    @Xss(message = "模板名称不能包含脚本字符")
    private String templateName;

    /** 业务类型 */
    @NotBlank(message = "业务类型不能为空")
    @Size(max = 30, message = "业务类型长度不能超过30个字符")
    private String bizType;

    /** 模板内容（Velocity HTML） */
    private String content;

    /** 状态（0正常 1停用） */
    @Size(max = 1, message = "状态值不合法")
    private String status;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过500个字符")
    private String remark;

    public Long getTemplateId()
    {
        return templateId;
    }

    public void setTemplateId(Long templateId)
    {
        this.templateId = templateId;
    }

    public String getTemplateCode()
    {
        return templateCode;
    }

    public void setTemplateCode(String templateCode)
    {
        this.templateCode = templateCode;
    }

    public String getTemplateName()
    {
        return templateName;
    }

    public void setTemplateName(String templateName)
    {
        this.templateName = templateName;
    }

    public String getBizType()
    {
        return bizType;
    }

    public void setBizType(String bizType)
    {
        this.bizType = bizType;
    }

    public String getContent()
    {
        return content;
    }

    public void setContent(String content)
    {
        this.content = content;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public String getRemark()
    {
        return remark;
    }

    public void setRemark(String remark)
    {
        this.remark = remark;
    }
}
