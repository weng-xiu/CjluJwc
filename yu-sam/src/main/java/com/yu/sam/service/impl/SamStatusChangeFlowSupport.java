package com.yu.sam.service.impl;

import java.util.List;
import java.util.Map;

import com.yu.common.core.domain.entity.SysDept;
import com.yu.common.utils.date.DateUtils;
import com.yu.oa.domain.OaProcessInstance;
import com.yu.oa.workflow.service.impl.OaWorkflowServiceImpl;
import com.yu.oa.workflow.service.impl.OaWorkflowServiceImpl;
import com.yu.sam.domain.SamStudent;
import com.yu.sam.mapper.SamLinkageMapper;
import com.yu.sam.workflow.StatusChangeApprovalHandler;
import com.yu.system.facade.SystemCollaborationFacade;

/**
 * 学籍异动流程判定与联动执行（A-9：从 {@link SamStatusChangeServiceImpl} 拆出）。
 *
 * @author yu
 */
final class SamStatusChangeFlowSupport
{
    private SamStatusChangeFlowSupport()
    {
    }

    static String resolveDeptApprover(SystemCollaborationFacade sysDeptService, SamStudent student, String starter)
    {
        if (student != null && student.getDeptId() != null)
        {
            SysDept dept = sysDeptService.selectDeptById(student.getDeptId());
            if (dept != null && dept.getLeader() != null && !dept.getLeader().trim().isEmpty()
                    && !dept.getLeader().equals(starter))
            {
                return dept.getLeader();
            }
        }
        // fallback：使用admin
        return "admin";
    }

    static String resolveAcademicAffairsApprover(String starter)
    {
        // 教务处审批人固定为admin，实际可配置
        return "admin";
    }

    static boolean isProcessFinished(OaWorkflowServiceImpl workflowService, String procInstId, String assignee)
    {
        if (procInstId == null)
        {
            return true;
        }
        // 检查该流程实例是否还有当前用户的待办
        org.flowable.task.api.Task remaining = workflowService.listTodoTasks(assignee, null).stream()
                .filter(t -> procInstId.equals(t.getProcessInstanceId()))
                .findFirst().orElse(null);
        // 也要检查其他审批人是否有待办（流程是否真正结束）
        // 简化：如果assignee完成且是最后一级，查流程实例状态
        List<Map<String, Object>> instances = workflowService.listProcessInstances(null, null, "running");
        for (Map<String, Object> inst : instances)
        {
            if (procInstId.equals(inst.get("processInstanceId")))
            {
                // 还有更多任务未完成（检查是否有其他人有待办）
                return checkNoMoreTasks(workflowService, procInstId);
            }
        }
        return true; // 流程已不在运行中
    }

    private static boolean checkNoMoreTasks(OaWorkflowServiceImpl workflowService, String procInstId)
    {
        // 查询流程实例详情看是否还有活跃任务
        Map<String, Object> detail = workflowService.getProcessInstanceDetail(procInstId);
        if (detail == null)
        {
            return true;
        }
        // 如果有endTime说明已结束
        return detail.get("endTime") != null;
    }

    static void executeLinkage(StatusChangeApprovalHandler approvalHandler, SamLinkageMapper linkageMapper,
            SamStudent student, String targetStatus)
    {
        if (student == null || targetStatus == null)
        {
            return;
        }
        List<String> actions = approvalHandler.buildLinkageActions(student, targetStatus);
        for (String action : actions)
        {
            if (action.startsWith("FREEZE_ENROLLMENT:"))
            {
                linkageMapper.freezeEnrollment(student.getStudentId());
            }
            else if (action.startsWith("UNFREEZE_ENROLLMENT:"))
            {
                linkageMapper.unfreezeEnrollment(student.getStudentId());
            }
            else if (action.startsWith("FLAG_GRADE:"))
            {
                linkageMapper.flagGradeRecords(student.getStudentId(), "学籍异动标记-" + targetStatus);
            }
            else if (action.startsWith("STOP_PAYMENT:"))
            {
                linkageMapper.stopPayment(student.getStudentId());
            }
            else if (action.startsWith("RESUME_PAYMENT:"))
            {
                linkageMapper.resumePayment(student.getStudentId());
            }
        }
    }

    static void updateProcessInstanceStatus(OaWorkflowServiceImpl workflowService, String procInstId, String status)
    {
        if (procInstId == null)
        {
            return;
        }
        OaProcessInstance query = new OaProcessInstance();
        query.setProcInstId(procInstId);
        List<OaProcessInstance> list = workflowService.selectProcessInstanceList(query);
        if (!list.isEmpty())
        {
            OaProcessInstance instance = list.get(0);
            instance.setProcessStatus(status);
            instance.setEndTime(DateUtils.getNowDate());
            instance.setUpdateTime(DateUtils.getNowDate());
            workflowService.updateProcessInstance(instance);
        }
    }
}
