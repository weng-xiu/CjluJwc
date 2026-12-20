package com.yu.dis.controller.dto;

import java.io.Serializable;

/**
 * 数据同步字段映射表单，只声明客户端可写字段。
 *
 * <p>审计列（createBy/createTime/updateBy/updateTime）来自 BaseEntity 并由服务端赋值，
 * params 是数据权限容器，searchValue 为查询辅助字段，三者均不出现在本表单。
 * insertDisFieldMapping/updateDisFieldMapping 写映射关系本身，故映射业务列全部保留。</p>
 */
public class DisFieldMappingForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 映射ID（编辑时必传） */
    private Long mappingId;

    /** 接口ID（关联 dis_interface_config） */
    private Long interfaceId;

    /** 目标业务表名 */
    private String targetTable;

    /** 源字段名（响应JSON对象中的键，支持 a.b.c 嵌套路径） */
    private String sourceField;

    /** 目标列名 */
    private String targetColumn;

    /** 是否主键/唯一键（0否 1是），用于 upsert 判定 */
    private String keyFlag;

    /** 排序 */
    private Integer sortOrder;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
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
