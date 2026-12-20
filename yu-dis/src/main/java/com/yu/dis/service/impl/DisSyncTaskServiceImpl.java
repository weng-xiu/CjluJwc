package com.yu.dis.service.impl;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.yu.common.utils.date.DateUtils;
import com.yu.common.utils.sql.SqlUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.yu.system.domain.SysMessage;
import com.yu.system.facade.SystemCollaborationFacade;
import org.springframework.context.ApplicationEventPublisher;
import com.yu.dis.mapper.DisSyncTaskMapper;
import com.yu.dis.mapper.DisInterfaceConfigMapper;
import com.yu.dis.mapper.DisExternalSystemMapper;
import com.yu.dis.mapper.DisFieldMappingMapper;
import com.yu.dis.mapper.DisDataExchangeLogMapper;
import com.yu.dis.mapper.SyncPersistenceMapper;
import com.yu.dis.domain.DisSyncTask;
import com.yu.dis.domain.DisInterfaceConfig;
import com.yu.dis.domain.DisExternalSystem;
import com.yu.dis.domain.DisFieldMapping;
import com.yu.dis.domain.DisDataExchangeLog;
import com.yu.dis.sync.SyncResponseParser;

/**
 * 数据同步任务Service业务层处理
 * 
 * @author ruoyi
 * @date 2026-05-14
 */
@Service
public class DisSyncTaskServiceImpl
{
    private static final Logger log = LoggerFactory.getLogger(DisSyncTaskServiceImpl.class);

    @Autowired
    private DisSyncTaskMapper disSyncTaskMapper;

    @Autowired
    private DisInterfaceConfigMapper disInterfaceConfigMapper;

    @Autowired
    private DisExternalSystemMapper disExternalSystemMapper;

    @Autowired
    private DisFieldMappingMapper disFieldMappingMapper;

    @Autowired
    private DisDataExchangeLogMapper disDataExchangeLogMapper;

    @Autowired
    private SyncPersistenceMapper syncPersistenceMapper;

    @Autowired
    private SystemCollaborationFacade sysMessageService;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    /** 同步异常告警接收人用户ID（默认 admin） */
    @Value("${dis.alert.receiverId:1}")
    private Long alertReceiverId;

    private final SyncResponseParser responseParser = new SyncResponseParser();

    public DisSyncTask selectDisSyncTaskByTaskId(Long taskId)
    {
        return disSyncTaskMapper.selectDisSyncTaskByTaskId(taskId);
    }

    public List<DisSyncTask> selectDisSyncTaskList(DisSyncTask disSyncTask)
    {
        return disSyncTaskMapper.selectDisSyncTaskList(disSyncTask);
    }

    @Transactional(rollbackFor = Exception.class)
    public int insertDisSyncTask(DisSyncTask disSyncTask)
    {
        disSyncTask.setCreateTime(DateUtils.getNowDate());
        return disSyncTaskMapper.insertDisSyncTask(disSyncTask);
    }

