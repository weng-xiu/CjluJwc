package com.yu.common.core.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.beans.PropertyEditor;
import java.util.Arrays;
import java.util.Date;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.springframework.web.bind.WebDataBinder;

import com.github.pagehelper.PageHelper;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.core.page.PageDomain;
import com.yu.common.core.page.TableDataInfo;
import com.yu.common.core.page.TableSupport;
import com.yu.common.constant.HttpStatus;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.common.utils.web.PageUtils;

/**
 * Web 层通用基类测试：日期绑定、分页排序、响应封装与登录用户取值。
 */
class BaseControllerTest
{
    private final BaseController controller = new BaseController();

    @Test
    @DisplayName("initBinder：注册 Date 编辑器并按 DateUtils 解析字符串")
    void initBinderRegistersDateEditor()
    {
        WebDataBinder binder = mock(WebDataBinder.class);
        controller.initBinder(binder);

        ArgumentCaptor<PropertyEditor> captor = ArgumentCaptor.forClass(PropertyEditor.class);
        verify(binder).registerCustomEditor(org.mockito.ArgumentMatchers.eq(Date.class), captor.capture());
        PropertyEditor editor = captor.getValue();
        editor.setAsText("2020-01-02");
        assertInstanceOf(Date.class, editor.getValue());
        assertNotNull(editor.getAsText());
    }

    @Test
    @DisplayName("startPage/clearPage：委托 PageUtils")
    void startAndClearPageDelegate()
    {
        try (MockedStatic<PageUtils> pageUtils = mockStatic(PageUtils.class))
        {
            controller.startPage();
            controller.clearPage();
            pageUtils.verify(PageUtils::startPage);
            pageUtils.verify(PageUtils::clearPage);
        }
    }

    @Test
    @DisplayName("startOrderBy：有排序列时经 SQL 校验后写入分页排序，无排序列不写入")
    void startOrderByAppliesValidatedOrder()
    {
        PageHelper.clearPage();
        PageDomain domain = new PageDomain();
        domain.setOrderByColumn("name");
        domain.setIsAsc("asc");
        try (MockedStatic<TableSupport> tableSupport = mockStatic(TableSupport.class))
        {
            tableSupport.when(TableSupport::buildPageRequest).thenReturn(domain);
            controller.startOrderBy();
            assertNotNull(PageHelper.getLocalPage());
            assertEquals("name asc", PageHelper.getLocalPage().getOrderBy());
        }

        PageHelper.clearPage();
        PageDomain emptyOrder = new PageDomain();
        try (MockedStatic<TableSupport> tableSupport = mockStatic(TableSupport.class))
        {
            tableSupport.when(TableSupport::buildPageRequest).thenReturn(emptyOrder);
            controller.startOrderBy();
            org.junit.jupiter.api.Assertions.assertNull(PageHelper.getLocalPage());
        }
    }

    @Test
    @DisplayName("getDataTable：填充成功码、消息、行数据与总数")
    void getDataTableFillsResponse()
    {
        TableDataInfo data = controller.getDataTable(Arrays.asList("a", "b"));

        assertEquals(HttpStatus.SUCCESS, data.getCode());
        assertEquals("查询成功", data.getMsg());
        assertEquals(2, data.getTotal());
        assertEquals(2, data.getRows().size());
    }

    @Test
    @DisplayName("success/error/warn/toAjax：按结果映射到统一响应体")
    void responseHelpers()
    {
        assertTrue(controller.success().isSuccess());
        assertEquals(HttpStatus.SUCCESS, controller.success("m").get(AjaxResult.CODE_TAG));
        assertEquals("m", controller.success("m").get(AjaxResult.MSG_TAG));
        assertEquals("d", controller.success((Object) "d").get(AjaxResult.DATA_TAG));
        assertTrue(controller.error().isError());
        assertEquals("e", controller.error("e").get(AjaxResult.MSG_TAG));
        assertEquals(HttpStatus.WARN, controller.warn("w").get(AjaxResult.CODE_TAG));
        assertTrue(controller.toAjax(1).isSuccess());
        assertTrue(controller.toAjax(0).isError());
        assertTrue(controller.toAjax(true).isSuccess());
        assertTrue(controller.toAjax(false).isError());
        assertEquals("redirect:/home", controller.redirect("/home"));
    }

    @Test
    @DisplayName("getLoginUser/getUserId/getDeptId/getUsername：委托 SecurityUtils 上下文")
    void loginUserDelegation()
    {
        LoginUser loginUser = mock(LoginUser.class);
        when(loginUser.getUserId()).thenReturn(7L);
        when(loginUser.getDeptId()).thenReturn(8L);
        when(loginUser.getUsername()).thenReturn("alice");
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getLoginUser).thenReturn(loginUser);
            assertEquals(loginUser, controller.getLoginUser());
            assertEquals(7L, controller.getUserId());
            assertEquals(8L, controller.getDeptId());
            assertEquals("alice", controller.getUsername());
        }
    }
}
