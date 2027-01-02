package com.yu.web.domain.dto;

import java.io.Serializable;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * AI 知识库条目新增/修改表单，只声明客户端可写字段。
 *
 * <p>取代原先直接绑定 {@code SysAiKnowledge} 实体：审计四列与 searchValue/params 不再是入参入口；
 * hitCount（累计命中次数，由检索链路自增）与 summary（列表查询用的正文摘要投影）
 * 也不再接受请求体写入。校验规则与实体上的注解一致，报文形状不变。</p>
 */
public class SysAiKnowledgeForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 知识ID */
    private Long knowledgeId;

    /** 分类（字典 sys_ai_category） */
    @NotBlank(message = "知识分类不能为空")
    private String category;

    /** 标准问题/条目标题 */
    @NotBlank(message = "条目名称不能为空")
    @Size(min = 0, max = 200, message = "条目名称长度不能超过200个字符")
    private String title;

    /** 检索关键词（逗号分隔） */
    private String keywords;

    /** 解答正文 */
    @NotBlank(message = "解答正文不能为空")
    private String content;

    /** 依据来源 */
    private String source;

    /** 参考链接 */
    private String refUrl;

    /** 展示顺序 */
    private Integer orderNum;

    /** 状态（0启用 1停用） */
    private String status;

    /** 备注 */
    @Size(min = 0, max = 500, message = "备注长度不能超过500个字符")
    private String remark;

    public Long getKnowledgeId() { return knowledgeId; }
    public void setKnowledgeId(Long knowledgeId) { this.knowledgeId = knowledgeId; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getKeywords() { return keywords; }
    public void setKeywords(String keywords) { this.keywords = keywords; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getRefUrl() { return refUrl; }
    public void setRefUrl(String refUrl) { this.refUrl = refUrl; }

    public Integer getOrderNum() { return orderNum; }
    public void setOrderNum(Integer orderNum) { this.orderNum = orderNum; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
