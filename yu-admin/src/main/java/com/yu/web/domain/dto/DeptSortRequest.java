package com.yu.web.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 部门树同级排序请求：ID 与排序值均以逗号串提交，两个数组长度必须一致。
 */
public class DeptSortRequest
{
    @NotBlank(message = "部门ID与排序值不能为空")
    @Size(max = 4000, message = "部门排序参数过长")
    private String deptIds;

    @NotBlank(message = "部门ID与排序值不能为空")
    @Size(max = 4000, message = "部门排序参数过长")
    private String orderNums;

    public String getDeptIds()
    {
        return deptIds;
    }

    public void setDeptIds(String deptIds)
    {
        this.deptIds = deptIds;
    }

    public String getOrderNums()
    {
        return orderNums;
    }

    public void setOrderNums(String orderNums)
    {
        this.orderNums = orderNums;
    }
}
