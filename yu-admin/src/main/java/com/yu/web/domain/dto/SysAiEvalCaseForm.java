package com.yu.web.domain.dto;

import java.io.Serializable;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 智能体评测用例新增/修改表单，只声明客户端可写字段。
 *
 * <p>取代原先直接绑定 {@code SysAiEvalCase} 实体：审计四列与 searchValue/params 不再是入参入口。
 * 校验规则与实体上的注解一致，报文形状不变。</p>
 */
public class SysAiEvalCaseForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 用例ID */
    private Long caseId;

    /** 评测提问 */
    @NotBlank(message = "评测提问不能为空")
    @Size(min = 0, max = 500, message = "评测提问不能超过500个字符")
    private String question;

    /** 期望命中知识ID（逗号分隔，可空） */
    private String expectKnowledgeIds;

    /** 期望得分关键词（逗号/分号分隔，可空） */
    private String expectKeywords;

    /** 业务分类 */
    private String category;

    /** 排序 */
    private Integer sort;

    /** 是否启用（0启用 1停用） */
    private String enabled;

    /** 备注 */
    @Size(min = 0, max = 500, message = "备注长度不能超过500个字符")
    private String remark;

    public Long getCaseId() { return caseId; }
    public void setCaseId(Long caseId) { this.caseId = caseId; }

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }

    public String getExpectKnowledgeIds() { return expectKnowledgeIds; }
    public void setExpectKnowledgeIds(String expectKnowledgeIds) { this.expectKnowledgeIds = expectKnowledgeIds; }

    public String getExpectKeywords() { return expectKeywords; }
    public void setExpectKeywords(String expectKeywords) { this.expectKeywords = expectKeywords; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public Integer getSort() { return sort; }
    public void setSort(Integer sort) { this.sort = sort; }

    public String getEnabled() { return enabled; }
    public void setEnabled(String enabled) { this.enabled = enabled; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
