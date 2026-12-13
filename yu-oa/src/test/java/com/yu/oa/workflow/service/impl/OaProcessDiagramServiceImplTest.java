package com.yu.oa.workflow.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import org.flowable.bpmn.model.BpmnModel;
import org.flowable.bpmn.model.EndEvent;
import org.flowable.bpmn.model.ExclusiveGateway;
import org.flowable.bpmn.model.Process;
import org.flowable.bpmn.model.SequenceFlow;
import org.flowable.bpmn.model.ServiceTask;
import org.flowable.bpmn.model.StartEvent;
import org.flowable.bpmn.model.SubProcess;
import org.flowable.bpmn.model.UserTask;
import org.flowable.engine.HistoryService;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.TaskService;
import org.flowable.engine.history.HistoricActivityInstance;
import org.flowable.engine.history.HistoricActivityInstanceQuery;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.engine.history.HistoricProcessInstanceQuery;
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

import com.yu.common.utils.date.DateUtils;
import com.yu.oa.workflow.domain.vo.ProcessDiagramVo;

/**
 * 流程图渲染数据服务测试（G5 覆盖率爬坡 · V6.33 · yu-oa）。
 *
 * <p>锁定自动布局的真实规则：节点收集跳过连线与无 id 元素、子流程整体作为一个节点；
 * 名称空串按「开始/结束/回退元素 id」兜底；连线只保留两端都在节点集内的，条件表达式空白视为无条件；
 * 分层用最长路径松弛且 DFS 识别驳回环为回退边，同层垂直居中、回退边按序走画布下方泳道；
 * 进度填充区分已办/进行中/未到达与 passed 连线，同一节点驳回重入取最后一次办理信息、运行中任务办理人覆盖历史。
 * Flowable 三大引擎接口全部 Mock，不触 Spring 容器、不连库不连真实引擎。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OaProcessDiagramServiceImplTest
{
    /** 流程实例ID */
    private static final String PROC_INST_ID = "proc-2002";

    /** 流程定义ID */
    private static final String DEF_ID = "def-3003";

    /** 列间距 */
    private static final int COL_GAP = 230;

    /** 行间距 */
    private static final int ROW_GAP = 120;

    /** 画布左边距 */
    private static final int MARGIN_X = 40;

    /** 画布上边距 */
    private static final int MARGIN_Y = 40;

    @Mock
    private RepositoryService repositoryService;

    @Mock
    private HistoryService historyService;

    @Mock
    private TaskService taskService;

    @Mock
    private HistoricProcessInstanceQuery processInstanceQuery;

    @Mock
    private HistoricActivityInstanceQuery activityQuery;

    @Mock
    private HistoricTaskInstanceQuery historicTaskQuery;

    @Mock
    private TaskQuery taskQuery;

    @InjectMocks
    private OaProcessDiagramServiceImpl service;

    @BeforeEach
    void setUp()
    {
        when(historyService.createHistoricProcessInstanceQuery()).thenReturn(processInstanceQuery);
        when(processInstanceQuery.processInstanceId(anyString())).thenReturn(processInstanceQuery);
        when(historyService.createHistoricActivityInstanceQuery()).thenReturn(activityQuery);
        when(activityQuery.processInstanceId(anyString())).thenReturn(activityQuery);
        when(activityQuery.list()).thenReturn(Collections.emptyList());
        when(historyService.createHistoricTaskInstanceQuery()).thenReturn(historicTaskQuery);
        when(historicTaskQuery.processInstanceId(anyString())).thenReturn(historicTaskQuery);
        when(historicTaskQuery.orderByHistoricTaskInstanceStartTime()).thenReturn(historicTaskQuery);
        when(historicTaskQuery.asc()).thenReturn(historicTaskQuery);
        when(historicTaskQuery.list()).thenReturn(Collections.emptyList());
        when(taskService.createTaskQuery()).thenReturn(taskQuery);
        when(taskQuery.processInstanceId(anyString())).thenReturn(taskQuery);
        when(taskQuery.list()).thenReturn(Collections.emptyList());
    }

    @Nested
    @DisplayName("入参与模型缺失")
    class MissingInput
    {
        @Test
        @DisplayName("流程实例不存在时返回 null")
        void returnsNullWhenProcessInstanceMissing()
        {
            when(processInstanceQuery.singleResult()).thenReturn(null);

            assertNull(service.buildDiagram(PROC_INST_ID));
        }

        @Test
        @DisplayName("BPMN 模型缺失时返回 null")
        void returnsNullWhenBpmnModelMissing()
        {
            stubInstance(null);
            when(repositoryService.getBpmnModel(DEF_ID)).thenReturn(null);

            assertNull(service.buildDiagram(PROC_INST_ID));
        }

        @Test
        @DisplayName("主流程为空时返回 null")
        void returnsNullWhenMainProcessMissing()
        {
            BpmnModel model = mock(BpmnModel.class);
            when(model.getMainProcess()).thenReturn(null);
            stubInstance(null);
            when(repositoryService.getBpmnModel(DEF_ID)).thenReturn(model);

            assertNull(service.buildDiagram(PROC_INST_ID));
        }
    }

    @Nested
    @DisplayName("节点与连线收集")
    class Collect
    {
        @Test
        @DisplayName("流程无任何元素时返回空节点集合，且不查历史活动")
        void returnsEmptyDiagramWhenNoElements()
        {
            Process process = new Process();
            stubInstance(null);
            stubModel(process);

            ProcessDiagramVo vo = service.buildDiagram(PROC_INST_ID);

            assertNotNull(vo);
            assertTrue(vo.getNodes().isEmpty());
            assertTrue(vo.getEdges().isEmpty());
            assertEquals(PROC_INST_ID, vo.getProcessInstanceId());
            assertEquals(DEF_ID, vo.getProcessDefinitionId());
            assertEquals("公文流转", vo.getProcessDefinitionName());
            assertFalse(vo.isFinished());
        }

        @Test
        @DisplayName("实例有结束时间则 finished 为 true")
        void marksFinishedWhenInstanceEnded()
        {
            Process process = new Process();
            process.addFlowElement(start("start", null));
            stubInstance(new Date());
            stubModel(process);

            assertTrue(service.buildDiagram(PROC_INST_ID).isFinished());
        }

        @Test
        @DisplayName("节点类型、名称兜底与尺寸按元素类型解析")
        void resolvesNodeTypeNameAndSize()
        {
            Process process = new Process();
            process.addFlowElement(start("start", "  "));
            process.addFlowElement(end("end", null));
            process.addFlowElement(userTask("u1", "审批"));
            process.addFlowElement(serviceTask("st1", "自动服务"));
            process.addFlowElement(gateway("g1", "判断"));
            process.addFlowElement(subProcess("sp1", "子流程"));
            process.addFlowElement(noIdTask());
            stubInstance(null);
            stubModel(process);

            List<ProcessDiagramVo.Node> nodes = service.buildDiagram(PROC_INST_ID).getNodes();

            assertEquals(6, nodes.size());
            ProcessDiagramVo.Node start = node(nodes, "start");
            assertEquals("开始", start.getName());
            assertEquals("startEvent", start.getType());
            assertEquals(46, start.getWidth());
            assertEquals(46, start.getHeight());
            assertEquals("pending", start.getState());

            ProcessDiagramVo.Node end = node(nodes, "end");
            assertEquals("结束", end.getName());
            assertEquals("endEvent", end.getType());

            assertEquals("userTask", node(nodes, "u1").getType());
            assertEquals(150, node(nodes, "u1").getWidth());
            assertEquals(64, node(nodes, "u1").getHeight());
            assertEquals("task", node(nodes, "st1").getType());
            assertEquals("gateway", node(nodes, "g1").getType());
            assertEquals(58, node(nodes, "g1").getWidth());
            assertEquals("subProcess", node(nodes, "sp1").getType());
            assertEquals(160, node(nodes, "sp1").getWidth());
            assertEquals(70, node(nodes, "sp1").getHeight());
        }

        @Test
        @DisplayName("无名称的普通节点回退为元素 id")
        void fallsBackToElementIdWhenNameBlank()
        {
            Process process = new Process();
            process.addFlowElement(userTask("u-blank", "   "));
            stubInstance(null);
            stubModel(process);

            assertEquals("u-blank", service.buildDiagram(PROC_INST_ID).getNodes().get(0).getName());
        }

        @Test
        @DisplayName("连线只保留两端存在的，条件表达式空白视为无条件")
        void filtersDanglingEdgesAndResolvesConditional()
        {
            Process process = new Process();
            process.addFlowElement(start("start", "开始"));
            process.addFlowElement(userTask("u1", "审批"));
            process.addFlowElement(end("end", "结束"));
            process.addFlowElement(flow("f1", "start", "u1", "提交", null));
            process.addFlowElement(flow("f2", "u1", "end", "通过", "   "));
            process.addFlowElement(flow("f3", "u1", "ghost", "驳回", "${reject == true}"));
            stubInstance(null);
            stubModel(process);

            List<ProcessDiagramVo.Edge> edges = service.buildDiagram(PROC_INST_ID).getEdges();

            assertEquals(2, edges.size());
            assertEquals("f1", edges.get(0).getId());
            assertEquals("start", edges.get(0).getSource());
            assertEquals("u1", edges.get(0).getTarget());
            assertEquals("提交", edges.get(0).getName());
            assertFalse(edges.get(0).isConditional());
            assertFalse(edges.get(1).isConditional());
            assertEquals("pending", edges.get(1).getState());
        }

        @Test
        @DisplayName("条件表达式非空则标记为条件连线")
        void marksConditionalEdge()
        {
            Process process = new Process();
            process.addFlowElement(start("start", "开始"));
            process.addFlowElement(userTask("u1", "审批"));
            process.addFlowElement(flow("f1", "start", "u1", null, "${day > 3}"));
            stubInstance(null);
            stubModel(process);

            assertTrue(service.buildDiagram(PROC_INST_ID).getEdges().get(0).isConditional());
        }

        @Test
        @DisplayName("子流程整体作为一个节点，内部元素不单独展开")
        void treatsSubProcessAsSingleNode()
        {
            Process process = new Process();
            SubProcess sub = subProcess("sp1", "子流程");
            sub.addFlowElement(userTask("inner", "内部审批"));
            process.addFlowElement(sub);
            stubInstance(null);
            stubModel(process);

            List<ProcessDiagramVo.Node> nodes = service.buildDiagram(PROC_INST_ID).getNodes();

            assertEquals(1, nodes.size());
            assertEquals("sp1", nodes.get(0).getId());
        }
    }

    @Nested
    @DisplayName("分层与坐标")
    class Layout
    {
        @Test
        @DisplayName("单链按最长路径逐层右移，同层单节点顶部对齐")
        void laysChainByLongestPath()
        {
            Process process = new Process();
            process.addFlowElement(start("start", "开始"));
            process.addFlowElement(userTask("u1", "初审"));
            process.addFlowElement(userTask("u2", "复审"));
            process.addFlowElement(end("end", "结束"));
            process.addFlowElement(flow("f1", "start", "u1", null, null));
            process.addFlowElement(flow("f2", "u1", "u2", null, null));
            process.addFlowElement(flow("f3", "u2", "end", null, null));
            stubInstance(null);
            stubModel(process);

            ProcessDiagramVo vo = service.buildDiagram(PROC_INST_ID);

            assertEquals(MARGIN_X, node(vo.getNodes(), "start").getX());
            assertEquals(MARGIN_X + COL_GAP, node(vo.getNodes(), "u1").getX());
            assertEquals(MARGIN_X + 2 * COL_GAP, node(vo.getNodes(), "u2").getX());
            assertEquals(MARGIN_X + 3 * COL_GAP, node(vo.getNodes(), "end").getX());
            assertEquals(MARGIN_Y, node(vo.getNodes(), "start").getY());
            assertEquals(MARGIN_Y, node(vo.getNodes(), "u2").getY());
        }

        @Test
        @DisplayName("同层多节点按行间距排布并整体垂直居中")
        void centersNodesWithinLayer()
        {
            Process process = new Process();
            process.addFlowElement(start("start", "开始"));
            process.addFlowElement(gateway("g1", "判断"));
            process.addFlowElement(userTask("u1", "分支一"));
            process.addFlowElement(userTask("u2", "分支二"));
            process.addFlowElement(end("end", "结束"));
            process.addFlowElement(flow("f1", "start", "g1", null, null));
            process.addFlowElement(flow("f2", "g1", "u1", null, null));
            process.addFlowElement(flow("f3", "g1", "u2", null, null));
            process.addFlowElement(flow("f4", "u1", "end", null, null));
            process.addFlowElement(flow("f5", "u2", "end", null, null));
            stubInstance(null);
            stubModel(process);

            ProcessDiagramVo vo = service.buildDiagram(PROC_INST_ID);

            // 最大行数 2，单节点层偏移 (2-1)*120/2 = 60
            assertEquals(MARGIN_Y + 60, node(vo.getNodes(), "start").getY());
            assertEquals(MARGIN_Y + 60, node(vo.getNodes(), "end").getY());
            assertEquals(MARGIN_X + 2 * COL_GAP, node(vo.getNodes(), "u1").getX());
            assertEquals(MARGIN_X + 2 * COL_GAP, node(vo.getNodes(), "u2").getX());
            assertEquals(MARGIN_Y, node(vo.getNodes(), "u1").getY());
            assertEquals(MARGIN_Y + ROW_GAP, node(vo.getNodes(), "u2").getY());
        }

        @Test
        @DisplayName("前向连线同高时走两点直线")
        void routesStraightForwardEdgeWhenSameHeight()
        {
            Process process = new Process();
            process.addFlowElement(userTask("u1", "初审"));
            process.addFlowElement(userTask("u2", "复审"));
            process.addFlowElement(flow("f1", "u1", "u2", null, null));
            stubInstance(null);
            stubModel(process);

            ProcessDiagramVo.Edge edge = service.buildDiagram(PROC_INST_ID).getEdges().get(0);
            List<int[]> points = edge.getPoints();

            assertEquals(2, points.size());
            assertEquals(MARGIN_X + 150, points.get(0)[0]);
            assertEquals(MARGIN_Y + 32, points.get(0)[1]);
            assertEquals(MARGIN_X + COL_GAP, points.get(1)[0]);
            assertEquals(points.get(0)[1], points.get(1)[1]);
        }

        @Test
        @DisplayName("前向连线高度不同时走四段折线")
        void routesElbowForwardEdge()
        {
            Process process = new Process();
            process.addFlowElement(start("start", "开始"));
            process.addFlowElement(userTask("u1", "审批"));
            process.addFlowElement(flow("f1", "start", "u1", null, null));
            stubInstance(null);
            stubModel(process);

            List<int[]> points = service.buildDiagram(PROC_INST_ID).getEdges().get(0).getPoints();

            assertEquals(4, points.size());
            assertEquals(points.get(0)[1], points.get(1)[1]);
            assertEquals(points.get(1)[0], points.get(2)[0]);
            assertEquals(points.get(2)[1], points.get(3)[1]);
        }

        @Test
        @DisplayName("回退连线从节点底部走画布下方泳道，多条按序错开")
        void routesBackEdgesUnderCanvas()
        {
            Process process = new Process();
            process.addFlowElement(userTask("a", "A"));
            process.addFlowElement(userTask("b", "B"));
            process.addFlowElement(userTask("c", "C"));
            process.addFlowElement(userTask("d", "D"));
            process.addFlowElement(flow("f1", "a", "b", null, null));
            process.addFlowElement(flow("f2", "b", "a", "驳回", null));
            process.addFlowElement(flow("f3", "c", "d", null, null));
            process.addFlowElement(flow("f4", "d", "c", "驳回", null));
            stubInstance(null);
            stubModel(process);

            ProcessDiagramVo vo = service.buildDiagram(PROC_INST_ID);
            // 两条回退边各有两端，同层两行，画布底部 = 第二行底部
            int canvasBottom = MARGIN_Y + ROW_GAP + 64;
            int firstRowBottom = MARGIN_Y + 64;
            int secondRowBottom = canvasBottom;

            List<int[]> first = edge(vo.getEdges(), "f2").getPoints();
            List<int[]> second = edge(vo.getEdges(), "f4").getPoints();
            assertEquals(4, first.size());
            assertEquals(4, second.size());
            // b(y=40) → a(y=40)：从底部出发，走画布下方第一条泳道
            assertEquals(firstRowBottom, first.get(0)[1]);
            assertEquals(canvasBottom + 40, first.get(1)[1]);
            assertEquals(canvasBottom + 40, first.get(2)[1]);
            assertEquals(firstRowBottom, first.get(3)[1]);
            // d(y=160) → c(y=160)：第二条泳道再下移 26
            assertEquals(secondRowBottom, second.get(0)[1]);
            assertEquals(first.get(1)[1] + 26, second.get(1)[1]);
            assertEquals(secondRowBottom, second.get(3)[1]);
        }
    }

    @Nested
    @DisplayName("进度填充")
    class Progress
    {
        @Test
        @DisplayName("已办/进行中/未到达节点与已流转连线")
        void fillsNodeAndEdgeState()
        {
            Process process = new Process();
            process.addFlowElement(start("start", "开始"));
            process.addFlowElement(userTask("u1", "初审"));
            process.addFlowElement(userTask("u2", "复审"));
            process.addFlowElement(end("end", "结束"));
            process.addFlowElement(flow("f1", "start", "u1", null, null));
            process.addFlowElement(flow("f2", "u1", "u2", null, null));
            process.addFlowElement(flow("f3", "u2", "end", null, null));
            stubInstance(null);
            stubModel(process);
            Date finishedAt = new Date(1767225600000L);
            stubActivities(Arrays.asList(
                    activity("f1", "sequenceFlow", new Date(), new Date()),
                    activity("f2", "sequenceFlow", new Date(), null),
                    activity("f3", "sequenceFlow", null, null),
                    activity("u1", "userTask", new Date(), new Date()),
                    activity("u2", "userTask", new Date(), null)));
            HistoricTaskInstance done = historicTask("u1", "zhangsan", finishedAt);
            HistoricTaskInstance todo = historicTask("u2", "lisi", null);
            stubHistoricTasks(Arrays.asList(done, todo));
            Task running = runningTask("u2", "wangwu");
            stubRunningTasks(Collections.singletonList(running));

            ProcessDiagramVo vo = service.buildDiagram(PROC_INST_ID);

            ProcessDiagramVo.Node u1 = node(vo.getNodes(), "u1");
            assertEquals("finished", u1.getState());
            assertEquals("zhangsan", u1.getAssignee());
            assertEquals(DateUtils.parseDateToStr(DateUtils.YYYY_MM_DD_HH_MM_SS, finishedAt), u1.getFinishTime());
            ProcessDiagramVo.Node u2 = node(vo.getNodes(), "u2");
            assertEquals("active", u2.getState());
            // 运行中任务的办理人覆盖历史办理人
            assertEquals("wangwu", u2.getAssignee());
            assertEquals("pending", node(vo.getNodes(), "start").getState());
            assertEquals("pending", node(vo.getNodes(), "end").getState());
            assertEquals("passed", edge(vo.getEdges(), "f1").getState());
            assertEquals("passed", edge(vo.getEdges(), "f2").getState());
            assertEquals("pending", edge(vo.getEdges(), "f3").getState());
        }

        @Test
        @DisplayName("同一节点驳回重入取最后一次办理信息")
        void keepsLastHistoricTaskOnReentry()
        {
            Process process = new Process();
            process.addFlowElement(userTask("u1", "审批"));
            stubInstance(null);
            stubModel(process);
            HistoricTaskInstance old = historicTask("u1", "oldUser", new Date(1767225600000L));
            HistoricTaskInstance last = historicTask("u1", "newUser", new Date(1767312000000L));
            stubHistoricTasks(Arrays.asList(old, last));

            ProcessDiagramVo.Node u1 = service.buildDiagram(PROC_INST_ID).getNodes().get(0);

            assertEquals("newUser", u1.getAssignee());
            assertEquals(DateUtils.parseDateToStr(DateUtils.YYYY_MM_DD_HH_MM_SS, last.getEndTime()), u1.getFinishTime());
            // 节点状态只由历史活动记录决定；此处没有活动记录，故保持未到达
            assertEquals("pending", u1.getState());
        }

        @Test
        @DisplayName("运行中任务无办理人时不覆盖历史办理人")
        void keepsHistoricAssigneeWhenRunningTaskHasNoAssignee()
        {
            Process process = new Process();
            process.addFlowElement(userTask("u1", "审批"));
            stubInstance(null);
            stubModel(process);
            stubHistoricTasks(Collections.singletonList(historicTask("u1", "historyUser", null)));
            stubActivities(Collections.singletonList(activity("u1", "userTask", new Date(), null)));
            stubRunningTasks(Collections.singletonList(runningTask("u1", null)));

            ProcessDiagramVo.Node u1 = service.buildDiagram(PROC_INST_ID).getNodes().get(0);

            assertEquals("active", u1.getState());
            assertEquals("historyUser", u1.getAssignee());
            assertNull(u1.getFinishTime());
        }

        @Test
        @DisplayName("无流转记录时源节点已办且目标非未到达即视为已流转")
        void marksEdgePassedByNodeStates()
        {
            Process process = new Process();
            process.addFlowElement(userTask("u1", "初审"));
            process.addFlowElement(userTask("u2", "复审"));
            process.addFlowElement(flow("f1", "u1", "u2", null, null));
            stubInstance(null);
            stubModel(process);
            stubActivities(Arrays.asList(
                    activity("u1", "userTask", new Date(), new Date()),
                    activity("u2", "userTask", new Date(), null)));

            assertEquals("passed", service.buildDiagram(PROC_INST_ID).getEdges().get(0).getState());
        }
    }

    // ------------------------------------------------------------------
    // 构造与断言辅助
    // ------------------------------------------------------------------

    private void stubInstance(Date endTime)
    {
        HistoricProcessInstance hpi = mock(HistoricProcessInstance.class);
        when(hpi.getProcessDefinitionId()).thenReturn(DEF_ID);
        when(hpi.getProcessDefinitionName()).thenReturn("公文流转");
        when(hpi.getEndTime()).thenReturn(endTime);
        when(processInstanceQuery.singleResult()).thenReturn(hpi);
    }

    private void stubModel(Process process)
    {
        BpmnModel model = mock(BpmnModel.class);
        when(model.getMainProcess()).thenReturn(process);
        when(repositoryService.getBpmnModel(DEF_ID)).thenReturn(model);
    }

    private void stubActivities(List<HistoricActivityInstance> activities)
    {
        when(activityQuery.list()).thenReturn(activities);
    }

    private void stubHistoricTasks(List<HistoricTaskInstance> tasks)
    {
        when(historicTaskQuery.list()).thenReturn(tasks);
    }

    private void stubRunningTasks(List<Task> tasks)
    {
        when(taskQuery.list()).thenReturn(tasks);
    }

    private StartEvent start(String id, String name)
    {
        StartEvent event = new StartEvent();
        event.setId(id);
        event.setName(name);
        return event;
    }

    private EndEvent end(String id, String name)
    {
        EndEvent event = new EndEvent();
        event.setId(id);
        event.setName(name);
        return event;
    }

    private UserTask userTask(String id, String name)
    {
        UserTask task = new UserTask();
        task.setId(id);
        task.setName(name);
        return task;
    }

    private ServiceTask serviceTask(String id, String name)
    {
        ServiceTask task = new ServiceTask();
        task.setId(id);
        task.setName(name);
        return task;
    }

    private ExclusiveGateway gateway(String id, String name)
    {
        ExclusiveGateway gateway = new ExclusiveGateway();
        gateway.setId(id);
        gateway.setName(name);
        return gateway;
    }

    private SubProcess subProcess(String id, String name)
    {
        SubProcess sub = new SubProcess();
        sub.setId(id);
        sub.setName(name);
        return sub;
    }

    private UserTask noIdTask()
    {
        UserTask task = new UserTask();
        task.setName("无ID节点");
        return task;
    }

    private SequenceFlow flow(String id, String source, String target, String name, String condition)
    {
        SequenceFlow flow = new SequenceFlow();
        flow.setId(id);
        flow.setSourceRef(source);
        flow.setTargetRef(target);
        flow.setName(name);
        flow.setConditionExpression(condition);
        return flow;
    }

    private HistoricActivityInstance activity(String activityId, String type, Date startTime, Date endTime)
    {
        HistoricActivityInstance activity = mock(HistoricActivityInstance.class);
        when(activity.getActivityId()).thenReturn(activityId);
        when(activity.getActivityType()).thenReturn(type);
        when(activity.getStartTime()).thenReturn(startTime);
        when(activity.getEndTime()).thenReturn(endTime);
        return activity;
    }

    private HistoricTaskInstance historicTask(String definitionKey, String assignee, Date endTime)
    {
        HistoricTaskInstance task = mock(HistoricTaskInstance.class);
        when(task.getTaskDefinitionKey()).thenReturn(definitionKey);
        when(task.getAssignee()).thenReturn(assignee);
        when(task.getEndTime()).thenReturn(endTime);
        return task;
    }

    private Task runningTask(String definitionKey, String assignee)
    {
        Task task = mock(Task.class);
        when(task.getTaskDefinitionKey()).thenReturn(definitionKey);
        when(task.getAssignee()).thenReturn(assignee);
        return task;
    }

    private ProcessDiagramVo.Node node(List<ProcessDiagramVo.Node> nodes, String id)
    {
        for (ProcessDiagramVo.Node node : nodes)
        {
            if (id.equals(node.getId()))
            {
                return node;
            }
        }
        throw new AssertionError("节点不存在: " + id + "，实际: " + ids(nodes));
    }

    private ProcessDiagramVo.Edge edge(List<ProcessDiagramVo.Edge> edges, String id)
    {
        for (ProcessDiagramVo.Edge edge : edges)
        {
            if (id.equals(edge.getId()))
            {
                return edge;
            }
        }
        throw new AssertionError("连线不存在: " + id);
    }

    private List<String> ids(List<ProcessDiagramVo.Node> nodes)
    {
        List<String> ids = new ArrayList<>();
        for (ProcessDiagramVo.Node node : nodes)
        {
            ids.add(node.getId());
        }
        return ids;
    }
}
