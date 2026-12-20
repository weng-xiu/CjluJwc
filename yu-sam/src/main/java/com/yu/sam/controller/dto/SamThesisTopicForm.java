package com.yu.sam.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;

/**
 * 毕业论文选题库表单，只声明客户端可写字段。
 *
 * <p>electedCount 由选题流程维护（insert 置 0、学生选题时递增、选满自动改状态），
 * auditOpinion 由 auditTopic 写入审核意见，二者客户端可写即等于可伪造选题占用与审核结论，故剥离。
 * status 保留：管理端新增/编辑对话框可选「待审核/可选题/已下架」，insert 仅在为空时兜底为待审核。</p>
 */
public class SamThesisTopicForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 题目ID（编辑时必传） */
    private Long topicId;

    /** 届别（如2026） */
    @NotBlank(message = "届别不能为空")
    private String planYear;

    /** 论文（设计）题目 */
    @NotBlank(message = "论文题目不能为空")
    private String topicName;

    /** 题目来源（0教师科研课题 1生产社会实践 2学生自拟 3学科竞赛） */
    private String topicSource;

    /** 适用专业ID */
    private Long majorId;

    /** 所属学院ID */
    private Long deptId;

    /** 指导教师登录名 */
    private String advisor;

    /** 指导教师姓名 */
    private String advisorName;

    /** 可选题人数 */
    private Integer capacity;

    /** 难度（1基础 2中等 3较高） */
    private String difficulty;

    /** 题目简介与完成要求 */
    private String intro;

    /** 状态（0待审核 1可选题 2已选满 3已下架） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getTopicId() { return topicId; }
    public void setTopicId(Long topicId) { this.topicId = topicId; }

    public String getPlanYear() { return planYear; }
    public void setPlanYear(String planYear) { this.planYear = planYear; }

    public String getTopicName() { return topicName; }
    public void setTopicName(String topicName) { this.topicName = topicName; }

    public String getTopicSource() { return topicSource; }
    public void setTopicSource(String topicSource) { this.topicSource = topicSource; }

    public Long getMajorId() { return majorId; }
    public void setMajorId(Long majorId) { this.majorId = majorId; }

    public Long getDeptId() { return deptId; }
    public void setDeptId(Long deptId) { this.deptId = deptId; }

    public String getAdvisor() { return advisor; }
    public void setAdvisor(String advisor) { this.advisor = advisor; }

    public String getAdvisorName() { return advisorName; }
    public void setAdvisorName(String advisorName) { this.advisorName = advisorName; }

    public Integer getCapacity() { return capacity; }
    public void setCapacity(Integer capacity) { this.capacity = capacity; }

    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }

    public String getIntro() { return intro; }
    public void setIntro(String intro) { this.intro = intro; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
