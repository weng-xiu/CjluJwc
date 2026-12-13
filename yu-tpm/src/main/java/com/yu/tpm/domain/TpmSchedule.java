package com.yu.tpm.domain;

import jakarta.validation.constraints.NotNull;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.yu.common.annotation.Excel;
import com.yu.common.core.domain.base.BaseEntity;

/**
 * 排课对象 tpm_schedule
 * 
 * @author ruoyi
 * @date 2026-05-09
 */
public class TpmSchedule extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 排课ID */
    private Long scheduleId;

    /** 开课ID */
    @Excel(name = "开课ID")
    private Long offeringId;

    /** 教室ID */
    @Excel(name = "教室ID")
    private Long classroomId;

    /** 星期几（1-7） */
    @Excel(name = "星期几")
    private Integer weekDay;

    /** 开始节次 */
    @Excel(name = "开始节次")
    private Integer startPeriod;

    /** 结束节次 */
    @Excel(name = "结束节次")
    private Integer endPeriod;

    /** 起始周 */
    @Excel(name = "起始周")
    private Integer startWeek;

    /** 结束周 */
    @Excel(name = "结束周")
    private Integer endWeek;

    /** 排课方式（manual手动/auto自动） */
    @Excel(name = "排课方式")
    private String scheduleType;

    /** 状态 */
    @Excel(name = "状态", readConverterExp = "0=正常,1=停用")
    private String status;

    /** 删除标志（0存在 2删除） */
    private String delFlag;

    // ========== 以下为关联查询的冗余字段，不映射到数据库 ==========

    /** 课程名称（关联查询） */
    private String courseName;

    /** 教师姓名（关联查询） */
    private String teacherName;

    /** 教室名称（关联查询） */
    private String classroomName;

    /** 教学楼名称（关联查询） */
    private String buildingName;

    /** 开课容量上限（关联查询） */
    private Integer maxStudents;

    /** 教师ID（关联查询） */
    private Long teacherId;

    /** 学期ID（关联查询） */
    private Long semesterId;

    public Long getScheduleId() { return scheduleId; }
    public void setScheduleId(Long scheduleId) { this.scheduleId = scheduleId; }

    @NotNull(message = "开课ID不能为空")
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

    public String getDelFlag() { return delFlag; }
    public void setDelFlag(String delFlag) { this.delFlag = delFlag; }

    public String getCourseName() { return courseName; }
    public void setCourseName(String courseName) { this.courseName = courseName; }

    public String getTeacherName() { return teacherName; }
    public void setTeacherName(String teacherName) { this.teacherName = teacherName; }

    public String getClassroomName() { return classroomName; }
    public void setClassroomName(String classroomName) { this.classroomName = classroomName; }

    public String getBuildingName() { return buildingName; }
    public void setBuildingName(String buildingName) { this.buildingName = buildingName; }

    public Integer getMaxStudents() { return maxStudents; }
    public void setMaxStudents(Integer maxStudents) { this.maxStudents = maxStudents; }

    public Long getTeacherId() { return teacherId; }
    public void setTeacherId(Long teacherId) { this.teacherId = teacherId; }

    public Long getSemesterId() { return semesterId; }
    public void setSemesterId(Long semesterId) { this.semesterId = semesterId; }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("scheduleId", getScheduleId())
            .append("offeringId", getOfferingId())
            .append("classroomId", getClassroomId())
            .append("weekDay", getWeekDay())
            .append("startPeriod", getStartPeriod())
            .append("endPeriod", getEndPeriod())
            .append("startWeek", getStartWeek())
            .append("endWeek", getEndWeek())
            .append("scheduleType", getScheduleType())
            .append("status", getStatus())
            .append("teacherId", getTeacherId())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("remark", getRemark())
            .toString();
    }
}
