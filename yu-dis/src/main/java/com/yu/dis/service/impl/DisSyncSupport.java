package com.yu.dis.service.impl;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;

import com.yu.common.utils.security.SecurityUtils;
import com.yu.dis.domain.DisDataExchangeLog;
import com.yu.dis.domain.DisSyncTask;
import com.yu.dis.mapper.DisDataExchangeLogMapper;
import com.yu.system.domain.SysMessage;
import com.yu.system.notify.MessagePushedEvent;

/**
 * 同步任务模板/URL/Cron/告警/交换日志工具（A-9：从 {@link DisSyncTaskServiceImpl} 拆出）。
 *
 * @author yu
 */
final class DisSyncSupport
{
    private static final Logger log = LoggerFactory.getLogger(DisSyncSupport.class);

    private DisSyncSupport()
    {
    }

    /**
     * D3：通用 ${变量} 占位符替换。urlValue=true 时对替换值做 URL 编码，
     * 未知占位符保持原样以便排查配置错误。
     */
    static String resolveTemplate(String text, Map<String, String> vars, boolean urlValue)
    {
        if (text == null || text.isEmpty())
        {
            return text;
        }
        String out = text;
        for (Map.Entry<String, String> e : vars.entrySet())
        {
            String placeholder = "${" + e.getKey() + "}";
            if (out.contains(placeholder))
            {
                String value = urlValue ? URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8) : e.getValue();
                out = out.replace(placeholder, value);
            }
        }
        return out;
    }

    /** D3：请求路径为相对路径时拼接外部系统 baseUrl；已是绝对 URL 或无 baseUrl 则原样返回 */
    static String buildRequestUrl(String baseUrl, String requestPath)
    {
        if (requestPath == null)
        {
            return null;
        }
        String lower = requestPath.toLowerCase();
        if (lower.startsWith("http://") || lower.startsWith("https://") || baseUrl == null
                || baseUrl.trim().isEmpty())
        {
            return requestPath;
        }
        String base = baseUrl.trim();
        String path = requestPath.startsWith("/") ? requestPath.substring(1) : requestPath;
        return base.endsWith("/") ? base + path : base + "/" + path;
    }

    /** 依据 Cron 表达式计算下次执行时间（Spring CronExpression，解析失败返回 null） */
    static Date computeNextExecuteTime(String cron, Date from)
    {
        if (cron == null || cron.trim().isEmpty())
        {
            return null;
        }
        try
        {
            org.springframework.scheduling.support.CronExpression ce =
                    org.springframework.scheduling.support.CronExpression.parse(cron.trim());
            java.time.LocalDateTime base = java.time.LocalDateTime.ofInstant(from.toInstant(),
                    java.time.ZoneId.systemDefault());
            java.time.LocalDateTime next = ce.next(base);
            return next == null ? null
                    : Date.from(next.atZone(java.time.ZoneId.systemDefault()).toInstant());
        }
        catch (Exception e)
        {
            log.warn("Cron表达式解析失败[{}]：{}", cron, e.getMessage());
            return null;
        }
    }

    /** 同步失败推送站内告警（D2：异常告警） */
    static void sendSyncAlert(ApplicationEventPublisher eventPublisher, Long alertReceiverId, DisSyncTask task,
            String batchNo, String error, boolean isRepush)
    {
        try
        {
            SysMessage msg = new SysMessage();
            msg.setReceiverId(alertReceiverId);
            msg.setMsgType("0");
            msg.setTitle(((isRepush ? "[重推失败] " : "[同步任务失败] ") + task.getTaskName()));
            String content = String.format("同步任务[%s]（批次%s）执行失败：%s。请核查数据交换日志，必要时人工重推。",
                    task.getTaskName(), batchNo, error == null || error.isEmpty() ? "未知错误" : error);
            if (content.length() > 490)
            {
                content = content.substring(0, 490);
            }
            msg.setContent(content);
            msg.setBusinessType("dis_sync");
            msg.setBusinessId(task.getTaskId());
            eventPublisher.publishEvent(new MessagePushedEvent(msg));
        }
        catch (Exception e)
        {
            log.error("发送同步告警消息失败：{}", e.getMessage());
        }
    }

    /** 写入数据交换日志（含批次号与人工重推标记） */
    static void writeExchangeLog(DisDataExchangeLogMapper mapper, DisSyncTask task, String method, int statusCode,
            boolean success, String responseBody, String error, long elapsed, String requestUrl, String requestBody,
            String batchNo, boolean isRepush)
    {
        try
        {
            DisDataExchangeLog exchangeLog = new DisDataExchangeLog();
            exchangeLog.setSystemId(task.getSystemId());
            exchangeLog.setInterfaceId(task.getInterfaceId());
            String url = requestUrl;
            if (url != null && url.length() > 500)
            {
                url = url.substring(0, 500);
            }
            exchangeLog.setRequestUrl(url);
            exchangeLog.setRequestMethod(method);
            exchangeLog.setRequestData(requestBody);
            String resp = responseBody;
            if (resp != null && resp.length() > 20000)
            {
                resp = resp.substring(0, 20000);
            }
            exchangeLog.setResponseData(resp);
            exchangeLog.setResponseCode(statusCode);
            exchangeLog.setStatus(success ? "0" : "1");
            if (error != null && error.length() > 2000)
            {
                error = error.substring(0, 2000);
            }
            exchangeLog.setErrorMsg(error);
            exchangeLog.setExecuteTime(new Date());
            exchangeLog.setCostTime(elapsed);
            String op;
            try
            {
                op = SecurityUtils.getUsername();
            }
            catch (Exception e)
            {
                // empty-catch-ok: 定时同步无登录上下文时按审计约定回退 system
                op = "system";
            }
            exchangeLog.setOperator(op);
            exchangeLog.setSyncBatchNo(batchNo);
            exchangeLog.setRetryFlag(isRepush ? "1" : "0");
            exchangeLog.setCreateTime(new Date());
            mapper.insertDisDataExchangeLog(exchangeLog);
        }
        catch (Exception e)
        {
            log.error("写入数据交换日志失败：{}", e.getMessage(), e);
        }
    }

    /** 组装人类可读的执行结果消息 */
    static String buildMessage(boolean callSuccess, int attempt, long elapsed, int persistedRows, String persistError,
            String lastError)
    {
        if (!callSuccess)
        {
            return String.format("同步任务调用失败，重试%d次，最后错误：%s", attempt - 1, lastError);
        }
        if (persistError != null)
        {
            return String.format("同步任务调用成功但落库异常：%s（重试%d次，耗时%dms）", persistError, attempt - 1,
                    elapsed);
        }
        return String.format("同步任务执行成功，落库%d条，重试%d次，耗时%dms", persistedRows, attempt - 1, elapsed);
    }
}
