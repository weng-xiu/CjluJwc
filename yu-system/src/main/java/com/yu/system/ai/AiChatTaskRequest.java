package com.yu.system.ai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * AI 异步问答任务参数。question 来自客户端，scene 由服务端按入口固定。
 */
public class AiChatTaskRequest
{
    @NotBlank(message = "问题不能为空")
    @Size(max = 200, message = "问题长度不能超过 200 个字符")
    private String question;

    private String scene;

    public String getQuestion()
    {
        return question;
    }

    public void setQuestion(String question)
    {
        this.question = question;
    }

    public String getScene()
    {
        return scene;
    }

    public void setScene(String scene)
    {
        this.scene = scene;
    }
}