    @Transactional(rollbackFor = Exception.class)
    public int updateDisSyncTask(DisSyncTask disSyncTask)
    {
        disSyncTask.setUpdateTime(DateUtils.getNowDate());
        return disSyncTaskMapper.updateDisSyncTask(disSyncTask);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteDisSyncTaskByTaskId(Long taskId)
    {
        return disSyncTaskMapper.deleteDisSyncTaskByTaskId(taskId);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteDisSyncTaskByTaskIds(Long[] taskIds)
    {
        return disSyncTaskMapper.deleteDisSyncTaskByTaskIds(taskIds);
    }

    /**
     * 执行同步任务（D1 完整链路 + D2 可靠性增强：调用—解析—落库—留痕）
     * 1. 加载任务/接口/外部系统配置
     * 2. D2：生成同步批次号；增量模式下以水位(lastWatermark)替换 ${watermark} 占位符
     * 3. 携带鉴权头调用外部接口（失败按配置重试）
     * 4. 依字段映射解析响应并 upsert 落库（幂等）
     * 5. 仅整体成功时推进增量水位；更新任务执行记录并写入数据交换日志（含批次号/重推标记）
     * 6. 失败时推送 SysMessage 站内告警
     */
    public Map<String, Object> executeSyncTask(Long taskId)
    {
        return executeSyncTaskInternal(taskId, false);
    }

    /**
     * 人工重推（D2）：手动触发一次补偿同步，交换日志标记 retryFlag=1，便于全链路留痕
     */
    public Map<String, Object> rePushTask(Long taskId)
    {
        return executeSyncTaskInternal(taskId, true);
    }

    private Map<String, Object> executeSyncTaskInternal(Long taskId, boolean isRepush)
    {
        Map<String, Object> result = new HashMap<>();
        // 1. 获取任务配置
        DisSyncTask task = disSyncTaskMapper.selectDisSyncTaskByTaskId(taskId);
        if (task == null)
        {
            result.put("success", false);
            result.put("message", "任务不存在");
            return result;
        }
        // 2. 获取接口配置
        DisInterfaceConfig interfaceConfig = disInterfaceConfigMapper.selectDisInterfaceConfigByInterfaceId(task.getInterfaceId());
        if (interfaceConfig == null)
        {
            result.put("success", false);
            result.put("message", "接口配置不存在");
            return result;
        }
        if (interfaceConfig.getRequestPath() == null || interfaceConfig.getRequestPath().trim().isEmpty())
        {
            result.put("success", false);
            result.put("message", "接口请求路径未配置");
            return result;
        }
        DisExternalSystem externalSystem = task.getSystemId() != null
                ? disExternalSystemMapper.selectDisExternalSystemBySystemId(task.getSystemId()) : null;
        // 3. D2：批次号 + 增量水位；D3：拼装变量表并对 URL/请求模板做通用 ${变量} 替换
        java.util.Date execStart = new java.util.Date();
        String batchNo = "SYNC-" + taskId + "-" + new SimpleDateFormat("yyyyMMddHHmmss").format(execStart)
                + (isRepush ? "-R" : "");
        Map<String, String> vars = new HashMap<>();
        vars.put("batchNo", batchNo);
        vars.put("taskId", String.valueOf(taskId));
        vars.put("timestamp", String.valueOf(execStart.getTime()));
        vars.put("date", new SimpleDateFormat("yyyy-MM-dd").format(execStart));
        vars.put("datetime", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(execStart));
        if ("1".equals(task.getSyncMode()))
        {
            java.util.Date wmBase = task.getLastWatermark() != null ? task.getLastWatermark()
                    : (task.getLastExecuteTime() != null ? task.getLastExecuteTime() : new java.util.Date(0));
            vars.put("watermark", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(wmBase));
        }
        String requestPath = DisSyncSupport.resolveTemplate(interfaceConfig.getRequestPath(), vars, true);
        String requestTemplate = DisSyncSupport.resolveTemplate(interfaceConfig.getRequestTemplate(), vars, false);
        // D3：请求路径为相对路径时拼接外部系统 baseUrl
        String requestUrl = DisSyncSupport.buildRequestUrl(externalSystem != null ? externalSystem.getBaseUrl() : null, requestPath);
        // 4. 执行HTTP调用（含重试）
        int maxRetry = interfaceConfig.getRetryCount() != null ? interfaceConfig.getRetryCount() : 0;
        int timeoutSeconds = interfaceConfig.getTimeoutSeconds() != null ? interfaceConfig.getTimeoutSeconds() : 30;
        String requestMethod = interfaceConfig.getRequestMethod() != null
                ? interfaceConfig.getRequestMethod().toUpperCase() : "GET";
        int attempt = 0;
        boolean callSuccess = false;
        int statusCode = 0;
        String lastError = "";
        String responseBody = "";
        long startTime = System.currentTimeMillis();
        while (attempt <= maxRetry && !callSuccess)
        {
            attempt++;
            try
            {
                HttpClient client = HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(timeoutSeconds))
                        .build();
                HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                        .uri(URI.create(requestUrl))
                        .timeout(Duration.ofSeconds(timeoutSeconds));
                DisSyncAuthSupport.applyAuthHeaders(requestBuilder, externalSystem, timeoutSeconds);
                if ("GET".equals(requestMethod))
                {
                    requestBuilder.GET();
                }
                else if ("POST".equals(requestMethod))
                {
                    String body = requestTemplate != null ? requestTemplate : "";
                    requestBuilder.header("Content-Type", "application/json");
                    requestBuilder.POST(HttpRequest.BodyPublishers.ofString(body));
                }
                else
                {
                    requestBuilder.method(requestMethod, HttpRequest.BodyPublishers.noBody());
                }
                HttpResponse<String> response = client.send(requestBuilder.build(),
                        HttpResponse.BodyHandlers.ofString());
                statusCode = response.statusCode();
                responseBody = response.body();
                if (statusCode >= 200 && statusCode < 300)
                {
                    callSuccess = true;
                    log.info("同步任务[{}]第{}次调用成功，状态码：{}", task.getTaskName(), attempt, statusCode);
                }
                else
                {
                    lastError = "HTTP状态码：" + statusCode;
                    log.warn("同步任务[{}]第{}次调用失败，状态码：{}", task.getTaskName(), attempt, statusCode);
                }
            }
            catch (InterruptedException e)
            {
                Thread.currentThread().interrupt();
                lastError = "同步任务已中断";
                log.warn("同步任务[{}]HTTP调用被中断", task.getTaskName(), e);
                break;
            }
            catch (Exception e)
            {
                lastError = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
                log.warn("同步任务[{}]第{}次调用异常：{}", task.getTaskName(), attempt, e.toString());
            }
            if (!callSuccess && attempt <= maxRetry)
            {
                if (!waitBeforeRetry(1000L * attempt))
                {
                    lastError = "同步任务已中断";
                    log.warn("同步任务[{}]重试等待被中断", task.getTaskName());
                    break;
                }
            }
        }
        long elapsed = System.currentTimeMillis() - startTime;

        // 5. 解析—落库
        int persistedRows = 0;
        List<String> tables = new ArrayList<>();
        String persistError = null;
        if (callSuccess)
        {
            try
            {
                List<DisFieldMapping> mappings = disFieldMappingMapper.selectEnabledByInterfaceId(interfaceConfig.getInterfaceId());
                Map<String, List<Map<String, Object>>> parsed = responseParser.parse(responseBody, mappings);
                // S-7 余面：目标表必须落在「本接口声明的映射表」集合内。
                // 否则解析层一旦把表名算错（配置串行、历史脏数据），落库会直接写进任意一张表。
                Set<String> allowedTables = new LinkedHashSet<>();
                for (DisFieldMapping mapping : mappings)
                {
                    allowedTables.add(mapping.getTargetTable());
                }
                for (Map.Entry<String, List<Map<String, Object>>> entry : parsed.entrySet())
                {
                    String table = entry.getKey();
                    List<Map<String, Object>> rows = entry.getValue();
                    Set<String> colSet = new LinkedHashSet<>();
                    for (Map<String, Object> r : rows) { colSet.addAll(r.keySet()); }
                    List<String> columns = new ArrayList<>(colSet);
                    List<List<Object>> valueRows = new ArrayList<>();
                    for (Map<String, Object> r : rows)
                    {
                        List<Object> vr = new ArrayList<>();
                        for (String c : columns) { vr.add(r.get(c)); }
                        valueRows.add(vr);
                    }
                    if (columns.isEmpty() || valueRows.isEmpty()) { continue; }
                    // S-7：${table}/${columns} 是字面拼接。SyncResponseParser 只做了「标识符正则」，
                    // 而目标表名来自 dis_field_mapping 配置；把断言放在绑定前，本层就能自证，
                    // 不用赌每一个上游调用方都记得校验。
                    SqlUtil.assertIdentifierIn(table, allowedTables, "同步目标表名");
                    SqlUtil.assertIdentifiers(columns, "同步目标列名");
                    syncPersistenceMapper.upsertBatch(table, columns, valueRows);
                    persistedRows += rows.size();
                    tables.add(table);
                    log.info("同步任务[{}]落库表 {} 行数={}", task.getTaskName(), table, rows.size());
                }
            }
            catch (Exception pe)
            {
                persistError = pe.getMessage();
                log.error("同步任务[{}]落库异常：{}", task.getTaskName(), pe.getMessage(), pe);
            }
        }

        // 6. 更新任务执行记录
        java.util.Date now = new java.util.Date();
        task.setLastExecuteTime(now);
        task.setNextExecuteTime(DisSyncSupport.computeNextExecuteTime(task.getCronExpression(), now));
        task.setExecuteCount((task.getExecuteCount() != null ? task.getExecuteCount() : 0) + 1);
        if (!callSuccess)
        {
            task.setFailCount((task.getFailCount() != null ? task.getFailCount() : 0) + 1);
        }
        // D2：仅整体成功（调用+落库）时推进增量水位，失败保持旧水位以便重推补数
        if (callSuccess && persistError == null && "1".equals(task.getSyncMode()))
        {
            task.setLastWatermark(execStart);
        }
        task.setUpdateTime(now);
        disSyncTaskMapper.updateDisSyncTask(task);

        // 7. 写入数据交换日志（留痕，无论成功失败；含批次号与重推标记）
        String error = (lastError != null && !lastError.isEmpty()) ? lastError : persistError;
        DisSyncSupport.writeExchangeLog(disDataExchangeLogMapper, task, requestMethod, statusCode, callSuccess, responseBody, error, elapsed,
                requestUrl, requestTemplate, batchNo, isRepush);

        // 8. 返回结果
        boolean overallSuccess = callSuccess && persistError == null;
        if (!overallSuccess)
        {
            // D2：异常告警——推送站内消息给运维负责人，便于及时人工重推
            DisSyncSupport.sendSyncAlert(eventPublisher, alertReceiverId, task, batchNo, error, isRepush);
        }
        result.put("success", overallSuccess);
        result.put("batchNo", batchNo);
        result.put("repush", isRepush);
        result.put("callSuccess", callSuccess);
        result.put("attempts", attempt);
        result.put("elapsedMs", elapsed);
        result.put("statusCode", statusCode);
        result.put("persistedRows", persistedRows);
        result.put("tables", tables);
        if (persistError != null) { result.put("persistError", persistError); }
        result.put("message", DisSyncSupport.buildMessage(callSuccess, attempt, elapsed, persistedRows, persistError, lastError));
        log.info("同步任务[{}]执行完成：调用成功={}，落库={}行，耗时={}ms", task.getTaskName(), callSuccess, persistedRows, elapsed);
        return result;
    }

    static boolean waitBeforeRetry(long millis)
    {
        try
        {
            Thread.sleep(millis);
            return true;
        }
        catch (InterruptedException e)
        {
            Thread.currentThread().interrupt();
            // empty-catch-ok: 调用方据 false 终止重试，并保留线程中断状态
            return false;
        }
    }
}
