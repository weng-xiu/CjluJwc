package com.yu.common.core.page;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 分页参数对象测试：排序列拼接、升降序归一与合理化默认值。
 */
class PageDomainTest
{
    @Test
    @DisplayName("getOrderBy：空排序列返回空串，否则转下划线并拼接方向")
    void buildsOrderBy()
    {
        PageDomain domain = new PageDomain();
        assertEquals("", domain.getOrderBy());
        domain.setOrderByColumn("");
        assertEquals("", domain.getOrderBy());

        domain.setOrderByColumn("createTime");
        assertEquals("create_time asc", domain.getOrderBy());
    }

    @Test
    @DisplayName("setIsAsc：兼容 ascending/descending，空值保持原方向")
    void normalizesIsAsc()
    {
        PageDomain domain = new PageDomain();
        domain.setOrderByColumn("userName");
        domain.setIsAsc("descending");
        assertEquals("user_name desc", domain.getOrderBy());

        domain.setIsAsc("ascending");
        assertEquals("user_name asc", domain.getOrderBy());

        domain.setIsAsc("desc");
        assertEquals("user_name desc", domain.getOrderBy());

        domain.setIsAsc("");
        assertEquals("desc", domain.getIsAsc());
        domain.setIsAsc(null);
        assertEquals("desc", domain.getIsAsc());
    }

    @Test
    @DisplayName("getReasonable：null 时默认 true；普通字段读写生效")
    void reasonableDefaultsAndBasicProperties()
    {
        PageDomain domain = new PageDomain();
        assertTrue(domain.getReasonable());
        domain.setReasonable(null);
        assertTrue(domain.getReasonable());
        domain.setReasonable(false);
        assertFalse(domain.getReasonable());

        domain.setPageNum(2);
        domain.setPageSize(20);
        assertEquals(2, domain.getPageNum());
        assertEquals(20, domain.getPageSize());
        assertEquals("createTime", newOrderDomain("createTime").getOrderByColumn());
    }

    private PageDomain newOrderDomain(String column)
    {
        PageDomain d = new PageDomain();
        d.setOrderByColumn(column);
        return d;
    }
}
