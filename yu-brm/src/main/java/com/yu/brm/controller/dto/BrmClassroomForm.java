package com.yu.brm.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 教室表单，只声明客户端可写字段。
 *
 * <p>刻意排除：buildingName/typeName 为 selectBrmClassroomList 联查装配的展示字段，
 * 插入/更新语句不写；createBy/createTime/updateBy/updateTime/params/searchValue 来自 BaseEntity，
 * 由服务端审计与数据权限填充，params 是数据权限容器，可写即等于可篡改查询条件。</p>
 */
public class BrmClassroomForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 教室ID（编辑时必传） */
    private Long classroomId;

    /** 教室名称 */
    @NotBlank(message = "教室名称不能为空")
    @Size(min = 0, max = 100, message = "教室名称长度不能超过100个字符")
    private String classroomName;

    /** 所属教学楼ID */
    @NotNull(message = "所属教学楼不能为空")
    private Long buildingId;

    /** 教室类型ID */
    @NotNull(message = "教室类型不能为空")
    private Long typeId;

    /** 容纳人数 */
    private Integer capacity;

    /** 状态 */
    private String status;

    /** 备注 */
    private String remark;

    public Long getClassroomId() { return classroomId; }
    public void setClassroomId(Long classroomId) { this.classroomId = classroomId; }

    public String getClassroomName() { return classroomName; }
    public void setClassroomName(String classroomName) { this.classroomName = classroomName; }

    public Long getBuildingId() { return buildingId; }
    public void setBuildingId(Long buildingId) { this.buildingId = buildingId; }

    public Long getTypeId() { return typeId; }
    public void setTypeId(Long typeId) { this.typeId = typeId; }

    public Integer getCapacity() { return capacity; }
    public void setCapacity(Integer capacity) { this.capacity = capacity; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
