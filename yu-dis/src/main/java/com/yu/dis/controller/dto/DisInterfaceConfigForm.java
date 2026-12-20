package com.yu.dis.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 接口配置表单，只声明客户端可写字段。
 *
 * <p>审计列（createBy/createTime/updateBy/updateTime）来自 BaseEntity 并由服务端赋值，
 * params 是数据权限容器，searchValue 为查询辅助字段，三者均不出现在本表单。
 * insertDisInterfaceConfig/updateDisInterfaceConfig 写接口元数据与请求/响应模板，
 * 故这些业务列全部保留。</p>
 */
public class DisInterfaceConfigForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 接口ID（编辑时必传） */
    private Long interfaceId;

    /** 所属系统ID */
    @NotNull(message = "所属系统ID不能为空")
    private Long systemId;

    /** 接口名称 */
    @NotBlank(message = "接口名称不能为空")
    @Size(min = 0, max = 100, message = "接口名称长度不能超过100个字符")
    private String interfaceName;

    /** 接口编码 */
    @Size(min = 0, max = 50, message = "接口编码长度不能超过50个字符")
    private String interfaceCode;

    /** 请求方式 */
    @NotBlank(message = "请求方式不能为空")
    @Size(min = 0, max = 10, message = "请求方式长度不能超过10个字符")
    private String requestMethod;

    /** 请求路径 */
    @Size(min = 0, max = 255, message = "请求路径长度不能超过255个字符")
    private String requestPath;

    /** 请求模板 */
    private String requestTemplate;

    /** 响应模板 */
    private String responseTemplate;

    /** 超时时间（秒） */
    private Integer timeoutSeconds;

    /** 重试次数 */
    private Integer retryCount;

    /** 接口描述 */
    @Size(min = 0, max = 500, message = "接口描述长度不能超过500个字符")
    private String description;

    /** 状态 */
    @Size(min = 0, max = 1, message = "状态长度不能超过1个字符")
    private String status;

    /** 备注 */
    private String remark;

    public Long getInterfaceId() { return interfaceId; }
    public void setInterfaceId(Long interfaceId) { this.interfaceId = interfaceId; }

    public Long getSystemId() { return systemId; }
    public void setSystemId(Long systemId) { this.systemId = systemId; }

    public String getInterfaceName() { return interfaceName; }
    public void setInterfaceName(String interfaceName) { this.interfaceName = interfaceName; }

    public String getInterfaceCode() { return interfaceCode; }
    public void setInterfaceCode(String interfaceCode) { this.interfaceCode = interfaceCode; }

    public String getRequestMethod() { return requestMethod; }
    public void setRequestMethod(String requestMethod) { this.requestMethod = requestMethod; }

    public String getRequestPath() { return requestPath; }
    public void setRequestPath(String requestPath) { this.requestPath = requestPath; }

    public String getRequestTemplate() { return requestTemplate; }
    public void setRequestTemplate(String requestTemplate) { this.requestTemplate = requestTemplate; }

    public String getResponseTemplate() { return responseTemplate; }
    public void setResponseTemplate(String responseTemplate) { this.responseTemplate = responseTemplate; }

    public Integer getTimeoutSeconds() { return timeoutSeconds; }
    public void setTimeoutSeconds(Integer timeoutSeconds) { this.timeoutSeconds = timeoutSeconds; }

    public Integer getRetryCount() { return retryCount; }
    public void setRetryCount(Integer retryCount) { this.retryCount = retryCount; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
