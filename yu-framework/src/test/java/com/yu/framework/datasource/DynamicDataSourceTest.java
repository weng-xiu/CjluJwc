package com.yu.framework.datasource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;

import java.util.HashMap;
import java.util.Map;

import javax.sql.DataSource;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.yu.common.enums.DataSourceType;

/**
 * 动态数据源路由键测试（G5 覆盖率爬坡 · V8.15 · yu-framework）。
 *
 * <p>路由键决定本次连接落到主库/从库/批处理库，取错会读写错库。锁定：线程变量为空时路由键为空（走默认库），
 * 设置后立即取到该数据源名，与 {@link DynamicDataSourceContextHolder} 语义一致。</p>
 *
 * @author G5
 */
class DynamicDataSourceTest
{
    @AfterEach
    void clearThreadLocal()
    {
        DynamicDataSourceContextHolder.clearDataSourceType();
    }

    @Test
    @DisplayName("路由键直接取自线程变量：默认空、设置后生效")
    void determineCurrentLookupKeyFollowsThreadLocal()
    {
        Map<Object, Object> targets = new HashMap<>();
        DynamicDataSource dataSource = new DynamicDataSource(mock(DataSource.class), targets);

        assertNull(dataSource.determineCurrentLookupKey(), "未设置数据源时应走默认库");

        DynamicDataSourceContextHolder.setDataSourceType(DataSourceType.SLAVE.name());
        assertEquals("SLAVE", dataSource.determineCurrentLookupKey());
    }
}
