package com.yu.brm.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 教室类型表单，只声明客户端可写字段。
 *
 * <p>刻意排除：createBy/createTime/updateBy/updateTime/params/searchValue 来自 BaseEntity，
 * 由服务端审计与数据权限填充，params 是数据权限容器，可写即等于可篡改查询条件。</p>
 */
public class BrmClassroomTypeForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 类型ID（编辑时必传） */
    private Long typeId;

    /** 类型名称 */
    @NotBlank(message = "类型名称不能为空")
    @Size(min = 0, max = 50, message = "类型名称长度不能超过50个字符")
    private String typeName;

    /** 类型描述 */
    @Size(min = 0, max = 255, message = "类型描述长度不能超过255个字符")
    private String typeDesc;

    /** 状态 */
    private String status;

    /** 备注 */
    private String remark;

    public Long getTypeId() { return typeId; }
    public void setTypeId(Long typeId) { this.typeId = typeId; }

    public String getTypeName() { return typeName; }
    public void setTypeName(String typeName) { this.typeName = typeName; }

    public String getTypeDesc() { return typeDesc; }
    public void setTypeDesc(String typeDesc) { this.typeDesc = typeDesc; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
