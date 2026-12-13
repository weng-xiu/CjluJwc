package com.yu.system.service.impl;

import java.nio.charset.StandardCharsets;

import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.yu.common.exception.ServiceException;
import com.yu.common.office.OfficeTask;
import com.yu.common.office.OfficeTaskService;
import com.yu.common.utils.text.StringUtils;
import com.yu.system.ai.AiChatTaskRequest;
import com.yu.system.service.IAiChatTaskService;
import com.yu.system.task.AiChatTaskHandler;

/**
 * AI 问答任务提交实现：复用统一任务表、身份快照、状态机和有界队列。
 */
@Service
public class AiChatTaskServiceImpl implements IAiChatTaskService
{
    private static final int MAX_QUESTION_LENGTH = 200;

    @Autowired
    private OfficeTaskService officeTaskService;

    @Override
    public OfficeTask submit(String question, String scene)
    {
        String q = StringUtils.trimToEmpty(question);
        if (q.isEmpty() || q.length() > MAX_QUESTION_LENGTH)
        {
            throw new ServiceException("问题不能为空且长度不能超过 200 个字符");
        }
        if (!"portal".equals(scene) && !"admin".equals(scene))
        {
            throw new ServiceException("问答场景不合法");
        }

        AiChatTaskRequest request = new AiChatTaskRequest();
        request.setQuestion(q);
        request.setScene(scene);
        String digest = DigestUtils.sha256Hex(q.getBytes(StandardCharsets.UTF_8));
        return officeTaskService.submit(AiChatTaskHandler.TYPE, scene + ":" + digest, null, null, request);
    }
}
