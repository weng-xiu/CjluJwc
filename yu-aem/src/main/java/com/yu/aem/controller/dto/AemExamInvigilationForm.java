package com.yu.aem.controller.dto;

import java.io.Serializable;
import java.util.Date;
import jakarta.validation.constraints.NotNull;
import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * 监考教师分配表单，只声明客户端可写字段。
 *
 * <p>examName/classroomName 是 selectAemExamInvigilationList 联查装配的展示字段（非持久化列），
 * 插入/更新语句不写；审计列（createBy/createTime/updateBy/updateTime）与 params 来自 BaseEntity，
 * 由服务端审计与数据权限填充。以上字段刻意不出现在本表单。</p>
 */
public class AemExamInvigilationForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 监考ID（编辑时必传） */
    private Long invigilationId;

    /** 考试ID */
    @NotNull(message = "考试ID不能为空")
    private Long examId;

    /** 教室ID */
    @NotNull(message = "教室ID不能为空")
    private Long classroomId;

    /** 监考教师ID */
    @NotNull(message = "监考教师不能为空")
    private Long teacherId;

    /** 考试日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date examDate;

    /** 开始时间 */
    private String startTime;

    /** 结束时间 */
    private String endTime;

    /** 职责（0主监考 1副监考 2巡考） */
    private String dutyType;

    /** 状态 */
    private String status;

    /** 备注 */
    private String remark;

    public Long getInvigilationId() { return invigilationId; }
    public void setInvigilationId(Long invigilationId) { this.invigilationId = invigilationId; }

    public Long getExamId() { return examId; }
    public void setExamId(Long examId) { this.examId = examId; }

    public Long getClassroomId() { return classroomId; }
    public void setClassroomId(Long classroomId) { this.classroomId = classroomId; }

    public Long getTeacherId() { return teacherId; }
    public void setTeacherId(Long teacherId) { this.teacherId = teacherId; }

    public Date getExamDate() { return examDate; }
    public void setExamDate(Date examDate) { this.examDate = examDate; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public String getDutyType() { return dutyType; }
    public void setDutyType(String dutyType) { this.dutyType = dutyType; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
