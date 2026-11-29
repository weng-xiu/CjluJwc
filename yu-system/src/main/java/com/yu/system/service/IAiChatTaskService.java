package com.yu.system.service;

import com.yu.common.office.OfficeTask;

/**
 * AI 问答异步任务提交服务。
 */
public interface IAiChatTaskService
{
    /** 固定任务类型与提问场景，先落库再派发到 AI 线程池。 */
    OfficeTask submit(String question, String scene);
}
