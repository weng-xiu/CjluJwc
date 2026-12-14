package com.yu.system.task;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.alibaba.fastjson2.JSON;
import com.yu.common.exception.ServiceException;
import com.yu.common.office.OfficeTaskContext;
import com.yu.common.office.OfficeTaskHandler;
import com.yu.common.office.OfficeTaskResult;
import com.yu.common.utils.text.StringUtils;
import com.yu.system.ai.AiAnswer;
import com.yu.system.ai.AiChatTaskRequest;
import com.yu.system.service.impl.SysAiChatServiceImpl;

/**
 * AI 问答任务处理器：沿用现有作答编排与本地抽取式降级，只负责异步边界。
 */
@Service
public class AiChatTaskHandler implements OfficeTaskHandler
{
    public static final String TYPE = "ai-chat";

    @Autowired
    private SysAiChatServiceImpl sysAiChatService;

    @Override
    public String type()
    {
        return TYPE;
    }

    @Override
    public String executor()
    {
        return EXECUTOR_AI;
    }

    @Override
    public OfficeTaskResult execute(OfficeTaskContext context)
    {
        AiChatTaskRequest request = context.request(AiChatTaskRequest.class);
        if (request == null || StringUtils.isBlank(request.getQuestion()))
        {
            throw new ServiceException("AI 问答任务参数缺失");
        }
        if (!"portal".equals(request.getScene()) && !"admin".equals(request.getScene()))
        {
            throw new ServiceException("AI 问答任务场景不合法");
        }

        AiAnswer answer = sysAiChatService.ask(request.getQuestion(), 0, request.getScene());
        return OfficeTaskResult.message(JSON.toJSONString(answer), 1, 1);
    }
}
