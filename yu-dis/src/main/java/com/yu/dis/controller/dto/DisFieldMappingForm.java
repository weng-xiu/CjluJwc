package com.yu.dis.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 数据同步字段映射表单，只声明客户端可写字段。
 *
 * <p>审计列（createBy/createTime/updateBy/updateTime）来自 BaseEntity 并由服务端赋值，
 * params 是数据权限容器，searchValue 为查询辅助字段，三者均不出现在本表单。
 * insertDisFieldMapping/updateDisFieldMapping 写映射关系本身，故映射业务列全部保留。</p>
 *
 * <p>必填项与库表一致（interface_id / target_table / source_field / target_column 均 NOT NULL），
 * 长度上限取列宽：target_table 64、source_field 128、target_column 64、remark 500。
 * 缺项以前会直落库由 SQL 报错，现在在入参层就被 400 拦住。</p>
 */
public class DisFieldMappingForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 映射ID（编辑时必传） */
    private Long mappingId;

    /** 接口ID（关联 dis_interface_config） */
    @NotNull(message = "接口ID不能为空")
    private Long interfaceId;

    /** 目标业务表名 */
    @NotBlank(message = "目标业务表名不能为空")
    @Size(max = 64, message = "目标业务表名长度不能超过64个字符")
    private String targetTable;

    /** 源字段名（响应JSON对象中的键，支持 a.b.c 嵌套路径） */
    @NotBlank(message = "源字段名不能为空")
    @Size(max = 128, message = "源字段名长度不能超过128个字符")
    private String sourceField;

    /** 目标列名 */
    @NotBlank(message = "目标列名不能为空")
    @Size(max = 64, message = "目标列名长度不能超过64个字符")
    private String targetColumn;

    /** 是否主键/唯一键（0否 1是），用于 upsert 判定 */
    @Size(max = 1, message = "主键标记长度不能超过1个字符")
    private String keyFlag;

    /** 排序 */
    private Integer sortOrder;

    /** 状态（0正常 1停用） */
    @Size(max = 1, message = "状态长度不能超过1个字符")
    private String status;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过500个字符")
    private String remark;

    public Long getMappingId() { return mappingId; }
    public void setMappingId(Long mappingId) { this.mappingId = mappingId; }

    public Long getInterfaceId() { return interfaceId; }
    public void setInterfaceId(Long interfaceId) { this.interfaceId = interfaceId; }

    public String getTargetTable() { return targetTable; }
    public void setTargetTable(String targetTable) { this.targetTable = targetTable; }

    public String getSourceField() { return sourceField; }
    public void setSourceField(String sourceField) { this.sourceField = sourceField; }

    public String getTargetColumn() { return targetColumn; }
    public void setTargetColumn(String targetColumn) { this.targetColumn = targetColumn; }

    public String getKeyFlag() { return keyFlag; }
    public void setKeyFlag(String keyFlag) { this.keyFlag = keyFlag; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
