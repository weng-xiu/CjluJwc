package com.yu.dis.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 外部系统表单，只声明客户端可写字段。
 *
 * <p>审计列（createBy/createTime/updateBy/updateTime）来自 BaseEntity 并由服务端赋值，
 * params 是数据权限容器，searchValue 为查询辅助字段，三者均不出现在本表单。
 * insertDisExternalSystem/updateDisExternalSystem 写系统标识、接入地址、认证配置与联系人，
 * 故这些业务列全部保留（authConfig 为必填的对接凭证配置，非服务端派生字段）。</p>
 */
public class DisExternalSystemForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 系统ID（编辑时必传） */
    private Long systemId;

    /** 系统名称 */
    @NotBlank(message = "系统名称不能为空")
    @Size(min = 0, max = 100, message = "系统名称长度不能超过100个字符")
    private String systemName;

    /** 系统编码 */
    @NotBlank(message = "系统编码不能为空")
    @Size(min = 0, max = 50, message = "系统编码长度不能超过50个字符")
    private String systemCode;

    /** 系统类型 */
    @NotBlank(message = "系统类型不能为空")
    private String systemType;

    /** 基础URL */
    @Size(min = 0, max = 255, message = "基础URL长度不能超过255个字符")
    private String baseUrl;

    /** 认证方式 */
    private String authType;

    /** 认证配置 */
    private String authConfig;

    /** 系统描述 */
    @Size(min = 0, max = 500, message = "系统描述长度不能超过500个字符")
    private String description;

    /** 对接负责人 */
    @Size(min = 0, max = 50, message = "对接负责人长度不能超过50个字符")
    private String contactName;

    /** 联系电话 */
    @Size(min = 0, max = 20, message = "联系电话长度不能超过20个字符")
    private String contactPhone;

    /** 状态 */
    @Size(min = 0, max = 1, message = "状态长度不能超过1个字符")
    private String status;

    /** 备注 */
    private String remark;

    public Long getSystemId() { return systemId; }
    public void setSystemId(Long systemId) { this.systemId = systemId; }

    public String getSystemName() { return systemName; }
    public void setSystemName(String systemName) { this.systemName = systemName; }

    public String getSystemCode() { return systemCode; }
    public void setSystemCode(String systemCode) { this.systemCode = systemCode; }

    public String getSystemType() { return systemType; }
    public void setSystemType(String systemType) { this.systemType = systemType; }

    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }

    public String getAuthType() { return authType; }
    public void setAuthType(String authType) { this.authType = authType; }

    public String getAuthConfig() { return authConfig; }
    public void setAuthConfig(String authConfig) { this.authConfig = authConfig; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getContactName() { return contactName; }
    public void setContactName(String contactName) { this.contactName = contactName; }

    public String getContactPhone() { return contactPhone; }
    public void setContactPhone(String contactPhone) { this.contactPhone = contactPhone; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
