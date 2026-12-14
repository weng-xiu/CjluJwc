package com.yu.aem.service.impl;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.yu.aem.domain.AemGradeRecord;
import com.yu.aem.domain.AemGradeReview;
import com.yu.aem.mapper.AemGradeRecordMapper;
import com.yu.aem.mapper.AemGradeReviewMapper;
import com.yu.aem.service.impl.AemGradeRecordServiceImpl;
import com.yu.common.exception.ServiceException;
import com.yu.common.utils.date.DateUtils;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.common.utils.text.StringUtils;
import com.yu.oa.domain.OaProcessInstance;
import com.yu.oa.workflow.service.impl.OaWorkflowServiceImpl;
import com.yu.oa.workflow.service.impl.OaWorkflowServiceImpl;

/**
 * 成绩复核流程与成绩回写（A-9：从 {@link AemGradeReviewServiceImpl} 拆出）。
 *
 * @author yu
 */
final class AemGradeReviewFlowSupport
{
    private static final Logger log = LoggerFactory.getLogger(AemGradeReviewFlowSupport.class);

    private AemGradeReviewFlowSupport()
    {
    }

    /** 该成绩是否存在审批中（0/4）的其他申请 */
    static boolean hasPendingReview(AemGradeReviewMapper mapper, Long gradeId, Long excludeReviewId)
    {
        AemGradeReview query = new AemGradeReview();
        query.setGradeId(gradeId);
        List<AemGradeReview> list = mapper.selectAemGradeReviewList(query);
        for (AemGradeReview r : list)
        {
            if ((AemGradeReviewServiceImpl.ST_PENDING.equals(r.getApproveStatus())
                    || AemGradeReviewServiceImpl.ST_AA.equals(r.getApproveStatus()))
                    && (excludeReviewId == null || !excludeReviewId.equals(r.getReviewId())))
            {
                return true;
            }
        }
        return false;
    }

    /** 终审通过后回写成绩、置已复核并重算GPA（失败不影响审批落库） */
    static void writeBackGrade(AemGradeRecordMapper recordMapper, AemGradeRecordServiceImpl recordService,
            AemGradeReview review)
    {
        AemGradeRecord gradeRecord = recordMapper.selectAemGradeRecordByGradeId(review.getGradeId());
        if (gradeRecord == null)
        {
            return;
        }
        gradeRecord.setTotalScore(review.getNewScore());
        gradeRecord.setIsReviewed("1");
        gradeRecord.setUpdateTime(DateUtils.getNowDate());
        recordMapper.updateAemGradeRecord(gradeRecord);
        try
        {
            recordService.calculateStudentGpa(review.getStudentId(), gradeRecord.getSemesterId(), null);
        }
        catch (Exception e)
        {
            log.warn("成绩变更后GPA重算失败（studentId={}）：{}", review.getStudentId(), e.getMessage());
        }
    }

    /** 定位流程实例当前活动任务并完成（以任务实际办理人身份完成，兼容管理员代办） */
    @SuppressWarnings("unchecked")
    static void completeActiveTask(OaWorkflowServiceImpl workflowService, String procInstId, boolean approved,
            String comment)
    {
        Map<String, Object> detail = workflowService.getProcessInstanceDetail(procInstId);
        if (detail == null)
        {
            throw new ServiceException("流程实例不存在或已结束");
        }
        List<Map<String, Object>> tasks = (List<Map<String, Object>>) detail.get("tasks");
        Map<String, Object> active = null;
        if (tasks != null)
        {
            for (Map<String, Object> t : tasks)
            {
                if (t.get("endTime") == null)
                {
                    active = t;
                    break;
                }
            }
        }
        if (active == null)
        {
            throw new ServiceException("没有待处理的审批任务");
        }
        String taskId = String.valueOf(active.get("taskId"));
        String assignee = active.get("assignee") != null ? String.valueOf(active.get("assignee"))
                : SecurityUtils.getUsername();
        Map<String, Object> variables = new HashMap<>();
        variables.put("approved", approved);
        workflowService.completeTask(taskId, assignee, variables, comment);
    }

    /** 解析课程负责人初审人：课程最近开课教师登录名，无则取配置兑底 */
    static String resolveDeptApprover(AemGradeReviewMapper reviewMapper, AemGradeRecordMapper recordMapper,
            AemGradeReview review, String starter, String deptApproverConfig)
    {
        try
        {
            if (review.getCourseId() != null)
            {
                AemGradeRecord grade = recordMapper.selectAemGradeRecordByGradeId(review.getGradeId());
                String login = reviewMapper.selectCourseTeacherLogin(review.getCourseId(),
                        grade != null ? grade.getSemesterId() : null);
                if (StringUtils.isNotEmpty(login) && !login.equals(starter))
                {
                    return login;
                }
            }
        }
        catch (Exception e)
        {
            log.warn("解析课程负责人失败（reviewId={}）：{}", review.getReviewId(), e.getMessage());
        }
        return StringUtils.isNotEmpty(deptApproverConfig) ? deptApproverConfig : "admin";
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
