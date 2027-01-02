package com.yu.web.domain.dto;

import java.io.Serializable;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 数据分类分级台账新增/修改表单，只声明客户端可写字段。
 *
 * <p>取代原先直接绑定 {@code SysDataClass} 实体：审计四列与 searchValue/params 不再是入参入口，
 * createBy/updateBy 仍由服务端按登录态回填。校验规则与实体上的注解一致（长度上限取库表列宽 64），
 * 报文形状不变。</p>
 */
public class SysDataClassForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 台账主键 */
    private Long classId;

    /** 业务表名 */
    @NotBlank(message = "表名不能为空")
    @Size(min = 0, max = 64, message = "表名不能超过64个字符")
    private String tableName;

    /** 表中文名 */
    @Size(min = 0, max = 200, message = "表中文名不能超过200个字符")
    private String tableComment;

    /** 字段名 */
    @NotBlank(message = "字段名不能为空")
    @Size(min = 0, max = 64, message = "字段名不能超过64个字符")
    private String columnName;

    /** 字段中文名 */
    @Size(min = 0, max = 200, message = "字段中文名不能超过200个字符")
    private String columnComment;

    /** 数据类别（字典 sys_data_category） */
    @NotBlank(message = "数据类别不能为空")
    private String dataCategory;

    /** 安全等级（字典 sys_data_security_level） */
    @NotBlank(message = "安全等级不能为空")
    private String securityLevel;

    /** 保护措施（字典 sys_data_protection） */
    private String protectionMeasure;

    /** 是否个人信息（Y是 N否） */
    private String isPersonalInfo;

    /** 状态（0正常 1停用登记） */
    private String status;

    /** 备注 */
    @Size(min = 0, max = 500, message = "备注长度不能超过500个字符")
    private String remark;

    public Long getClassId() { return classId; }
    public void setClassId(Long classId) { this.classId = classId; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getTableComment() { return tableComment; }
    public void setTableComment(String tableComment) { this.tableComment = tableComment; }

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getColumnComment() { return columnComment; }
    public void setColumnComment(String columnComment) { this.columnComment = columnComment; }

    public String getDataCategory() { return dataCategory; }
    public void setDataCategory(String dataCategory) { this.dataCategory = dataCategory; }

    public String getSecurityLevel() { return securityLevel; }
    public void setSecurityLevel(String securityLevel) { this.securityLevel = securityLevel; }

    public String getProtectionMeasure() { return protectionMeasure; }
    public void setProtectionMeasure(String protectionMeasure) { this.protectionMeasure = protectionMeasure; }

    public String getIsPersonalInfo() { return isPersonalInfo; }
    public void setIsPersonalInfo(String isPersonalInfo) { this.isPersonalInfo = isPersonalInfo; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
