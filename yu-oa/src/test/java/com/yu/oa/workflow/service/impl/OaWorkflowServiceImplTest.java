package com.yu.oa.workflow.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.flowable.engine.HistoryService;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.engine.history.HistoricProcessInstanceQuery;
import org.flowable.engine.repository.Deployment;
import org.flowable.engine.repository.DeploymentBuilder;
import org.flowable.engine.repository.ProcessDefinition;
import org.flowable.engine.repository.ProcessDefinitionQuery;
import org.flowable.engine.runtime.ProcessInstance;
import org.flowable.engine.task.Comment;
import org.flowable.task.api.Task;
import org.flowable.task.api.TaskQuery;
import org.flowable.task.api.history.HistoricTaskInstance;
import org.flowable.task.api.history.HistoricTaskInstanceQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.oa.domain.OaTaskRecord;
import com.yu.oa.mapper.OaProcessInstanceMapper;
import com.yu.oa.mapper.OaTaskRecordMapper;
import com.yu.oa.workflow.service.impl.OaCountersignServiceImpl;

/**
 * OA 工作流服务测试（G5 覆盖率爬坡 · V6.32 · yu-oa）。
 *
 * <p>锁定真实工作流规则：部署经 DeploymentBuilder 链落引擎；流程实例列表的名称模糊匹配在内存中过滤、
 * 状态/发起人条件下推 Query；详情聚合历史任务链与各任务审批意见并附带协同留痕；待办/已办按名称可选模糊；
 * complete/reject/transfer 三动作均「先校验任务归属，不存在或无权即抛运行时异常」，complete 在意见未齐时由协同门禁拦截、
 * 按 comment/variables 是否非空决定留痕与变量写入，办结后触发协同收尾；驳回写入 rejected/approved 变量；
 * 撤销实例联动作废协同批次；BPMN XML 读取失败包装为运行时异常。Flowable 七大引擎接口、Mapper、协同服务全部 Mock，
 * 不触 Spring 容器、不连库不连真实引擎。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OaWorkflowServiceImplTest
{
    private static final String TASK_ID = "task-1001";
    private static final String ASSIGNEE = "zhang3";
    private static final String PROC_INST_ID = "proc-2002";
    private static final String DEF_ID = "def-3003";
    private static final String DEPLOY_ID = "dep-4004";

    @Mock
    private RepositoryService repositoryService;
    @Mock
    private RuntimeService runtimeService;
    @Mock
    private TaskService taskService;
    @Mock
    private HistoryService historyService;
    @Mock
    private OaProcessInstanceMapper oaProcessInstanceMapper;
    @Mock
    private OaTaskRecordMapper oaTaskRecordMapper;
    @Mock
    private OaCountersignServiceImpl oaCountersignService;

    @Mock
    private DeploymentBuilder deploymentBuilder;
    @Mock
    private Deployment deployment;
    @Mock
    private ProcessDefinitionQuery processDefinitionQuery;
    @Mock
    private ProcessDefinition processDefinition;
    @Mock
    private HistoricProcessInstanceQuery historicProcessQuery;
    @Mock
    private HistoricProcessInstance hpi;
    @Mock
    private HistoricTaskInstanceQuery historicTaskQuery;
    @Mock
    private HistoricTaskInstance historicTask;
    @Mock
    private TaskQuery taskQuery;
    @Mock
    private Task task;
    @Mock
    private Comment comment;
    @Mock
    private ProcessInstance processInstance;

    @InjectMocks
    private OaWorkflowServiceImpl service;

    @BeforeEach
    void setUp()
    {
        // 部署链：createDeployment().name(...).addInputStream(...).deploy()
        when(repositoryService.createDeployment()).thenReturn(deploymentBuilder);
        when(deploymentBuilder.name(anyString())).thenReturn(deploymentBuilder);
        when(deploymentBuilder.addInputStream(anyString(), any())).thenReturn(deploymentBuilder);
        when(deploymentBuilder.deploy()).thenReturn(deployment);

        // 流程定义查询链
        when(repositoryService.createProcessDefinitionQuery()).thenReturn(processDefinitionQuery);
        when(processDefinitionQuery.orderByProcessDefinitionVersion()).thenReturn(processDefinitionQuery);
        when(processDefinitionQuery.desc()).thenReturn(processDefinitionQuery);
        when(processDefinitionQuery.processDefinitionId(anyString())).thenReturn(processDefinitionQuery);
        when(processDefinitionQuery.singleResult()).thenReturn(processDefinition);

        // 历史流程实例查询链（每个链式方法返回自身）
        when(historyService.createHistoricProcessInstanceQuery()).thenReturn(historicProcessQuery);
        when(historicProcessQuery.processInstanceId(anyString())).thenReturn(historicProcessQuery);
        when(historicProcessQuery.startedBy(anyString())).thenReturn(historicProcessQuery);
        when(historicProcessQuery.unfinished()).thenReturn(historicProcessQuery);
        when(historicProcessQuery.finished()).thenReturn(historicProcessQuery);
        when(historicProcessQuery.orderByProcessInstanceStartTime()).thenReturn(historicProcessQuery);
        when(historicProcessQuery.desc()).thenReturn(historicProcessQuery);
        when(historicProcessQuery.singleResult()).thenReturn(hpi);

        // 历史任务查询链
        when(historyService.createHistoricTaskInstanceQuery()).thenReturn(historicTaskQuery);
        when(historicTaskQuery.processInstanceId(anyString())).thenReturn(historicTaskQuery);
        when(historicTaskQuery.taskAssignee(anyString())).thenReturn(historicTaskQuery);
        when(historicTaskQuery.finished()).thenReturn(historicTaskQuery);
        when(historicTaskQuery.taskNameLike(anyString())).thenReturn(historicTaskQuery);
        when(historicTaskQuery.orderByHistoricTaskInstanceStartTime()).thenReturn(historicTaskQuery);
        when(historicTaskQuery.orderByHistoricTaskInstanceEndTime()).thenReturn(historicTaskQuery);
        when(historicTaskQuery.asc()).thenReturn(historicTaskQuery);
        when(historicTaskQuery.desc()).thenReturn(historicTaskQuery);

        // 运行时任务查询链
        when(taskService.createTaskQuery()).thenReturn(taskQuery);
        when(taskQuery.taskId(anyString())).thenReturn(taskQuery);
        when(taskQuery.taskAssignee(anyString())).thenReturn(taskQuery);
        when(taskQuery.taskNameLike(anyString())).thenReturn(taskQuery);
        when(taskQuery.orderByTaskCreateTime()).thenReturn(taskQuery);
        when(taskQuery.desc()).thenReturn(taskQuery);
        when(taskQuery.processInstanceId(anyString())).thenReturn(taskQuery);
        when(taskQuery.singleResult()).thenReturn(task);
        when(task.getProcessInstanceId()).thenReturn(PROC_INST_ID);
    }

    // ------------------------------------------------------------- 部署与定义

    @Nested
    @DisplayName("部署与流程定义")
    class Deploy
    {
        @Test
        @DisplayName("按输入流部署：构造同名 BPMN 资源并返回部署结果")
        void deployByInputStream()
        {
            InputStream in = new ByteArrayInputStream("<bpmn/>".getBytes(StandardCharsets.UTF_8));
            Deployment result = service.deployProcess("请假流程", in);
            assertSame(deployment, result);
            verify(deploymentBuilder).name("请假流程");
            verify(deploymentBuilder).addInputStream(eq("请假流程.bpmn20.xml"), any(InputStream.class));
            verify(deploymentBuilder).deploy();
        }

        @Test
        @DisplayName("按 XML 字符串部署：转 UTF-8 字节流后复用输入流部署")
        void deployByXml()
        {
            Deployment result = service.deployProcess("报销流程", "<xml/>");
            assertSame(deployment, result);
            verify(repositoryService).createDeployment();
        }

        @Test
        @DisplayName("listProcessDefinitions 透传引擎按版本倒序查询")
        void listDefinitions()
        {
            when(processDefinitionQuery.list()).thenReturn(Arrays.asList(processDefinition));
            List<ProcessDefinition> result = service.listProcessDefinitions();
            assertEquals(1, result.size());
            assertSame(processDefinition, result.get(0));
        }
    }

    // ----------------------------------------------------------- 流程实例列表

    @Nested
    @DisplayName("listProcessInstances 实例列表")
    class ListInstances
    {
        private HistoricProcessInstance instance(String name)
        {
            HistoricProcessInstance h = org.mockito.Mockito.mock(HistoricProcessInstance.class);
            when(h.getProcessDefinitionName()).thenReturn(name);
            when(h.getId()).thenReturn("i-" + name);
            return h;
        }

        @Test
        @DisplayName("无过滤条件：全部返回并组装为 Map")
        void noFilter()
        {
            HistoricProcessInstance a = instance("请假");
            HistoricProcessInstance b = instance("报销");
            when(historicProcessQuery.list()).thenReturn(Arrays.asList(a, b));
            List<Map<String, Object>> result = service.listProcessInstances(null, null, null);
            assertEquals(2, result.size());
            verify(historicProcessQuery, never()).startedBy(anyString());
            verify(historicProcessQuery, never()).unfinished();
        }

        @Test
        @DisplayName("按发起人 + running 状态下推查询条件")
        void filterUserAndRunning()
        {
            when(historicProcessQuery.list()).thenReturn(Collections.emptyList());
            service.listProcessInstances(null, ASSIGNEE, "running");
            verify(historicProcessQuery).startedBy(ASSIGNEE);
            verify(historicProcessQuery).unfinished();
            verify(historicProcessQuery, never()).finished();
        }

        @Test
        @DisplayName("finished 状态下推 finished 条件")
        void filterFinished()
        {
            when(historicProcessQuery.list()).thenReturn(Collections.emptyList());
            service.listProcessInstances(null, null, "finished");
            verify(historicProcessQuery).finished();
        }

        @Test
        @DisplayName("流程名称模糊匹配在内存过滤：仅保留包含关键字的实例，名称为 null 的剔除")
        void nameFilterInMemory()
        {
            HistoricProcessInstance match = instance("请假流程");
            HistoricProcessInstance noMatch = instance("报销流程");
            HistoricProcessInstance nullName = org.mockito.Mockito.mock(HistoricProcessInstance.class);
            when(nullName.getProcessDefinitionName()).thenReturn(null);
            when(historicProcessQuery.list()).thenReturn(Arrays.asList(match, noMatch, nullName));
            List<Map<String, Object>> result = service.listProcessInstances("请假", null, null);
            assertEquals(1, result.size());
            assertEquals("i-请假流程", result.get(0).get("processInstanceId"));
        }
    }

    // ------------------------------------------------------------- 实例详情

    @Nested
    @DisplayName("getProcessInstanceDetail 实例详情")
    class Detail
    {
        @Test
        @DisplayName("历史实例不存在时返回 null")
        void missingReturnsNull()
        {
            when(historicProcessQuery.singleResult()).thenReturn(null);
            assertNull(service.getProcessInstanceDetail(PROC_INST_ID));
        }

        @Test
        @DisplayName("聚合历史任务链与审批意见，并附带协同留痕")
        void aggregateTasksAndComments()
        {
            when(hpi.getId()).thenReturn(PROC_INST_ID);
            when(hpi.getProcessDefinitionId()).thenReturn(DEF_ID);
            when(historicTaskQuery.list()).thenReturn(Arrays.asList(historicTask));
            when(historicTask.getId()).thenReturn(TASK_ID);
            when(historicTask.getName()).thenReturn("部门审批");
            when(historicTask.getAssignee()).thenReturn(ASSIGNEE);
            when(taskService.getTaskComments(TASK_ID)).thenReturn(Arrays.asList(comment));
            when(comment.getFullMessage()).thenReturn("同意办理");
            when(oaCountersignService.listByProcessInstance(PROC_INST_ID)).thenReturn(Collections.emptyList());

            Map<String, Object> detail = service.getProcessInstanceDetail(PROC_INST_ID);

            assertEquals(PROC_INST_ID, detail.get("processInstanceId"));
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> tasks = (List<Map<String, Object>>) detail.get("tasks");
            assertEquals(1, tasks.size());
            @SuppressWarnings("unchecked")
            List<String> comments = (List<String>) tasks.get(0).get("comments");
            assertEquals(Arrays.asList("同意办理"), comments);
            verify(oaCountersignService).listByProcessInstance(PROC_INST_ID);
        }
    }

    // ------------------------------------------------------------- 启动/待办/已办

    @Test
    @DisplayName("startProcessInstance 透传 RuntimeService 并回传实例")
    void startInstance()
    {
        Map<String, Object> vars = new HashMap<>();
        vars.put("k", "v");
        when(runtimeService.startProcessInstanceByKey("leave", "biz:1", vars)).thenReturn(processInstance);
        assertSame(processInstance, service.startProcessInstance("leave", "biz:1", vars));
    }

    @Nested
    @DisplayName("待办与已办查询")
    class TaskQueries
    {
        @Test
        @DisplayName("待办无任务名时不追加模糊条件")
        void todoWithoutName()
        {
            when(taskQuery.list()).thenReturn(Arrays.asList(task));
            List<Task> result = service.listTodoTasks(ASSIGNEE, null);
            assertEquals(1, result.size());
            verify(taskQuery).taskAssignee(ASSIGNEE);
            verify(taskQuery, never()).taskNameLike(anyString());
        }

        @Test
        @DisplayName("待办带任务名时按 %name% 模糊查询")
        void todoWithName()
        {
            when(taskQuery.list()).thenReturn(Collections.emptyList());
            service.listTodoTasks(ASSIGNEE, "审批");
            verify(taskQuery).taskNameLike("%审批%");
        }

        @Test
        @DisplayName("已办带任务名时追加模糊条件并按结束时间倒序")
        void doneWithName()
        {
            when(historicTaskQuery.list()).thenReturn(Collections.emptyList());
            service.listDoneTasks(ASSIGNEE, "审批");
            verify(historicTaskQuery).taskAssignee(ASSIGNEE);
            verify(historicTaskQuery).finished();
            verify(historicTaskQuery).taskNameLike("%审批%");
        }
    }

    // ------------------------------------------------------------- completeTask

    @Nested
    @DisplayName("completeTask 完成任务")
    class Complete
    {
        @Test
        @DisplayName("任务不存在或无权处理时抛运行时异常，不触发门禁与办结")
        void rejectWhenTaskMissing()
        {
            when(taskQuery.singleResult()).thenReturn(null);
            RuntimeException ex = assertThrows(RuntimeException.class,
                    () -> service.completeTask(TASK_ID, ASSIGNEE, null, null));
            assertEquals("当前任务不存在或无权处理", ex.getMessage());
            verify(oaCountersignService, never()).assertGatePassed(anyString());
            verify(taskService, never()).complete(anyString(), org.mockito.ArgumentMatchers.<Map<String, Object>>any());
        }

        @Test
        @DisplayName("happy path：门禁通过、有意见留痕、有变量写本地变量，办结后触发协同收尾")
        void completeWithCommentAndVars()
        {
            Map<String, Object> vars = new HashMap<>();
            vars.put("approved", true);
            service.completeTask(TASK_ID, ASSIGNEE, vars, "同意");

            verify(oaCountersignService).assertGatePassed(TASK_ID);
            verify(taskService).addComment(eq(TASK_ID), eq(PROC_INST_ID), eq("同意"));
            verify(taskService).setVariablesLocal(TASK_ID, vars);
            verify(taskService).complete(eq(TASK_ID), eq(vars));
            verify(oaCountersignService).afterTaskCompleted(TASK_ID, ASSIGNEE);
        }

        @Test
        @DisplayName("空白意见与空变量时跳过留痕和变量写入，仍正常办结")
        void completeWithoutCommentAndVars()
        {
            service.completeTask(TASK_ID, ASSIGNEE, Collections.emptyMap(), "  ");
            verify(taskService, never()).addComment(anyString(), anyString(), anyString());
            verify(taskService, never()).setVariablesLocal(anyString(), any());
            // 空 Map（非 null）原样透传给 complete 的 (String, Map) 重载
            verify(taskService).complete(eq(TASK_ID), org.mockito.ArgumentMatchers.<Map<String, Object>>any());
            verify(oaCountersignService).afterTaskCompleted(TASK_ID, ASSIGNEE);
        }
    }

    // ------------------------------------------------------------- rejectTask

    @Nested
    @DisplayName("rejectTask 驳回")
    class Reject
    {
        @Test
        @DisplayName("任务不存在时抛运行时异常")
        void rejectWhenTaskMissing()
        {
            when(taskQuery.singleResult()).thenReturn(null);
            assertThrows(RuntimeException.class, () -> service.rejectTask(TASK_ID, ASSIGNEE, "理由"));
            verify(runtimeService, never()).deleteProcessInstance(anyString(), anyString());
        }

        @Test
        @DisplayName("happy path：写入 rejected/approved 变量、有意见留痕、complete 并触发收尾")
        void rejectHappyPath()
        {
            service.rejectTask(TASK_ID, ASSIGNEE, "材料不全");

            verify(oaCountersignService).assertGatePassed(TASK_ID);
            verify(taskService).setVariable(TASK_ID, "rejected", true);
            verify(taskService).setVariable(TASK_ID, "rejectComment", "材料不全");
            verify(taskService).setVariable(TASK_ID, "approved", false);
            verify(taskService).addComment(eq(TASK_ID), eq(PROC_INST_ID), eq("驳回：材料不全"));
            verify(taskService).complete(TASK_ID);
            verify(oaCountersignService).afterTaskCompleted(TASK_ID, ASSIGNEE);
        }

        @Test
        @DisplayName("空白驳回意见时不写留痕注释，其余变量照常")
        void rejectBlankComment()
        {
            service.rejectTask(TASK_ID, ASSIGNEE, "  ");
            verify(taskService, never()).addComment(anyString(), anyString(), anyString());
            verify(taskService).setVariable(TASK_ID, "approved", false);
            verify(taskService).complete(TASK_ID);
        }
    }

    // ------------------------------------------------------------- transferTask

    @Nested
    @DisplayName("transferTask 转办")
    class Transfer
    {
        @Test
        @DisplayName("任务不存在时抛运行时异常，不改办理人")
        void transferWhenTaskMissing()
        {
            when(taskQuery.singleResult()).thenReturn(null);
            assertThrows(RuntimeException.class,
                    () -> service.transferTask(TASK_ID, ASSIGNEE, "li4", "r"));
            verify(taskService, never()).setAssignee(anyString(), anyString());
        }

        @Test
        @DisplayName("happy path：移交办理人并写转办留痕")
        void transferHappyPath()
        {
            service.transferTask(TASK_ID, ASSIGNEE, "li4", "出差代办");
            verify(taskService).setAssignee(TASK_ID, "li4");
            verify(taskService).addComment(eq(TASK_ID), eq(PROC_INST_ID), eq("转办给 li4：出差代办"));
        }

        @Test
        @DisplayName("空白意见时只移交办理人不留痕")
        void transferBlankComment()
        {
            service.transferTask(TASK_ID, ASSIGNEE, "li4", null);
            verify(taskService).setAssignee(TASK_ID, "li4");
            verify(taskService, never()).addComment(anyString(), anyString(), anyString());
        }
    }

    // ------------------------------------------------------------- 撤销/记录/XML/删除

    @Test
    @DisplayName("cancelProcessInstance：删除引擎实例并联动作废协同批次")
    void cancelInstance()
    {
        service.cancelProcessInstance(PROC_INST_ID, "申请人撤销");
        verify(runtimeService).deleteProcessInstance(PROC_INST_ID, "申请人撤销");
        verify(oaCountersignService).cancelByProcessInstance(PROC_INST_ID);
    }

    @Test
    @DisplayName("listTaskRecords 透传 Mapper 按实例查询")
    void listTaskRecords()
    {
        OaTaskRecord record = new OaTaskRecord();
        when(oaTaskRecordMapper.selectOaTaskRecordByInstanceId(9L)).thenReturn(Arrays.asList(record));
        List<OaTaskRecord> result = service.listTaskRecords(9L);
        assertEquals(1, result.size());
        assertSame(record, result.get(0));
    }

    @Nested
    @DisplayName("getProcessBpmnXml 流程图 XML")
    class BpmnXml
    {
        @Test
        @DisplayName("流程定义不存在时返回 null")
        void missingDefinition()
        {
            when(processDefinitionQuery.singleResult()).thenReturn(null);
            assertNull(service.getProcessBpmnXml(DEF_ID));
        }

        @Test
        @DisplayName("读取资源流并按 UTF-8 返回 XML 字符串")
        void readXml()
        {
            when(processDefinition.getDeploymentId()).thenReturn(DEPLOY_ID);
            when(processDefinition.getResourceName()).thenReturn("proc.bpmn20.xml");
            InputStream in = new ByteArrayInputStream("<definitions/>".getBytes(StandardCharsets.UTF_8));
            when(repositoryService.getResourceAsStream(DEPLOY_ID, "proc.bpmn20.xml")).thenReturn(in);

            String xml = service.getProcessBpmnXml(DEF_ID);
            assertEquals("<definitions/>", xml);
        }

        @Test
        @DisplayName("读取 IO 异常时包装为运行时异常")
        void wrapFailure()
        {
            when(processDefinition.getDeploymentId()).thenReturn(DEPLOY_ID);
            when(processDefinition.getResourceName()).thenReturn("proc.bpmn20.xml");
            // getResourceAsStream 在 try 块外，仅 readAllBytes() 在 try 内，故让读取本身抛 IOException
            InputStream broken = new InputStream()
            {
                @Override
                public int read() throws java.io.IOException
                {
                    throw new java.io.IOException("流读取失败");
                }
            };
            when(repositoryService.getResourceAsStream(DEPLOY_ID, "proc.bpmn20.xml")).thenReturn(broken);
            RuntimeException ex = assertThrows(RuntimeException.class,
                    () -> service.getProcessBpmnXml(DEF_ID));
            assertEquals("读取流程图失败", ex.getMessage());
        }
    }

    @Test
    @DisplayName("deleteDeployment 透传引擎级联删除部署")
    void deleteDeployment()
    {
        service.deleteDeployment(DEPLOY_ID);
        verify(repositoryService).deleteDeployment(DEPLOY_ID, true);
    }
}
