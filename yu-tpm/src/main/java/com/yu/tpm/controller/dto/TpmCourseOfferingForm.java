package com.yu.tpm.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotNull;

/**
 * 开课计划表单，只声明客户端可写字段。
 *
 * <p>semesterName/courseName/courseCode/teacherName/campusName/credit/enrolledCount 均为
 * 联表/子查询装配的展示字段，insert/update 不写；enrolledCount（已选人数）只能由
 * occupySeat/releaseSeat/recountEnrolled 维护，客户端可写即会覆盖并发计数；
 * delFlag 由软删接口维护；审计四列与 params/searchValue 来自 BaseEntity
 * （params 另被列表 SQL 的 ${params.dataScope} 引用，必须留在服务端）。
 * 校验注解与实体 getter 一致（semesterId/courseId 必填）。</p>
 */
public class TpmCourseOfferingForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 开课ID（编辑时必传） */
    private Long offeringId;

    /** 学期ID */
    @NotNull(message = "学期ID不能为空")
    private Long semesterId;

    /** 课程ID */
    @NotNull(message = "课程ID不能为空")
    private Long courseId;

    /** 教师ID */
    private Long teacherId;

    /** 校区ID */
    private Long campusId;

    /** 教学班数 */
    private Integer classCount;

    /** 容量上限 */
    private Integer maxStudents;

    /** 开课状态（0待确认 1已确认 2已取消） */
    private String offeringStatus;

    /** 状态（0正常 1停用） */
    private String status;

    /** F2-2 弹性扩容开关（0关闭 1开启） */
    private String elasticEnabled;

    /** F2-2 弹性扩容上限人数 */
    private Integer elasticMax;

    /** F2-2 弹性扩容步长人数 */
    private Integer elasticStep;

    /** 备注 */
    private String remark;

    public Long getOfferingId() { return offeringId; }
    public void setOfferingId(Long offeringId) { this.offeringId = offeringId; }

    public Long getSemesterId() { return semesterId; }
    public void setSemesterId(Long semesterId) { this.semesterId = semesterId; }

    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }

    public Long getTeacherId() { return teacherId; }
    public void setTeacherId(Long teacherId) { this.teacherId = teacherId; }

    public Long getCampusId() { return campusId; }
    public void setCampusId(Long campusId) { this.campusId = campusId; }

    public Integer getClassCount() { return classCount; }
    public void setClassCount(Integer classCount) { this.classCount = classCount; }

    public Integer getMaxStudents() { return maxStudents; }
    public void setMaxStudents(Integer maxStudents) { this.maxStudents = maxStudents; }

    public String getOfferingStatus() { return offeringStatus; }
    public void setOfferingStatus(String offeringStatus) { this.offeringStatus = offeringStatus; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getElasticEnabled() { return elasticEnabled; }
    public void setElasticEnabled(String elasticEnabled) { this.elasticEnabled = elasticEnabled; }

    public Integer getElasticMax() { return elasticMax; }
    public void setElasticMax(Integer elasticMax) { this.elasticMax = elasticMax; }

    public Integer getElasticStep() { return elasticStep; }
    public void setElasticStep(Integer elasticStep) { this.elasticStep = elasticStep; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
