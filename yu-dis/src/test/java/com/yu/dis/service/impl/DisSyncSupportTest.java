package com.yu.dis.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;

import com.yu.common.utils.security.SecurityUtils;
import com.yu.dis.domain.DisDataExchangeLog;
import com.yu.dis.domain.DisSyncTask;
import com.yu.dis.mapper.DisDataExchangeLogMapper;
import com.yu.system.domain.SysMessage;
import com.yu.system.notify.MessagePushedEvent;

/**
 * {@link DisSyncSupport} 纯逻辑单测（V8.33 覆盖率增强）。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DisSyncSupportTest {

    @Mock
    private ApplicationEventPublisher publisher;

    @Mock
    private DisDataExchangeLogMapper exchangeLogMapper;

    private DisSyncTask task(String name) {
        DisSyncTask task = new DisSyncTask();
        task.setTaskId(11L);
        task.setTaskName(name);
        task.setSystemId(33L);
        task.setInterfaceId(22L);
        return task;
    }

    @Test
    @DisplayName("模板替换：null/空文本原样返回，URL 编码与未知占位符保留")
    void resolveTemplate() {
        assertNull(DisSyncSupport.resolveTemplate(null, new HashMap<>(), true));
        assertEquals("", DisSyncSupport.resolveTemplate("", new HashMap<>(), true));

        Map<String, String> vars = new HashMap<>();
        vars.put("batchNo", "B 1");
        vars.put("date", "2027-01-01");
        assertEquals("/sync/B+1?d=2027-01-01&x=${unknown}",
                DisSyncSupport.resolveTemplate("/sync/${batchNo}?d=${date}&x=${unknown}", vars, true));
        assertEquals("{\"batch\":\"B 1\"}", DisSyncSupport.resolveTemplate("{\"batch\":\"${batchNo}\"}", vars, false));
        assertEquals("/plain", DisSyncSupport.resolveTemplate("/plain", vars, false));
    }

    @Test
    @DisplayName("URL 拼装：空路径、绝对地址、无/空白 baseUrl 及各斜杠组合")
    void buildRequestUrl() {
        assertNull(DisSyncSupport.buildRequestUrl("http://base", null));
        assertEquals("http://x/a", DisSyncSupport.buildRequestUrl("http://base", "http://x/a"));
        assertEquals("https://x/a", DisSyncSupport.buildRequestUrl("http://base", "https://x/a"));
        assertEquals("/rel", DisSyncSupport.buildRequestUrl(null, "/rel"));
        assertEquals("rel", DisSyncSupport.buildRequestUrl("   ", "rel"));
        assertEquals("http://b/p", DisSyncSupport.buildRequestUrl(" http://b/ ", "/p"));
        assertEquals("http://b/p", DisSyncSupport.buildRequestUrl("http://b", "p"));
        assertEquals("http://b/p", DisSyncSupport.buildRequestUrl("http://b/", "p"));
    }

    @Test
    @DisplayName("Cron 计算：null/空白/非法返回 null，合法表达式返回下次时间")
    void computeNextExecuteTime() {
        Date from = new Date(1_700_000_000_000L);
        assertNull(DisSyncSupport.computeNextExecuteTime(null, from));
        assertNull(DisSyncSupport.computeNextExecuteTime("   ", from));
        assertNull(DisSyncSupport.computeNextExecuteTime("not-a-cron", from));
        assertNotNull(DisSyncSupport.computeNextExecuteTime("0 0/5 * * * ?", from));
    }

    @Test
    @DisplayName("失败告警：null/空错误文案兜底未知错误，超长内容截断，发布异常不抛出")
    void sendSyncAlert() {
        DisSyncSupport.sendSyncAlert(publisher, 9L, task("学籍同步"), "B1", null, false);
        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(publisher).publishEvent(captor.capture());
        SysMessage first = ((MessagePushedEvent) captor.getValue()).getMessage();
        assertEquals(9L, first.getReceiverId());
        assertEquals("0", first.getMsgType());
        assertEquals("dis_sync", first.getBusinessType());
        assertEquals(11L, first.getBusinessId());
        assertTrue(first.getContent().contains("未知错误"));

        StringBuilder longName = new StringBuilder();
        for (int i = 0; i < 400; i++) {
            longName.append('长');
        }
        StringBuilder longError = new StringBuilder();
        for (int i = 0; i < 200; i++) {
            longError.append('错');
        }
        DisSyncSupport.sendSyncAlert(publisher, 9L, task(longName.toString()), "B2", longError.toString(), true);
        ArgumentCaptor<Object> longCaptor = ArgumentCaptor.forClass(Object.class);
        verify(publisher, org.mockito.Mockito.times(2)).publishEvent(longCaptor.capture());
        SysMessage second = ((MessagePushedEvent) longCaptor.getAllValues().get(1)).getMessage();
        assertEquals(490, second.getContent().length());
        assertTrue(second.getTitle().startsWith("[重推失败] "));

        doThrow(new IllegalStateException("push down")).when(publisher).publishEvent(any(Object.class));
        DisSyncSupport.sendSyncAlert(publisher, 9L, task("异常告警"), "B3", "err", false);
    }

    @Test
    @DisplayName("交换日志：超长 URL/响应/错误截断、撤销重推标记与空值默认；写入异常被捕获")
    void writeExchangeLog() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getUsername).thenReturn("ops");
            StringBuilder url = new StringBuilder();
            for (int i = 0; i < 600; i++) {
                url.append('u');
            }
            StringBuilder body = new StringBuilder();
            for (int i = 0; i < 21000; i++) {
                body.append('r');
            }
            StringBuilder error = new StringBuilder();
            for (int i = 0; i < 2500; i++) {
                error.append('e');
            }
            DisSyncSupport.writeExchangeLog(exchangeLogMapper, task("截断"), "POST", 500, false, body.toString(),
                    error.toString(), 12L, url.toString(), "req", "B1", true);
            ArgumentCaptor<DisDataExchangeLog> captor = ArgumentCaptor.forClass(DisDataExchangeLog.class);
            verify(exchangeLogMapper).insertDisDataExchangeLog(captor.capture());
            DisDataExchangeLog log = captor.getValue();
            assertEquals(500, log.getRequestUrl().length());
            assertEquals(20000, log.getResponseData().length());
            assertEquals(2000, log.getErrorMsg().length());
            assertEquals("1", log.getStatus());
            assertEquals("1", log.getRetryFlag());
            assertEquals("ops", log.getOperator());
            assertEquals(12L, log.getCostTime());

            DisSyncSupport.writeExchangeLog(exchangeLogMapper, task("空值"), "GET", 200, true, null, null, 1L,
                    null, null, "B2", false);
            ArgumentCaptor<DisDataExchangeLog> secondCaptor = ArgumentCaptor.forClass(DisDataExchangeLog.class);
            verify(exchangeLogMapper, org.mockito.Mockito.times(2)).insertDisDataExchangeLog(secondCaptor.capture());
            DisDataExchangeLog second = secondCaptor.getAllValues().get(1);
            assertNull(second.getRequestUrl());
            assertNull(second.getResponseData());
            assertNull(second.getErrorMsg());
            assertEquals("0", second.getStatus());
            assertEquals("0", second.getRetryFlag());

            doThrow(new IllegalStateException("db down")).when(exchangeLogMapper).insertDisDataExchangeLog(any());
            DisSyncSupport.writeExchangeLog(exchangeLogMapper, task("写入异常"), "GET", 200, true, "{}", null, 1L,
                    "/url", null, "B3", false);
        }
    }

    @Test
    @DisplayName("结果文案：调用失败/落库异常/成功三种分支")
    void buildMessage() {
        assertTrue(DisSyncSupport.buildMessage(false, 3, 100L, 0, null, "timeout").contains("调用失败"));
        assertTrue(DisSyncSupport.buildMessage(true, 2, 100L, 0, "bad table", "").contains("落库异常"));
        assertTrue(DisSyncSupport.buildMessage(true, 1, 100L, 5, null, "").contains("落库5条"));
    }
}
