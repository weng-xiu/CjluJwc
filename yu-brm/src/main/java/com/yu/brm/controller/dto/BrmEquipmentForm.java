package com.yu.brm.controller.dto;

import java.io.Serializable;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 多媒体设备表单，只声明客户端可写字段。
 *
 * <p>刻意排除：createBy/createTime/updateBy/updateTime/params/searchValue 来自 BaseEntity，
 * 由服务端审计与数据权限填充，params 是数据权限容器，可写即等于可篡改查询条件。
 * purchaseDate 的 @JsonFormat 与实体保持一致 —— 全局 date-format 是
 * yyyy-MM-dd HH:mm:ss，缺了它前端提交的 yyyy-MM-dd 无法反序列化。</p>
 */
public class BrmEquipmentForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 设备ID（编辑时必传） */
    private Long equipId;

    /** 设备名称 */
    @NotBlank(message = "设备名称不能为空")
    @Size(min = 0, max = 100, message = "设备名称长度不能超过100个字符")
    private String equipName;

    /** 所属教室ID */
    @NotNull(message = "所属教室不能为空")
    private Long classroomId;

    /** 设备类型 */
    @NotBlank(message = "设备类型不能为空")
    @Size(min = 0, max = 50, message = "设备类型长度不能超过50个字符")
    private String equipType;

    /** 设备型号 */
    private String model;

    /** 购置日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date purchaseDate;

    /** 状态 */
    private String status;

    /** 备注 */
    private String remark;

    public Long getEquipId() { return equipId; }
    public void setEquipId(Long equipId) { this.equipId = equipId; }

    public String getEquipName() { return equipName; }
    public void setEquipName(String equipName) { this.equipName = equipName; }

    public Long getClassroomId() { return classroomId; }
    public void setClassroomId(Long classroomId) { this.classroomId = classroomId; }

    public String getEquipType() { return equipType; }
    public void setEquipType(String equipType) { this.equipType = equipType; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public Date getPurchaseDate() { return purchaseDate; }
    public void setPurchaseDate(Date purchaseDate) { this.purchaseDate = purchaseDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
