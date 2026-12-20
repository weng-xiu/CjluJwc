package com.yu.portal.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 门户栏目表单，只声明客户端可写字段。
 *
 * <p>PortalColumnMapper 的 insert/update 写 columnName/columnCode/parentId/columnType/icon/
 * sortOrder/isVisible/externalUrl/remark 与审计列，表单只声明这些业务字段；
 * columnId 为编辑主键，createBy/createTime/updateBy/updateTime/params/searchValue
 * 来自 BaseEntity，由服务端审计与数据权限填充。校验注解与实体 getter 一致
 * （columnName/columnCode 必填且有长度上限）。</p>
 */
public class PortalColumnForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 栏目ID（编辑时必传） */
    private Long columnId;

    /** 栏目名称 */
    @NotBlank(message = "栏目名称不能为空")
    @Size(min = 0, max = 100, message = "栏目名称长度不能超过100个字符")
    private String columnName;

    /** 栏目编码 */
    @NotBlank(message = "栏目编码不能为空")
    @Size(min = 0, max = 50, message = "栏目编码长度不能超过50个字符")
    private String columnCode;

    /** 父栏目ID */
    private Long parentId;

    /** 栏目类型(1列表 2单页 3链接) */
    private String columnType;

    /** 图标 */
    private String icon;

    /** 显示排序 */
    private Integer sortOrder;

    /** 是否显示(0否 1是) */
    private String isVisible;

    /** 外部链接(type=3时使用) */
    @Size(min = 0, max = 500, message = "外部链接长度不能超过500个字符")
    private String externalUrl;

    /** 备注 */
    private String remark;

    public Long getColumnId() { return columnId; }
    public void setColumnId(Long columnId) { this.columnId = columnId; }

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getColumnCode() { return columnCode; }
    public void setColumnCode(String columnCode) { this.columnCode = columnCode; }

    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }

    public String getColumnType() { return columnType; }
    public void setColumnType(String columnType) { this.columnType = columnType; }

    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public String getIsVisible() { return isVisible; }
    public void setIsVisible(String isVisible) { this.isVisible = isVisible; }

    public String getExternalUrl() { return externalUrl; }
    public void setExternalUrl(String externalUrl) { this.externalUrl = externalUrl; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
