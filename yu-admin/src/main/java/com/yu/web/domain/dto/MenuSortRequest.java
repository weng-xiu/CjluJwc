package com.yu.web.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 菜单树同级排序请求：ID 与排序值均以逗号串提交，两个数组长度必须一致。
 */
public class MenuSortRequest
{
    @NotBlank(message = "菜单ID与排序值不能为空")
    @Size(max = 4000, message = "菜单排序参数过长")
    private String menuIds;

    @NotBlank(message = "菜单ID与排序值不能为空")
    @Size(max = 4000, message = "菜单排序参数过长")
    private String orderNums;

    public String getMenuIds()
    {
        return menuIds;
    }

    public void setMenuIds(String menuIds)
    {
        this.menuIds = menuIds;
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
