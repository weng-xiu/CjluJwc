package com.yu.aem.controller.dto;

import java.io.Serializable;
import java.util.Date;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * 督导听课记录表单，只声明客户端可写字段。
 *
 * <p>审计列（createBy/createTime/updateBy/updateTime）来自 BaseEntity 并由服务端赋值，
 * params 是数据权限容器（selectAemSupervisionRecordList 的 ${params.dataScope} 原样拼接点），
 * searchValue 为查询辅助字段，三者均不出现在本表单。
 * insertAemSupervisionRecord/updateAemSupervisionRecord 只补时间戳，其余列均由请求体提交，
 * 故听课业务列全部保留。</p>
 */
public class AemSupervisionRecordForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 记录ID（编辑时必传） */
    private Long recordId;

    /** 课程ID */
    @NotNull(message = "课程ID不能为空")
    private Long courseId;

    /** 授课教师ID */
    @NotNull(message = "授课教师不能为空")
    private Long teacherId;

    /** 督导姓名 */
    @NotBlank(message = "督导姓名不能为空")
    @Size(min = 0, max = 50, message = "督导姓名长度不能超过50个字符")
    private String supervisor;

    /** 听课日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date visitDate;

    /** 听课节数 */
    private Integer classHours;

    /** 教学内容 */
    private String teachingContent;

    /** 评价评分 */
    private Double evaluationScore;

    /** 评价等级（0优秀 1良好 2合格 3不合格） */
    private String evaluationLevel;

    /** 改进建议 */
    private String suggestion;

    /** 记录类型（0常规听课 1专项督导 2反馈复查） */
    private String recordType;

    /** 状态 */
    private String status;

    /** 备注 */
    private String remark;

    public Long getRecordId() { return recordId; }
    public void setRecordId(Long recordId) { this.recordId = recordId; }

    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }

    public Long getTeacherId() { return teacherId; }
    public void setTeacherId(Long teacherId) { this.teacherId = teacherId; }

    public String getSupervisor() { return supervisor; }
    public void setSupervisor(String supervisor) { this.supervisor = supervisor; }

    public Date getVisitDate() { return visitDate; }
    public void setVisitDate(Date visitDate) { this.visitDate = visitDate; }

    public Integer getClassHours() { return classHours; }
    public void setClassHours(Integer classHours) { this.classHours = classHours; }

    public String getTeachingContent() { return teachingContent; }
    public void setTeachingContent(String teachingContent) { this.teachingContent = teachingContent; }

    public Double getEvaluationScore() { return evaluationScore; }
    public void setEvaluationScore(Double evaluationScore) { this.evaluationScore = evaluationScore; }

    public String getEvaluationLevel() { return evaluationLevel; }
    public void setEvaluationLevel(String evaluationLevel) { this.evaluationLevel = evaluationLevel; }

    public String getSuggestion() { return suggestion; }
    public void setSuggestion(String suggestion) { this.suggestion = suggestion; }

    public String getRecordType() { return recordType; }
    public void setRecordType(String recordType) { this.recordType = recordType; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
