package com.yu.tpm.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotNull;

/**
 * 排课表单，只声明客户端可写字段。
 *
 * <p>courseName/teacherName/classroomName/buildingName/maxStudents/teacherId/semesterId
 * 都是联表装配的展示字段（teacherId/semesterId 由开课计划反查而来），insert/update 不写 ——
 * 客户端可写会让人误以为能改归属，实际落库被忽略；delFlag 由软删接口维护；
 * 审计四列与 params/searchValue 来自 BaseEntity。校验注解与实体 getter 一致（offeringId 必填）。</p>
 */
public class TpmScheduleForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 排课ID（编辑时必传） */
    private Long scheduleId;

    /** 开课ID */
    @NotNull(message = "开课ID不能为空")
    private Long offeringId;

    /** 教室ID */
    private Long classroomId;

    /** 星期几（1-7） */
    private Integer weekDay;

    /** 开始节次 */
    private Integer startPeriod;

    /** 结束节次 */
    private Integer endPeriod;

    /** 起始周 */
    private Integer startWeek;

    /** 结束周 */
    private Integer endWeek;

    /** 排课方式（manual手动/auto自动） */
    private String scheduleType;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getScheduleId() { return scheduleId; }
    public void setScheduleId(Long scheduleId) { this.scheduleId = scheduleId; }

    public Long getOfferingId() { return offeringId; }
    public void setOfferingId(Long offeringId) { this.offeringId = offeringId; }

    public Long getClassroomId() { return classroomId; }
    public void setClassroomId(Long classroomId) { this.classroomId = classroomId; }

    public Integer getWeekDay() { return weekDay; }
    public void setWeekDay(Integer weekDay) { this.weekDay = weekDay; }

    public Integer getStartPeriod() { return startPeriod; }
    public void setStartPeriod(Integer startPeriod) { this.startPeriod = startPeriod; }

    public Integer getEndPeriod() { return endPeriod; }
    public void setEndPeriod(Integer endPeriod) { this.endPeriod = endPeriod; }

    public Integer getStartWeek() { return startWeek; }
    public void setStartWeek(Integer startWeek) { this.startWeek = startWeek; }

    public Integer getEndWeek() { return endWeek; }
    public void setEndWeek(Integer endWeek) { this.endWeek = endWeek; }

    public String getScheduleType() { return scheduleType; }
    public void setScheduleType(String scheduleType) { this.scheduleType = scheduleType; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
