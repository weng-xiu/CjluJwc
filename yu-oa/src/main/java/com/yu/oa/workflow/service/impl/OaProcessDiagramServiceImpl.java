package com.yu.oa.workflow.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.flowable.bpmn.model.BpmnModel;
import org.flowable.bpmn.model.Process;
import org.flowable.engine.HistoryService;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.TaskService;
import org.flowable.engine.history.HistoricActivityInstance;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.task.api.Task;
import org.flowable.task.api.history.HistoricTaskInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.yu.common.utils.date.DateUtils;
import com.yu.oa.workflow.domain.vo.ProcessDiagramVo;
import com.yu.oa.workflow.service.IOaProcessDiagramService;

/**
 * 流程图渲染数据服务实现
 *
 * 项目内流程定义均为手写 BPMN（无 BPMNDI 图形信息），故按拓扑做分层自动布局：
 * 以开始事件为第 0 层，沿连线做最长路径松弛定层，同层按出现顺序排布并垂直居中，
 * 回退连线（驳回环）走节点下方绕行，最终输出纯坐标 + 状态数据由前端 SVG 渲染。
 *
 * @author ruoyi
 * @date 2026-09-26
 */
@Service
public class OaProcessDiagramServiceImpl implements IOaProcessDiagramService
{
    @Autowired
    private RepositoryService repositoryService;

    @Autowired
    private HistoryService historyService;

    @Autowired
    private TaskService taskService;

    @Override
    public ProcessDiagramVo buildDiagram(String processInstanceId)
    {
        HistoricProcessInstance hpi = historyService.createHistoricProcessInstanceQuery()
                .processInstanceId(processInstanceId).singleResult();
        if (hpi == null)
        {
            return null;
        }
        BpmnModel model = repositoryService.getBpmnModel(hpi.getProcessDefinitionId());
        Process process = model == null ? null : model.getMainProcess();
        if (process == null)
        {
            return null;
        }

        ProcessDiagramVo vo = new ProcessDiagramVo();
        vo.setProcessInstanceId(processInstanceId);
        vo.setProcessDefinitionId(hpi.getProcessDefinitionId());
        vo.setProcessDefinitionName(hpi.getProcessDefinitionName());
        vo.setFinished(hpi.getEndTime() != null);

        Map<String, ProcessDiagramVo.Node> nodeMap = ProcessDiagramLayoutSupport.collectNodes(process);
        List<ProcessDiagramVo.Edge> edges = ProcessDiagramLayoutSupport.collectEdges(process, nodeMap);
        if (nodeMap.isEmpty())
        {
            return vo;
        }

        Map<String, Integer> layers = ProcessDiagramLayoutSupport.assignLayers(nodeMap, edges);
        ProcessDiagramLayoutSupport.layout(nodeMap, edges, layers);

        fillProgress(vo, nodeMap, edges, processInstanceId);

        vo.setNodes(new ArrayList<>(nodeMap.values()));
        vo.setEdges(edges);
        return vo;
    }

    /**
     * 填充进度：已办节点、进行中节点、已流转连线
     */
    private void fillProgress(ProcessDiagramVo vo, Map<String, ProcessDiagramVo.Node> nodeMap,
            List<ProcessDiagramVo.Edge> edges, String processInstanceId)
    {
        Set<String> finishedActivities = new HashSet<>();
        Set<String> activeActivities = new HashSet<>();
        Set<String> passedFlows = new HashSet<>();
        for (HistoricActivityInstance hai : historyService.createHistoricActivityInstanceQuery()
                .processInstanceId(processInstanceId).list())
        {
            if ("sequenceFlow".equals(hai.getActivityType()))
            {
                if (hai.getEndTime() != null || hai.getStartTime() != null)
                {
                    passedFlows.add(hai.getActivityId());
                }
                continue;
            }
            if (hai.getEndTime() != null)
            {
                finishedActivities.add(hai.getActivityId());
            }
            else
            {
                activeActivities.add(hai.getActivityId());
            }
        }
        Map<String, HistoricTaskInstance> taskByNode = new HashMap<>();
        List<HistoricTaskInstance> tasks = historyService.createHistoricTaskInstanceQuery()
                .processInstanceId(processInstanceId)
                .orderByHistoricTaskInstanceStartTime().asc().list();
        for (HistoricTaskInstance task : tasks)
        {
            // 同一节点可能被驳回重入，保留最后一次办理信息
            taskByNode.put(task.getTaskDefinitionKey(), task);
        }
        Map<String, Task> running = new HashMap<>();
        for (Task task : taskService.createTaskQuery().processInstanceId(processInstanceId).list())
        {
            running.put(task.getTaskDefinitionKey(), task);
        }
        for (ProcessDiagramVo.Node node : nodeMap.values())
        {
            HistoricTaskInstance task = taskByNode.get(node.getId());
            if (task != null)
            {
                node.setAssignee(task.getAssignee());
                if (task.getEndTime() != null)
                {
                    node.setFinishTime(
                            DateUtils.parseDateToStr(DateUtils.YYYY_MM_DD_HH_MM_SS, task.getEndTime()));
                }
            }
            if (running.containsKey(node.getId()) || activeActivities.contains(node.getId()))
            {
                node.setState("active");
                Task task2 = running.get(node.getId());
                if (task2 != null && task2.getAssignee() != null)
                {
                    node.setAssignee(task2.getAssignee());
                }
            }
            else if (finishedActivities.contains(node.getId()))
            {
                node.setState("finished");
            }
        }
        for (ProcessDiagramVo.Edge edge : edges)
        {
            boolean passed = passedFlows.contains(edge.getId())
                    || ("finished".equals(nodeMap.get(edge.getSource()).getState())
                            && !"pending".equals(nodeMap.get(edge.getTarget()).getState()));
            edge.setState(passed ? "passed" : "pending");
        }
    }
}
