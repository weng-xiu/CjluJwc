package com.yu.aem.controller.dto;

import java.io.Serializable;
import java.util.Date;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * 考试安排表单，只声明客户端可写字段。
 *
 * <p>courseName 由 selectAemExamPlanList 联查 tpm_course_library 取得，是门户展示用的 transient 列；
 * seats/invigilations 是 selectAemExamPlanDetail 才装配的子表集合，insertAemExamPlan/updateAemExamPlan
 * 不写子表（排座与派监考各有独立入口）；审计列与 params 来自 BaseEntity，由服务端填充。
 * 以上字段刻意不出现在本表单。</p>
 */
public class AemExamPlanForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 考试ID（编辑时必传） */
    private Long examId;

    /** 考试名称 */
    @NotBlank(message = "考试名称不能为空")
    @Size(min = 0, max = 200, message = "考试名称长度不能超过200个字符")
    private String examName;

    /** 学期ID */
    @NotNull(message = "学期ID不能为空")
    private Long semesterId;

    /** 考试类型（0期末考试 1补考 2重修考试） */
    @NotBlank(message = "考试类型不能为空")
    @Size(min = 0, max = 1, message = "考试类型长度不能超过1个字符")
    private String examType;

    /** 课程ID */
    private Long courseId;

    /** 考试日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date examDate;

    /** 开始时间 */
    private String startTime;

    /** 结束时间 */
    private String endTime;

    /** 考试时长（分钟） */
    private Integer duration;

    /** 考生人数 */
    private Integer totalStudents;

    /** 安排状态（0未安排 1已安排 2已发布） */
    private String planStatus;

    /** 状态 */
    private String status;

    /** 备注 */
    private String remark;

    public Long getExamId() { return examId; }
    public void setExamId(Long examId) { this.examId = examId; }

    public String getExamName() { return examName; }
    public void setExamName(String examName) { this.examName = examName; }

    public Long getSemesterId() { return semesterId; }
    public void setSemesterId(Long semesterId) { this.semesterId = semesterId; }

    public String getExamType() { return examType; }
    public void setExamType(String examType) { this.examType = examType; }

    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }

    public Date getExamDate() { return examDate; }
    public void setExamDate(Date examDate) { this.examDate = examDate; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public Integer getDuration() { return duration; }
    public void setDuration(Integer duration) { this.duration = duration; }

    public Integer getTotalStudents() { return totalStudents; }
    public void setTotalStudents(Integer totalStudents) { this.totalStudents = totalStudents; }

    public String getPlanStatus() { return planStatus; }
    public void setPlanStatus(String planStatus) { this.planStatus = planStatus; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
