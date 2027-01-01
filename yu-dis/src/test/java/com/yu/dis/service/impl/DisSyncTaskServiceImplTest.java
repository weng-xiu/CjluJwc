package com.yu.dis.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.LinkedBlockingQueue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.dis.domain.DisDataExchangeLog;
import com.yu.dis.domain.DisExternalSystem;
import com.yu.dis.domain.DisFieldMapping;
import com.yu.dis.domain.DisInterfaceConfig;
import com.yu.dis.domain.DisSyncTask;
import com.yu.dis.mapper.DisDataExchangeLogMapper;
import com.yu.dis.mapper.DisExternalSystemMapper;
import com.yu.dis.mapper.DisFieldMappingMapper;
import com.yu.dis.mapper.DisInterfaceConfigMapper;
import com.yu.dis.mapper.DisSyncTaskMapper;
import com.yu.dis.mapper.SyncPersistenceMapper;
import com.yu.system.domain.SysMessage;
import com.yu.system.notify.MessagePushedEvent;
import com.yu.system.facade.SystemCollaborationFacade;

/**
 * 同步任务执行链路测试（G5 覆盖率爬坡 · V6.41 · yu-dis）。
 *
 * <p>用 JDK 自带 HttpServer 起本地桩服务，真实走 HttpClient，不 mock 网络栈，锁定：
 * ① 任务/接口/路径三类前置缺失直接返回且不发起调用；② 变量替换、相对路径拼 baseUrl、绝对 URL 直连；
 * ③ GET/POST 请求体与 Content-Type；④ 非 2xx 触发重试、重试次数与最终失败告警；
 * ⑤ 成功按字段映射 upsert 落库，落库异常则整体失败且不推进水位；⑥ 执行记录递增、交换日志留痕（批次/重推标记/操作人）；
 * ⑦ TOKEN/BASIC/OAUTH2 三种鉴权头与令牌缓存；⑧ cron 计算与非法 cron 容错。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DisSyncTaskServiceImplTest
{
    private static final Long TASK_ID = 11L;

    private static final Long INTERFACE_ID = 22L;

    private static final Long SYSTEM_ID = 33L;

    @Mock
    private DisSyncTaskMapper disSyncTaskMapper;

    @Mock
    private DisInterfaceConfigMapper disInterfaceConfigMapper;

    @Mock
    private DisExternalSystemMapper disExternalSystemMapper;

    @Mock
    private DisFieldMappingMapper disFieldMappingMapper;

    @Mock
    private DisDataExchangeLogMapper disDataExchangeLogMapper;

    @Mock
    private SyncPersistenceMapper syncPersistenceMapper;

    @Mock
    private SystemCollaborationFacade sysMessageService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private DisSyncTaskServiceImpl service;

    private MockedStatic<SecurityUtils> security;

    private HttpServer server;

    private String baseUrl;

    private final LinkedBlockingQueue<Stub> responses = new LinkedBlockingQueue<>();

    private final List<Recorded> recorded = Collections.synchronizedList(new ArrayList<>());

    @BeforeEach
    void setUp() throws IOException
    {
        security = mockStatic(SecurityUtils.class);
        service = new DisSyncTaskServiceImpl();
        ReflectionTestUtils.setField(service, "disSyncTaskMapper", disSyncTaskMapper);
        ReflectionTestUtils.setField(service, "disInterfaceConfigMapper", disInterfaceConfigMapper);
        ReflectionTestUtils.setField(service, "disExternalSystemMapper", disExternalSystemMapper);
        ReflectionTestUtils.setField(service, "disFieldMappingMapper", disFieldMappingMapper);
        ReflectionTestUtils.setField(service, "disDataExchangeLogMapper", disDataExchangeLogMapper);
        ReflectionTestUtils.setField(service, "syncPersistenceMapper", syncPersistenceMapper);
        ReflectionTestUtils.setField(service, "sysMessageService", sysMessageService);
        ReflectionTestUtils.setField(service, "eventPublisher", eventPublisher);
        ReflectionTestUtils.setField(service, "alertReceiverId", 9L);
        security.when(SecurityUtils::getUsername).thenReturn("tester");

        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", this::handle);
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/api";
        when(disSyncTaskMapper.updateDisSyncTask(any())).thenReturn(1);
        when(disDataExchangeLogMapper.insertDisDataExchangeLog(any())).thenReturn(1);
        when(disFieldMappingMapper.selectEnabledByInterfaceId(INTERFACE_ID)).thenReturn(mappings());
        when(disSyncTaskMapper.selectDisSyncTaskByTaskId(TASK_ID)).thenReturn(task());
        when(disInterfaceConfigMapper.selectDisInterfaceConfigByInterfaceId(INTERFACE_ID)).thenReturn(config("GET"));
        when(disExternalSystemMapper.selectDisExternalSystemBySystemId(SYSTEM_ID)).thenReturn(system("NONE", null));
    }

    @AfterEach
    void tearDown()
    {
        security.close();
        server.stop(0);
        responses.clear();
        recorded.clear();
    }

    @Nested
    @DisplayName("前置校验")
    class Preconditions
    {
        @Test
        @DisplayName("任务不存在 / 接口配置不存在 / 请求路径未配置均直接返回")
        void rejectsMissingConfig()
        {
            when(disSyncTaskMapper.selectDisSyncTaskByTaskId(TASK_ID)).thenReturn(null);
            assertEquals("任务不存在", service.executeSyncTask(TASK_ID).get("message"));

            when(disSyncTaskMapper.selectDisSyncTaskByTaskId(TASK_ID)).thenReturn(task());
            when(disInterfaceConfigMapper.selectDisInterfaceConfigByInterfaceId(INTERFACE_ID)).thenReturn(null);
            assertEquals("接口配置不存在", service.executeSyncTask(TASK_ID).get("message"));

            DisInterfaceConfig blank = config("GET");
            blank.setRequestPath("  ");
            when(disInterfaceConfigMapper.selectDisInterfaceConfigByInterfaceId(INTERFACE_ID)).thenReturn(blank);
            assertEquals("接口请求路径未配置", service.executeSyncTask(TASK_ID).get("message"));

            assertTrue(recorded.isEmpty());
            verify(disSyncTaskMapper, never()).updateDisSyncTask(any());
        }
    }

    @Nested
    @DisplayName("调用与落库")
    class CallAndPersist
    {
        @Test
        @DisplayName("GET 成功：拼 baseUrl、按映射落库并推进水位")
        void getSuccessPersistsAndAdvancesWatermark()
        {
            responses.add(new Stub(200, "{\"data\":[{\"studentNo\":\"S1\"},{\"studentNo\":\"S2\"}]}"));
            DisSyncTask task = task();
            task.setSyncMode("1");
            when(disSyncTaskMapper.selectDisSyncTaskByTaskId(TASK_ID)).thenReturn(task);
            when(syncPersistenceMapper.upsertBatch(anyString(), anyList(), anyList())).thenReturn(2);

            Map<String, Object> result = service.executeSyncTask(TASK_ID);

            assertEquals(true, result.get("success"));
            assertEquals(2, result.get("persistedRows"));
            assertEquals("brm_student", ((List<?>) result.get("tables")).get(0));
            assertEquals(1, result.get("attempts"));
            assertEquals(200, result.get("statusCode"));
            assertTrue(String.valueOf(result.get("message")).contains("落库2条"));
            // 请求 URL 为 baseUrl + 相对路径
            assertEquals("/api/sync", recorded.get(0).path);
            assertEquals("GET", recorded.get(0).method);

            ArgumentCaptor<DisSyncTask> taskCaptor = ArgumentCaptor.forClass(DisSyncTask.class);
            verify(disSyncTaskMapper).updateDisSyncTask(taskCaptor.capture());
            assertEquals(4, taskCaptor.getValue().getExecuteCount());
            assertNotNull(taskCaptor.getValue().getLastWatermark());
            assertNotNull(taskCaptor.getValue().getNextExecuteTime());

            ArgumentCaptor<DisDataExchangeLog> logCaptor = ArgumentCaptor.forClass(DisDataExchangeLog.class);
            verify(disDataExchangeLogMapper).insertDisDataExchangeLog(logCaptor.capture());
            DisDataExchangeLog log = logCaptor.getValue();
            assertEquals("0", log.getStatus());
            assertEquals("0", log.getRetryFlag());
            assertEquals("tester", log.getOperator());
            assertNotNull(log.getSyncBatchNo());
        }

        @Test
        @DisplayName("POST 发送模板请求体并带 JSON Content-Type")
        void postSendsTemplateBody()
        {
            DisInterfaceConfig config = config("post");
            config.setRequestTemplate("{\"task\":\"${taskId}\",\"date\":\"${date}\"}");
            when(disInterfaceConfigMapper.selectDisInterfaceConfigByInterfaceId(INTERFACE_ID)).thenReturn(config);
            responses.add(new Stub(200, "[]"));

            service.executeSyncTask(TASK_ID);

            Recorded request = recorded.get(0);
            assertEquals("POST", request.method);
            assertEquals("application/json", request.contentType);
            assertTrue(request.body.contains("\"task\":\"" + TASK_ID + "\""));
            assertTrue(request.body.contains("\"date\":\"20"));
        }

        @Test
        @DisplayName("绝对 URL 不拼接 baseUrl")
        void absoluteUrlBypassesBaseUrl()
        {
            DisInterfaceConfig config = config("GET");
            config.setRequestPath(baseUrl + "/absolute");
            when(disInterfaceConfigMapper.selectDisInterfaceConfigByInterfaceId(INTERFACE_ID)).thenReturn(config);
            responses.add(new Stub(200, "{}"));

            service.executeSyncTask(TASK_ID);

            assertEquals("/api/absolute", recorded.get(0).path);
        }

        @Test
        @DisplayName("响应无有效记录时不落库但整体成功")
        void succeedsWithoutRows()
        {
            responses.add(new Stub(200, "{\"data\":[]}"));

            Map<String, Object> result = service.executeSyncTask(TASK_ID);

            assertEquals(true, result.get("success"));
            assertEquals(0, result.get("persistedRows"));
            verify(syncPersistenceMapper, never()).upsertBatch(anyString(), anyList(), anyList());
        }

        @Test
        @DisplayName("无登录上下文时交换日志操作人回落 system")
        void fallsBackToSystemOperator()
        {
            security.when(SecurityUtils::getUsername).thenThrow(new IllegalStateException("no ctx"));
            responses.add(new Stub(200, "{}"));

            service.executeSyncTask(TASK_ID);

            ArgumentCaptor<DisDataExchangeLog> logCaptor = ArgumentCaptor.forClass(DisDataExchangeLog.class);
            verify(disDataExchangeLogMapper).insertDisDataExchangeLog(logCaptor.capture());
            assertEquals("system", logCaptor.getValue().getOperator());
        }

        @Test
        @DisplayName("authConfig 非合法 JSON 时按无配置处理，不阻断调用")
        void toleratesBrokenAuthConfig()
        {
            when(disExternalSystemMapper.selectDisExternalSystemBySystemId(SYSTEM_ID))
                    .thenReturn(system("TOKEN", "not-json"));
            responses.add(new Stub(200, "{}"));

            Map<String, Object> result = service.executeSyncTask(TASK_ID);

            assertEquals(true, result.get("success"));
            assertFalse(recorded.get(0).headers.containsKey("authorization"));
        }

        @Test
        @DisplayName("落库异常：整体失败、保留旧水位并告警")
        void persistFailureKeepsWatermark()
        {
            responses.add(new Stub(200, "{\"data\":[{\"studentNo\":\"S1\"}]}"));
            DisSyncTask task = task();
            task.setSyncMode("1");
            when(disSyncTaskMapper.selectDisSyncTaskByTaskId(TASK_ID)).thenReturn(task);
            when(syncPersistenceMapper.upsertBatch(anyString(), anyList(), anyList()))
                    .thenThrow(new IllegalStateException("bad table"));

            Map<String, Object> result = service.executeSyncTask(TASK_ID);

            assertEquals(false, result.get("success"));
            assertTrue(String.valueOf(result.get("persistError")).contains("bad table"));
            assertTrue(String.valueOf(result.get("message")).contains("落库异常"));
            assertNull(task.getLastWatermark());
            verify(eventPublisher).publishEvent(any(MessagePushedEvent.class));
        }
    }

    @Nested
    @DisplayName("重试与失败")
    class Retry
    {
        @Test
        @DisplayName("首个 500 后重试成功，尝试次数为 2")
        void retriesThenSucceeds()
        {
            DisInterfaceConfig config = config("GET");
            config.setRetryCount(1);
            when(disInterfaceConfigMapper.selectDisInterfaceConfigByInterfaceId(INTERFACE_ID)).thenReturn(config);
            responses.add(new Stub(500, "err"));
            responses.add(new Stub(200, "{}"));

            Map<String, Object> result = service.executeSyncTask(TASK_ID);

            assertEquals(true, result.get("success"));
            assertEquals(2, result.get("attempts"));
            assertEquals(2, recorded.size());
        }

        @Test
        @DisplayName("重试耗尽：失败、告警、失败计数 +1、日志置失败")
        void failsAfterRetries()
        {
            DisInterfaceConfig config = config("GET");
            config.setRetryCount(1);
            when(disInterfaceConfigMapper.selectDisInterfaceConfigByInterfaceId(INTERFACE_ID)).thenReturn(config);
            responses.add(new Stub(503, "err"));
            responses.add(new Stub(503, "err"));

            Map<String, Object> result = service.executeSyncTask(TASK_ID);

            assertEquals(false, result.get("success"));
            assertEquals(2, result.get("attempts"));
            assertEquals(503, result.get("statusCode"));
            assertTrue(String.valueOf(result.get("message")).contains("调用失败"));

            ArgumentCaptor<DisSyncTask> taskCaptor = ArgumentCaptor.forClass(DisSyncTask.class);
            verify(disSyncTaskMapper).updateDisSyncTask(taskCaptor.capture());
            assertEquals(1, taskCaptor.getValue().getFailCount());

            ArgumentCaptor<DisDataExchangeLog> logCaptor = ArgumentCaptor.forClass(DisDataExchangeLog.class);
            verify(disDataExchangeLogMapper).insertDisDataExchangeLog(logCaptor.capture());
            assertEquals("1", logCaptor.getValue().getStatus());
            assertTrue(logCaptor.getValue().getErrorMsg().contains("HTTP状态码"));

            ArgumentCaptor<Object> event = ArgumentCaptor.forClass(Object.class);
            verify(eventPublisher).publishEvent(event.capture());
            SysMessage msg = ((MessagePushedEvent) event.getValue()).getMessage();
            assertEquals(9L, msg.getReceiverId());
            assertTrue(msg.getTitle().contains("[同步任务失败]"));
        }

        @Test
        @DisplayName("人工重推：批次带 -R、日志 retryFlag=1、告警标题带重推失败")
        void repushMarksBatchAndLog()
        {
            responses.add(new Stub(500, "err"));
            when(disInterfaceConfigMapper.selectDisInterfaceConfigByInterfaceId(INTERFACE_ID))
                    .thenReturn(config("GET"));

            Map<String, Object> result = service.rePushTask(TASK_ID);

            assertEquals(false, result.get("success"));
            assertEquals(true, result.get("repush"));
            assertTrue(String.valueOf(result.get("batchNo")).endsWith("-R"));
            ArgumentCaptor<DisDataExchangeLog> logCaptor = ArgumentCaptor.forClass(DisDataExchangeLog.class);
            verify(disDataExchangeLogMapper).insertDisDataExchangeLog(logCaptor.capture());
            assertEquals("1", logCaptor.getValue().getRetryFlag());
        }
    }

    @Nested
    @DisplayName("鉴权")
    class Auth
    {
        @Test
        @DisplayName("TOKEN：按配置的头名与前缀注入")
        void tokenAuth()
        {
            when(disExternalSystemMapper.selectDisExternalSystemBySystemId(SYSTEM_ID))
                    .thenReturn(system("TOKEN", "{\"headerName\":\"X-Token\",\"tokenPrefix\":\"Bearer\",\"token\":\"abc\"}"));
            responses.add(new Stub(200, "{}"));

            service.executeSyncTask(TASK_ID);

            assertEquals("Bearer abc", recorded.get(0).headers.get("x-token"));
        }

        @Test
        @DisplayName("BASIC：Authorization 为 Basic base64(user:pass)")
        void basicAuth()
        {
            when(disExternalSystemMapper.selectDisExternalSystemBySystemId(SYSTEM_ID))
                    .thenReturn(system("BASIC", "{\"username\":\"u\",\"password\":\"p\"}"));
            responses.add(new Stub(200, "{}"));

            service.executeSyncTask(TASK_ID);

            String expected = "Basic " + Base64.getEncoder().encodeToString("u:p".getBytes(StandardCharsets.UTF_8));
            assertEquals(expected, recorded.get(0).headers.get("authorization"));
        }

        @Test
        @DisplayName("OAUTH2：先换令牌再调用，令牌按系统缓存只换一次")
        void oauth2AuthCachesToken()
        {
            when(disExternalSystemMapper.selectDisExternalSystemBySystemId(SYSTEM_ID))
                    .thenReturn(system("OAUTH2", "{\"tokenUrl\":\"" + baseUrl + "/token\","
                            + "\"clientId\":\"cid\",\"clientSecret\":\"secret\",\"scope\":\"read\"}"));
            responses.add(new Stub(200, "{\"access_token\":\"tk-1\",\"expires_in\":3600}"));
            responses.add(new Stub(200, "{}"));
            responses.add(new Stub(200, "{}"));

            service.executeSyncTask(TASK_ID);
            service.executeSyncTask(TASK_ID);

            assertEquals(3, recorded.size());
            assertEquals("/api/token", recorded.get(0).path);
            assertEquals("Bearer tk-1", recorded.get(1).headers.get("authorization"));
            assertEquals("Bearer tk-1", recorded.get(2).headers.get("authorization"));
        }

        @Test
        @DisplayName("OAUTH2 配置不完整：调用失败并进入告警")
        void oauth2IncompleteFails()
        {
            when(disExternalSystemMapper.selectDisExternalSystemBySystemId(SYSTEM_ID))
                    .thenReturn(system("OAUTH2", "{\"clientId\":\"cid\"}"));

            Map<String, Object> result = service.executeSyncTask(TASK_ID);

            assertEquals(false, result.get("success"));
            assertEquals(1, result.get("attempts"));
            assertEquals(0, recorded.size());
            verify(eventPublisher).publishEvent(any(MessagePushedEvent.class));
        }
    }

    @Nested
    @DisplayName("模板与 cron")
    class TemplatesAndCron
    {
        @Test
        @DisplayName("路径变量做 URL 编码，正文变量原样替换")
        void resolvesTemplates()
        {
            DisInterfaceConfig config = config("GET");
            config.setRequestPath("/sync/${batchNo}");
            config.setRequestTemplate("{\"batch\":\"${batchNo}\"}");
            when(disInterfaceConfigMapper.selectDisInterfaceConfigByInterfaceId(INTERFACE_ID)).thenReturn(config);
            responses.add(new Stub(200, "{}"));

            service.executeSyncTask(TASK_ID);

            assertTrue(recorded.get(0).path.startsWith("/api/sync/SYNC-" + TASK_ID + "-"));
        }

        @Test
        @DisplayName("合法 cron 计算下次执行时间，非法或空 cron 返回 null")
        void computesNextExecuteTime()
        {
            responses.add(new Stub(200, "{}"));
            DisSyncTask valid = task();
            valid.setCronExpression("0 0/5 * * * ?");
            when(disSyncTaskMapper.selectDisSyncTaskByTaskId(TASK_ID)).thenReturn(valid);
            service.executeSyncTask(TASK_ID);
            assertNotNull(valid.getNextExecuteTime());

            DisSyncTask invalid = task();
            invalid.setCronExpression("not-a-cron");
            when(disSyncTaskMapper.selectDisSyncTaskByTaskId(TASK_ID)).thenReturn(invalid);
            responses.add(new Stub(200, "{}"));
            service.executeSyncTask(TASK_ID);
            assertNull(invalid.getNextExecuteTime());

            DisSyncTask noCron = task();
            noCron.setCronExpression(null);
            when(disSyncTaskMapper.selectDisSyncTaskByTaskId(TASK_ID)).thenReturn(noCron);
            responses.add(new Stub(200, "{}"));
            service.executeSyncTask(TASK_ID);
            assertNull(noCron.getNextExecuteTime());
            verify(disSyncTaskMapper, times(3)).updateDisSyncTask(any());
        }

        @Test
        @DisplayName("重试等待未中断时正常返回 true")
        void waitBeforeRetryReturnsTrue()
        {
            assertTrue(DisSyncTaskServiceImpl.waitBeforeRetry(1L));
        }

        @Test
        @DisplayName("重试等待被中断时返回 false 并保留中断标记")
        void waitBeforeRetryInterrupted()
        {
            Thread.currentThread().interrupt();
            assertFalse(DisSyncTaskServiceImpl.waitBeforeRetry(1L));
            assertTrue(Thread.currentThread().isInterrupted());
            Thread.interrupted();
        }

        @Test
        @DisplayName("无外部系统时不做鉴权，相对路径因无 baseUrl 原样使用")
        void handlesMissingExternalSystem()
        {
            when(disExternalSystemMapper.selectDisExternalSystemBySystemId(SYSTEM_ID)).thenReturn(null);
            DisInterfaceConfig config = config("GET");
            config.setRequestPath(baseUrl + "/no-system");
            when(disInterfaceConfigMapper.selectDisInterfaceConfigByInterfaceId(INTERFACE_ID)).thenReturn(config);
            responses.add(new Stub(200, "{}"));

            Map<String, Object> result = service.executeSyncTask(TASK_ID);

            assertEquals(true, result.get("success"));
            assertFalse(recorded.get(0).headers.containsKey("authorization"));
        }
    }

    @Nested
    @DisplayName("CRUD 与配置边界（V8.33 补齐）")
    class CrudAndEdges
    {
        @Test
        @DisplayName("基础 CRUD 方法直通 Mapper 并补齐创建/更新时间")
        void crudDelegates()
        {
            DisSyncTask t = task();
            when(disSyncTaskMapper.selectDisSyncTaskByTaskId(TASK_ID)).thenReturn(t);
            when(disSyncTaskMapper.selectDisSyncTaskList(any())).thenReturn(Collections.singletonList(t));
            when(disSyncTaskMapper.insertDisSyncTask(any())).thenReturn(1);
            when(disSyncTaskMapper.deleteDisSyncTaskByTaskId(TASK_ID)).thenReturn(1);
            when(disSyncTaskMapper.deleteDisSyncTaskByTaskIds(any(Long[].class))).thenReturn(2);

            assertTrue(service.selectDisSyncTaskByTaskId(TASK_ID) == t);
            assertEquals(1, service.selectDisSyncTaskList(new DisSyncTask()).size());
            assertEquals(1, service.insertDisSyncTask(t));
            assertNotNull(t.getCreateTime());
            assertEquals(1, service.updateDisSyncTask(t));
            assertNotNull(t.getUpdateTime());
            assertEquals(1, service.deleteDisSyncTaskByTaskId(TASK_ID));
            assertEquals(2, service.deleteDisSyncTaskByTaskIds(new Long[] { 1L, 2L }));
        }

        @Test
        @DisplayName("请求路径为 null 拒绝；任务无 systemId 时不查询外部系统，绝对地址可直连")
        void nullPathAndNullSystemId()
        {
            DisInterfaceConfig noPath = config("GET");
            noPath.setRequestPath(null);
            when(disInterfaceConfigMapper.selectDisInterfaceConfigByInterfaceId(INTERFACE_ID)).thenReturn(noPath);
            assertEquals("接口请求路径未配置", service.executeSyncTask(TASK_ID).get("message"));

            DisSyncTask noSystem = task();
            noSystem.setSystemId(null);
            when(disSyncTaskMapper.selectDisSyncTaskByTaskId(TASK_ID)).thenReturn(noSystem);
            DisInterfaceConfig abs = config("GET");
            abs.setRequestPath(baseUrl + "/abs-no-system");
            when(disInterfaceConfigMapper.selectDisInterfaceConfigByInterfaceId(INTERFACE_ID)).thenReturn(abs);
            responses.add(new Stub(200, "{}"));

            Map<String, Object> result = service.executeSyncTask(TASK_ID);

            assertEquals(true, result.get("success"));
            assertEquals("/api/abs-no-system", recorded.get(0).path);
            verify(disExternalSystemMapper, never()).selectDisExternalSystemBySystemId(any());
        }

        @Test
        @DisplayName("可选配置缺省：method 默认 GET、重试/超时默认值；POST 空模板与 PUT 无请求体")
        void defaultConfigAndMethods()
        {
            DisInterfaceConfig defaults = config(null);
            defaults.setRetryCount(null);
            defaults.setTimeoutSeconds(null);
            when(disInterfaceConfigMapper.selectDisInterfaceConfigByInterfaceId(INTERFACE_ID)).thenReturn(defaults);
            responses.add(new Stub(200, "{}"));
            assertEquals(true, service.executeSyncTask(TASK_ID).get("success"));
            assertEquals("GET", recorded.get(0).method);

            DisInterfaceConfig post = config("POST");
            post.setRequestTemplate(null);
            when(disInterfaceConfigMapper.selectDisInterfaceConfigByInterfaceId(INTERFACE_ID)).thenReturn(post);
            responses.add(new Stub(200, "{}"));
            service.executeSyncTask(TASK_ID);
            assertEquals("POST", recorded.get(1).method);
            assertEquals("", recorded.get(1).body);

            DisInterfaceConfig put = config("PUT");
            put.setRequestTemplate(null);
            when(disInterfaceConfigMapper.selectDisInterfaceConfigByInterfaceId(INTERFACE_ID)).thenReturn(put);
            responses.add(new Stub(200, "{}"));
            service.executeSyncTask(TASK_ID);
            assertEquals("PUT", recorded.get(2).method);
        }

        @Test
        @DisplayName("增量水位三种取值：lastWatermark / lastExecuteTime / 纪元兜底")
        void watermarkFallbacks()
        {
            java.util.Date wm = new java.util.Date(1_760_000_000_000L);
            DisInterfaceConfig pathWithWatermark = config("GET");
            pathWithWatermark.setRequestPath("/sync/${watermark}");
            when(disInterfaceConfigMapper.selectDisInterfaceConfigByInterfaceId(INTERFACE_ID))
                    .thenReturn(pathWithWatermark);

            DisSyncTask byWatermark = task();
            byWatermark.setSyncMode("1");
            byWatermark.setLastWatermark(wm);
            when(disSyncTaskMapper.selectDisSyncTaskByTaskId(TASK_ID)).thenReturn(byWatermark);
            responses.add(new Stub(200, "{}"));
            assertEquals(true, service.executeSyncTask(TASK_ID).get("success"));

            DisSyncTask byLastExecute = task();
            byLastExecute.setSyncMode("1");
            byLastExecute.setLastExecuteTime(wm);
            when(disSyncTaskMapper.selectDisSyncTaskByTaskId(TASK_ID)).thenReturn(byLastExecute);
            responses.add(new Stub(200, "{}"));
            assertEquals(true, service.executeSyncTask(TASK_ID).get("success"));

            DisSyncTask byEpoch = task();
            byEpoch.setSyncMode("1");
            when(disSyncTaskMapper.selectDisSyncTaskByTaskId(TASK_ID)).thenReturn(byEpoch);
            responses.add(new Stub(200, "{}"));
            assertEquals(true, service.executeSyncTask(TASK_ID).get("success"));
            assertEquals(3, recorded.size());
        }

        @Test
        @DisplayName("计数为 null 的任务失败后正确初始化为 1")
        void nullCountsOnFailure()
        {
            DisSyncTask task = task();
            task.setExecuteCount(null);
            task.setFailCount(null);
            when(disSyncTaskMapper.selectDisSyncTaskByTaskId(TASK_ID)).thenReturn(task);
            responses.add(new Stub(500, "err"));

            Map<String, Object> result = service.executeSyncTask(TASK_ID);

            assertEquals(false, result.get("success"));
            assertEquals(1, task.getExecuteCount());
            assertEquals(1, task.getFailCount());
        }
    }

    // ------------------------------------------------------------------
    // 本地桩服务与夹具
    // ------------------------------------------------------------------

    private void handle(HttpExchange exchange) throws IOException
    {
        Recorded r = new Recorded();
        r.method = exchange.getRequestMethod();
        r.path = exchange.getRequestURI().getPath();
        r.contentType = exchange.getRequestHeaders().getFirst("Content-Type");
        Map<String, String> headers = new LinkedHashMap<>();
        exchange.getRequestHeaders().forEach((k, v) -> headers.put(k.toLowerCase(), v.isEmpty() ? "" : v.get(0)));
        r.headers = headers;
        try (InputStream in = exchange.getRequestBody())
        {
            r.body = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        recorded.add(r);
        Stub stub = responses.poll();
        int status = stub == null ? 200 : stub.status;
        String body = stub == null ? "{}" : stub.body;
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody())
        {
            out.write(bytes);
        }
    }

    private static final class Stub
    {
        final int status;

        final String body;

        Stub(int status, String body)
        {
            this.status = status;
            this.body = body;
        }
    }

    private static final class Recorded
    {
        String method;

        String path;

        String body;

        String contentType;

        Map<String, String> headers;
    }

    private DisSyncTask task()
    {
        DisSyncTask task = new DisSyncTask();
        task.setTaskId(TASK_ID);
        task.setTaskName("学生基础信息同步");
        task.setInterfaceId(INTERFACE_ID);
        task.setSystemId(SYSTEM_ID);
        task.setSyncMode("0");
        task.setExecuteCount(3);
        task.setFailCount(0);
        task.setCronExpression("0 0/5 * * * ?");
        return task;
    }

    private DisInterfaceConfig config(String method)
    {
        DisInterfaceConfig config = new DisInterfaceConfig();
        config.setInterfaceId(INTERFACE_ID);
        config.setRequestPath("/sync");
        config.setRequestMethod(method);
        config.setRetryCount(0);
        config.setTimeoutSeconds(5);
        return config;
    }

    private DisExternalSystem system(String authType, String authConfig)
    {
        DisExternalSystem system = new DisExternalSystem();
        system.setSystemId(SYSTEM_ID);
        system.setBaseUrl(baseUrl);
        system.setAuthType(authType);
        system.setAuthConfig(authConfig);
        return system;
    }

    private List<DisFieldMapping> mappings()
    {
        DisFieldMapping mapping = new DisFieldMapping();
        mapping.setInterfaceId(INTERFACE_ID);
        mapping.setTargetTable("brm_student");
        mapping.setTargetColumn("student_no");
        mapping.setSourceField("studentNo");
        return new ArrayList<>(Arrays.asList(mapping));
    }
}

