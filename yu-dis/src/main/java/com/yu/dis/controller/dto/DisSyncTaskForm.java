package com.yu.dis.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 数据同步任务表单，只声明客户端可写字段。
 *
 * <p>执行留痕列（lastExecuteTime/nextExecuteTime/executeCount/failCount/lastWatermark）
 * 由调度与执行链路（executeSyncTask/rePushTask/SyncTaskScheduler）自行改写，
 * 其中 lastWatermark 是增量同步水位（只有成功执行才推进），客户端可写即等于可篡改增量口径；
 * createBy/updateBy 等审计列与 params 来自 BaseEntity。以上字段刻意不出现在本表单。</p>
 */
public class DisSyncTaskForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 任务ID（编辑时必传） */
    private Long taskId;

    /** 任务名称 */
    @NotBlank(message = "任务名称不能为空")
    @Size(min = 0, max = 100, message = "任务名称长度不能超过100个字符")
    private String taskName;

    /** 任务编码 */
    @Size(min = 0, max = 50, message = "任务编码长度不能超过50个字符")
    private String taskCode;

    /** 外部系统ID */
    @NotNull(message = "外部系统ID不能为空")
    private Long systemId;

    /** 接口ID */
    @NotNull(message = "接口ID不能为空")
    private Long interfaceId;

    /** Cron表达式 */
    @Size(min = 0, max = 100, message = "Cron表达式长度不能超过100个字符")
    private String cronExpression;

    /** D2：同步模式（0全量 1增量） */
    private String syncMode;

    /** 状态 */
    @Size(min = 0, max = 1, message = "状态长度不能超过1个字符")
    private String status;

    /** 备注 */
    private String remark;

    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }

    public String getTaskName() { return taskName; }
    public void setTaskName(String taskName) { this.taskName = taskName; }

    public String getTaskCode() { return taskCode; }
    public void setTaskCode(String taskCode) { this.taskCode = taskCode; }

    public Long getSystemId() { return systemId; }
    public void setSystemId(Long systemId) { this.systemId = systemId; }

    public Long getInterfaceId() { return interfaceId; }
    public void setInterfaceId(Long interfaceId) { this.interfaceId = interfaceId; }

    public String getCronExpression() { return cronExpression; }
    public void setCronExpression(String cronExpression) { this.cronExpression = cronExpression; }

    public String getSyncMode() { return syncMode; }
    public void setSyncMode(String syncMode) { this.syncMode = syncMode; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
