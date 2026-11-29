package com.yu.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;

import org.apache.commons.codec.digest.DigestUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.common.exception.ServiceException;
import com.yu.common.office.OfficeTask;
import com.yu.common.office.OfficeTaskService;
import com.yu.system.ai.AiChatTaskRequest;
import com.yu.system.task.AiChatTaskHandler;

/**
 * AI 问答任务提交测试：问题归一化、场景白名单、哈希业务键与请求参数固化。
 */
@ExtendWith(MockitoExtension.class)
class AiChatTaskServiceImplTest
{
    @Mock
    private OfficeTaskService officeTaskService;

    @InjectMocks
    private AiChatTaskServiceImpl service;

    @Test
    @DisplayName("提交任务trim问题并以场景加SHA-256作为业务键")
    void submit_normalizesQuestionAndHashesBizKey()
    {
        OfficeTask task = new OfficeTask();
        task.setTaskId(41L);
        String question = "选课时间";
        String digest = DigestUtils.sha256Hex(question.getBytes(StandardCharsets.UTF_8));
        when(officeTaskService.submit(eq(AiChatTaskHandler.TYPE), eq("portal:" + digest),
                isNull(), isNull(), any(AiChatTaskRequest.class))).thenReturn(task);

        OfficeTask result = service.submit("  选课时间  ", "portal");

        assertSame(task, result);
        ArgumentCaptor<Object> requestCaptor = ArgumentCaptor.forClass(Object.class);
        verify(officeTaskService).submit(eq(AiChatTaskHandler.TYPE), eq("portal:" + digest),
                isNull(), isNull(), requestCaptor.capture());
        AiChatTaskRequest request = (AiChatTaskRequest) requestCaptor.getValue();
        assertEquals(question, request.getQuestion());
        assertEquals("portal", request.getScene());
        assertFalse(digest.contains(question));
    }

    @Test
    @DisplayName("空白问题与超过200字符的问题均在提交前拒绝")
    void submit_rejectsInvalidQuestion()
    {
        assertThrows(ServiceException.class, () -> service.submit("   ", "portal"));
        assertThrows(ServiceException.class, () -> service.submit("问".repeat(201), "portal"));
        verifyNoInteractions(officeTaskService);
    }

    @Test
    @DisplayName("非portal/admin场景不进入统一任务表")
    void submit_rejectsUnknownScene()
    {
        ServiceException error = assertThrows(ServiceException.class,
                () -> service.submit("选课时间", "unknown"));
        assertEquals("问答场景不合法", error.getMessage());
        verifyNoInteractions(officeTaskService);
    }
}
