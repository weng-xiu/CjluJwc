package com.yu.web.controller.monitor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.common.core.domain.response.AjaxResult;

/**
 * 缓存监控补充测试：Redis 信息/命令统计汇总，按名称清理与全量清理。
 */
@SuppressWarnings({ "rawtypes", "unchecked" })
class CacheControllerExtraTest
{
    private RedisTemplate redisTemplate;
    private CacheController controller;

    @BeforeEach
    void setUp()
    {
        redisTemplate = mock(RedisTemplate.class);
        controller = new CacheController();
        ReflectionTestUtils.setField(controller, "redisTemplate", redisTemplate);
    }

    @Test
    @DisplayName("getInfo：汇总 redis 信息、DBSize 与命令统计饼图数据")
    void getInfoBuildsInfoAndCommandStats() throws Exception
    {
        Properties info = new Properties();
        info.setProperty("redis_version", "7.0");
        Properties commandStats = new Properties();
        commandStats.setProperty("cmdstat_get", "calls=3,usec=10,usec_per_call=3.33");
        when(redisTemplate.execute(any(RedisCallback.class))).thenReturn(info, commandStats, 5L);

        AjaxResult result = controller.getInfo();

        assertTrue(result.isSuccess());
        Map<?, ?> data = (Map<?, ?>) result.get(AjaxResult.DATA_TAG);
        assertEquals(info, data.get("info"));
        assertEquals(5L, data.get("dbSize"));
        List<Map<String, String>> pie = (List<Map<String, String>>) data.get("commandStats");
        assertEquals(1, pie.size());
        assertEquals("get", pie.get(0).get("name"));
        assertEquals("3", pie.get(0).get("value"));
    }

    @Test
    @DisplayName("clearCacheName/clearCacheAll：按前缀或全量 key 删除并返回成功")
    void clearByPrefixAndAll()
    {
        Set<String> keys = Set.of("sys_config:1", "sys_config:2");
        when(redisTemplate.keys("sys_config*")).thenReturn(keys);
        when(redisTemplate.keys("*")).thenReturn(Set.of("a", "b"));

        AjaxResult clearName = controller.clearCacheName("sys_config");
        assertTrue(clearName.isSuccess());
        verify(redisTemplate).delete((Collection) keys);

        AjaxResult clearAll = controller.clearCacheAll();
        assertTrue(clearAll.isSuccess());
        verify(redisTemplate).delete((Collection) Set.of("a", "b"));
    }
}
