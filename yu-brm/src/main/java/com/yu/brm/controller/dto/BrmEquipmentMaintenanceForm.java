package com.yu.brm.controller.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 设备维护记录表单，只声明客户端可写字段。
 *
 * <p>刻意排除：createBy/createTime/updateBy/updateTime/params/searchValue 来自 BaseEntity，
 * 由服务端审计与数据权限填充，params 是数据权限容器，可写即等于可篡改查询条件。
 * repairDate 的 @JsonFormat 与实体保持一致 —— 全局 date-format 是
 * yyyy-MM-dd HH:mm:ss，缺了它前端提交的 yyyy-MM-dd 无法反序列化。</p>
 */
public class BrmEquipmentMaintenanceForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 维护ID（编辑时必传） */
    private Long maintenanceId;

    /** 设备ID */
    @NotNull(message = "设备ID不能为空")
    private Long equipId;

    /** 故障描述 */
    @NotBlank(message = "故障描述不能为空")
    @Size(min = 0, max = 500, message = "故障描述长度不能超过500个字符")
    private String faultDesc;

    /** 维修日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date repairDate;

    /** 维修人 */
    private String repairBy;

    /** 维修费用 */
    private BigDecimal repairCost;

    /** 维修结果 */
    private String result;

    /** 状态 */
    private String status;

    /** 备注 */
    private String remark;

    public Long getMaintenanceId() { return maintenanceId; }
    public void setMaintenanceId(Long maintenanceId) { this.maintenanceId = maintenanceId; }

    public Long getEquipId() { return equipId; }
    public void setEquipId(Long equipId) { this.equipId = equipId; }

    public String getFaultDesc() { return faultDesc; }
    public void setFaultDesc(String faultDesc) { this.faultDesc = faultDesc; }

    public Date getRepairDate() { return repairDate; }
    public void setRepairDate(Date repairDate) { this.repairDate = repairDate; }

    public String getRepairBy() { return repairBy; }
    public void setRepairBy(String repairBy) { this.repairBy = repairBy; }

    public BigDecimal getRepairCost() { return repairCost; }
    public void setRepairCost(BigDecimal repairCost) { this.repairCost = repairCost; }

    public String getResult() { return result; }
    public void setResult(String result) { this.result = result; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
