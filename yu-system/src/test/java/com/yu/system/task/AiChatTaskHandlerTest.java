package com.yu.system.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.alibaba.fastjson2.JSON;
import com.yu.common.exception.ServiceException;
import com.yu.common.office.OfficeTaskContext;
import com.yu.common.office.OfficeTaskHandler;
import com.yu.common.office.OfficeTaskResult;
import com.yu.system.ai.AiAnswer;
import com.yu.system.ai.AiChatTaskRequest;
import com.yu.system.service.impl.SysAiChatServiceImpl;

/**
 * AI 问答异步处理器测试：固定走 AI 执行池，沿用原问答编排并返回可轮询的 JSON 结果。
 */
@ExtendWith(MockitoExtension.class)
class AiChatTaskHandlerTest
{
    @Mock
    private SysAiChatServiceImpl sysAiChatService;

    @Mock
    private OfficeTaskContext context;

    @InjectMocks
    private AiChatTaskHandler handler;

    @Test
    @DisplayName("Handler声明ai-chat类型与独立AI执行池")
    void metadata_usesAiExecutor()
    {
        assertEquals(AiChatTaskHandler.TYPE, handler.type());
        assertEquals(OfficeTaskHandler.EXECUTOR_AI, handler.executor());
    }

    @Test
    @DisplayName("执行时沿用当前身份快照调用问答服务并序列化完整应答")
    void execute_serializesAnswer()
    {
        AiChatTaskRequest request = new AiChatTaskRequest();
        request.setQuestion("学位授予条件是什么");
        request.setScene("admin");
        AiAnswer answer = new AiAnswer();
        answer.setQuestion(request.getQuestion());
        answer.setAnswer("详见学位授予办法");
        answer.setAnswerSource(AiAnswer.SOURCE_EXTRACT);
        when(context.request(AiChatTaskRequest.class)).thenReturn(request);
        when(sysAiChatService.ask(request.getQuestion(), 0, "admin")).thenReturn(answer);

        OfficeTaskResult result = handler.execute(context);

        AiAnswer payload = JSON.parseObject(result.getResultJson(), AiAnswer.class);
        assertEquals("详见学位授予办法", payload.getAnswer());
        assertEquals(AiAnswer.SOURCE_EXTRACT, payload.getAnswerSource());
        assertEquals(1, result.getProcessedCount());
        assertEquals(1, result.getTotalCount());
        verify(sysAiChatService).ask(request.getQuestion(), 0, "admin");
    }

    @Test
    @DisplayName("请求或场景缺失时拒绝执行，不触发问答服务")
    void execute_rejectsInvalidRequest()
    {
        when(context.request(AiChatTaskRequest.class)).thenReturn(null);
        assertThrows(ServiceException.class, () -> handler.execute(context));

        AiChatTaskRequest request = new AiChatTaskRequest();
        request.setQuestion("选课时间");
        request.setScene("unknown");
        when(context.request(AiChatTaskRequest.class)).thenReturn(request);
        assertThrows(ServiceException.class, () -> handler.execute(context));
        verifyNoInteractions(sysAiChatService);
    }
}
