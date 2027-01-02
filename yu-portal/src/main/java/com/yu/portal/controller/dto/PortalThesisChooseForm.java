package com.yu.portal.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotNull;

/**
 * 门户论文选题表单。学生身份取登录学籍，只有题目由客户端选择，故仅声明 topicId。
 */
public class PortalThesisChooseForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 选题题目ID */
    @NotNull(message = "选题题目不能为空")
    private Long topicId;

    public Long getTopicId() { return topicId; }
    public void setTopicId(Long topicId) { this.topicId = topicId; }
}
