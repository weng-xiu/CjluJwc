package com.yu.brm.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 教学楼表单，只声明客户端可写字段。
 *
 * <p>刻意排除：campusName 为 selectBrmBuildingList 联查装配的展示字段，插入/更新语句不写；
 * createBy/createTime/updateBy/updateTime/params/searchValue 来自 BaseEntity，
 * 由服务端审计与数据权限填充，params 是数据权限容器，可写即等于可篡改查询条件。</p>
 */
public class BrmBuildingForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 教学楼ID（编辑时必传） */
    private Long buildingId;

    /** 教学楼名称 */
    @NotBlank(message = "教学楼名称不能为空")
    @Size(min = 0, max = 100, message = "教学楼名称长度不能超过100个字符")
    private String buildingName;

    /** 教学楼编码 */
    @NotBlank(message = "教学楼编码不能为空")
    @Size(min = 0, max = 50, message = "教学楼编码长度不能超过50个字符")
    private String buildingCode;

    /** 所属校区ID */
    @NotNull(message = "所属校区不能为空")
    private Long campusId;

    /** 楼层数 */
    private Integer floorCount;

    /** 状态 */
    private String status;

    /** 备注 */
    private String remark;

    public Long getBuildingId() { return buildingId; }
    public void setBuildingId(Long buildingId) { this.buildingId = buildingId; }

    public String getBuildingName() { return buildingName; }
    public void setBuildingName(String buildingName) { this.buildingName = buildingName; }

    public String getBuildingCode() { return buildingCode; }
    public void setBuildingCode(String buildingCode) { this.buildingCode = buildingCode; }

    public Long getCampusId() { return campusId; }
    public void setCampusId(Long campusId) { this.campusId = campusId; }

    public Integer getFloorCount() { return floorCount; }
    public void setFloorCount(Integer floorCount) { this.floorCount = floorCount; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
