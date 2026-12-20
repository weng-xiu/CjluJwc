package com.yu.sam.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 毕业论文档案表单，只声明客户端可写字段。
 *
 * <p>成绩与环节结果字段（checkRate/checkPass/defenseScore/totalScore/gradeLevel/
 * isQualified/sampleStatus/archiveTime）由 submitStage、auditStage、recordCheck、
 * archiveGrade、markSample 按状态机改写 —— 其中 isQualified 是学位审核论文分项的唯一判据，
 * 客户端可写即等于可自行宣布「论文合格」；学期名称、学号姓名等为联查展示字段，
 * processes 为详情装配用集合。以上字段刻意不出现在本表单。
 * currentStage/stageStatus 保留：建档时管理端表单可选择初始环节（insertSamThesis 会采用
 * 客户端值、为空才落默认 开题/待提交），编辑时前端虽置灰但仍回传原值。</p>
 */
public class SamThesisForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 论文ID（编辑时必传） */
    private Long thesisId;

    /** 届别（如2026） */
    @NotBlank(message = "届别不能为空")
    private String planYear;

    /** 学生ID */
    @NotNull(message = "学生不能为空")
    private Long studentId;

    /** 选题库题目ID */
    private Long topicId;

    /** 论文题目快照 */
    private String topicName;

    /** 指导教师登录名 */
    private String advisor;

    /** 指导教师姓名 */
    private String advisorName;

    /** 当前环节（1选题 2开题 3中期检查 4查重 5答辩 6成绩归档） */
    private String currentStage;

    /** 当前环节状态（0待提交 1待审核 2已通过 3已退回） */
    private String stageStatus;

    /** 记录状态（0正常 1作废） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getThesisId() { return thesisId; }
    public void setThesisId(Long thesisId) { this.thesisId = thesisId; }

    public String getPlanYear() { return planYear; }
    public void setPlanYear(String planYear) { this.planYear = planYear; }

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public Long getTopicId() { return topicId; }
    public void setTopicId(Long topicId) { this.topicId = topicId; }

    public String getTopicName() { return topicName; }
    public void setTopicName(String topicName) { this.topicName = topicName; }

    public String getAdvisor() { return advisor; }
    public void setAdvisor(String advisor) { this.advisor = advisor; }

    public String getAdvisorName() { return advisorName; }
    public void setAdvisorName(String advisorName) { this.advisorName = advisorName; }

    public String getCurrentStage() { return currentStage; }
    public void setCurrentStage(String currentStage) { this.currentStage = currentStage; }

    public String getStageStatus() { return stageStatus; }
    public void setStageStatus(String stageStatus) { this.stageStatus = stageStatus; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
