package com.yu.common.utils.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mockStatic;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import java.util.ArrayList;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import com.yu.common.core.page.PageDomain;
import com.yu.common.core.page.TableSupport;

/**
 * 分页工具测试：按请求参数启动分页并清理线程变量。
 */
class PageUtilsTest
{
    @Test
    @DisplayName("startPage：从 TableSupport 读取分页与排序列并写入 PageHelper 本地分页")
    void startPageAppliesRequestParams()
    {
        PageDomain domain = new PageDomain();
        domain.setPageNum(2);
        domain.setPageSize(10);
        domain.setOrderByColumn("createTime");
        domain.setIsAsc("desc");
        domain.setReasonable(true);
        try (MockedStatic<TableSupport> tableSupport = mockStatic(TableSupport.class))
        {
            tableSupport.when(TableSupport::buildPageRequest).thenReturn(domain);
            PageUtils.startPage();
        }
        Page<?> page = PageHelper.getLocalPage();
        assertEquals(2, page.getPageNum());
        assertEquals(10, page.getPageSize());
        assertEquals("create_time desc", page.getOrderBy());
        PageUtils.clearPage();
        assertNull(PageHelper.getLocalPage());
    }

    @Test
    @DisplayName("clearPage：无本地分页时调用也安全")
    void clearPageIsSafe()
    {
        PageHelper.clearPage();
        PageUtils.clearPage();
        assertNull(PageHelper.getLocalPage());
        assertEquals(0, new ArrayList<>().size());
    }
}
