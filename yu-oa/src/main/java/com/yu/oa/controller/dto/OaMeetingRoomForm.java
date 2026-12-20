package com.yu.oa.controller.dto;

import java.io.Serializable;

/**
 * 会议室表单，只声明客户端可写字段。
 *
 * <p>会议室本体（名称、位置、容量、设备、管理员、启停状态、备注）全部保留：
 * insert/update 只补审计时间，没有服务端派生字段。审计列与 params 来自 BaseEntity，不在本表单。</p>
 */
public class OaMeetingRoomForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 会议室ID（编辑时必传） */
    private Long roomId;

    /** 会议室名称 */
    private String roomName;

    /** 会议室位置 */
    private String roomLocation;

    /** 容纳人数 */
    private Integer capacity;

    /** 设备配置 */
    private String equipment;

    /** 管理员用户ID */
    private Long adminId;

    /** 管理员姓名 */
    private String adminName;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getRoomId() { return roomId; }
    public void setRoomId(Long roomId) { this.roomId = roomId; }

    public String getRoomName() { return roomName; }
    public void setRoomName(String roomName) { this.roomName = roomName; }

    public String getRoomLocation() { return roomLocation; }
    public void setRoomLocation(String roomLocation) { this.roomLocation = roomLocation; }

    public Integer getCapacity() { return capacity; }
    public void setCapacity(Integer capacity) { this.capacity = capacity; }

    public String getEquipment() { return equipment; }
    public void setEquipment(String equipment) { this.equipment = equipment; }

    public Long getAdminId() { return adminId; }
    public void setAdminId(Long adminId) { this.adminId = adminId; }

    public String getAdminName() { return adminName; }
    public void setAdminName(String adminName) { this.adminName = adminName; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
