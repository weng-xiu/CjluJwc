package com.yu.tpm.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotNull;

/**
 * 教师禁排时间片表单，只声明客户端可写字段。
 *
 * <p>semesterName/teacherName 是联表装配的展示字段、delFlag 由软删接口维护，
 * insert/update 都不写；审计四列与 params/searchValue 来自 BaseEntity。
 * 校验注解与实体 getter 一致（teacherId/weekDay/startPeriod/endPeriod 必填）。</p>
 */
public class TpmTeacherForbiddenForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 禁排ID（编辑时必传） */
    private Long forbiddenId;

    /** 学期ID（为空表示全学期通用禁排） */
    private Long semesterId;

    /** 教师ID */
    @NotNull(message = "教师不能为空")
    private Long teacherId;

    /** 星期几（1-7） */
    @NotNull(message = "星期不能为空")
    private Integer weekDay;

    /** 开始节次 */
    @NotNull(message = "开始节次不能为空")
    private Integer startPeriod;

    /** 结束节次 */
    @NotNull(message = "结束节次不能为空")
    private Integer endPeriod;

    /** 禁排原因 */
    private String reason;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getForbiddenId() { return forbiddenId; }
    public void setForbiddenId(Long forbiddenId) { this.forbiddenId = forbiddenId; }

    public Long getSemesterId() { return semesterId; }
    public void setSemesterId(Long semesterId) { this.semesterId = semesterId; }

    public Long getTeacherId() { return teacherId; }
    public void setTeacherId(Long teacherId) { this.teacherId = teacherId; }

    public Integer getWeekDay() { return weekDay; }
    public void setWeekDay(Integer weekDay) { this.weekDay = weekDay; }

    public Integer getStartPeriod() { return startPeriod; }
    public void setStartPeriod(Integer startPeriod) { this.startPeriod = startPeriod; }

    public Integer getEndPeriod() { return endPeriod; }
    public void setEndPeriod(Integer endPeriod) { this.endPeriod = endPeriod; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
