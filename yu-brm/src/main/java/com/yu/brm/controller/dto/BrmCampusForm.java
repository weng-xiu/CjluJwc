package com.yu.brm.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 校区表单，只声明客户端可写字段。
 *
 * <p>刻意排除：createBy/createTime/updateBy/updateTime/params/searchValue 来自 BaseEntity，
 * 由服务端审计与数据权限填充，params 是数据权限容器，可写即等于可篡改查询条件。</p>
 */
public class BrmCampusForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 校区ID（编辑时必传） */
    private Long campusId;

    /** 校区名称 */
    @NotBlank(message = "校区名称不能为空")
    @Size(min = 0, max = 100, message = "校区名称长度不能超过100个字符")
    private String campusName;

    /** 校区地址 */
    @Size(min = 0, max = 255, message = "校区地址长度不能超过255个字符")
    private String campusAddress;

    /** 显示顺序 */
    private Integer orderNum;

    /** 状态 */
    private String status;

    /** 备注 */
    private String remark;

    public Long getCampusId() { return campusId; }
    public void setCampusId(Long campusId) { this.campusId = campusId; }

    public String getCampusName() { return campusName; }
    public void setCampusName(String campusName) { this.campusName = campusName; }

    public String getCampusAddress() { return campusAddress; }
    public void setCampusAddress(String campusAddress) { this.campusAddress = campusAddress; }

    public Integer getOrderNum() { return orderNum; }
    public void setOrderNum(Integer orderNum) { this.orderNum = orderNum; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
