package com.yu.common.core.redis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.SetOperations;
import org.springframework.data.redis.core.ValueOperations;

/**
 * Redis 缓存工具测试：对象读写/过期/删除、Set 增删与空计数归一。
 */
@SuppressWarnings({ "rawtypes", "unchecked" })
class RedisCacheTest
{
    private RedisTemplate redisTemplate;
    private ValueOperations valueOperations;
    private SetOperations setOperations;
    private RedisCache cache;

    @BeforeEach
    void setUp()
    {
        redisTemplate = mock(RedisTemplate.class);
        valueOperations = mock(ValueOperations.class);
        setOperations = mock(SetOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(redisTemplate.opsForSet()).thenReturn(setOperations);
        cache = new RedisCache();
        cache.redisTemplate = redisTemplate;
    }

    @Test
    @DisplayName("对象缓存：普通写入/带超时写入/读取，过期与存在性查询透传")
    void objectCacheOperations()
    {
        cache.setCacheObject("k1", "v1");
        verify(valueOperations).set("k1", "v1");

        cache.setCacheObject("k2", "v2", 30, TimeUnit.SECONDS);
        verify(valueOperations).set("k2", "v2", 30, TimeUnit.SECONDS);

        when(valueOperations.get("k2")).thenReturn("v2");
        assertEquals("v2", cache.getCacheObject("k2"));

        when(redisTemplate.expire("k1", 60L, TimeUnit.SECONDS)).thenReturn(true);
        assertTrue(cache.expire("k1", 60L));
        when(redisTemplate.expire("k2", 5L, TimeUnit.MINUTES)).thenReturn(false);
        assertFalse(cache.expire("k2", 5L, TimeUnit.MINUTES));

        when(redisTemplate.getExpire("k1")).thenReturn(120L);
        assertEquals(120L, cache.getExpire("k1"));

        when(redisTemplate.hasKey("k1")).thenReturn(true);
        assertTrue(cache.hasKey("k1"));
    }

    @Test
    @DisplayName("删除：单键透传结果，集合删除按影响行数是否大于0转换布尔")
    void deleteOperations()
    {
        when(redisTemplate.delete("k1")).thenReturn(true);
        assertTrue(cache.deleteObject("k1"));

        when(redisTemplate.delete(anyCollection())).thenReturn(2L);
        assertTrue(cache.deleteObject(List.of("k1", "k2")));

        when(redisTemplate.delete(anyCollection())).thenReturn(0L);
        assertFalse(cache.deleteObject(List.of("k1", "k2")));
    }

    @Test
    @DisplayName("Set 操作：读取成员、新增/移除数量为空时归一为0")
    void setOperationsAndNullCounts()
    {
        when(setOperations.members("online")).thenReturn(Set.of("a", "b"));
        assertEquals(2, cache.getCacheSet("online").size());

        when(setOperations.add(eq("online"), any(Object[].class))).thenReturn(3L);
        assertEquals(3L, cache.setAdd("online", "a", "b", "c"));

        when(setOperations.add(eq("online"), any(Object[].class))).thenReturn(null);
        assertEquals(0L, cache.setAdd("online", "a"));

        when(setOperations.remove(eq("online"), any(Object[].class))).thenReturn(2L);
        assertEquals(2L, cache.setRemove("online", "a", "b"));

        when(setOperations.remove(eq("online"), any(Object[].class))).thenReturn(null);
        assertEquals(0L, cache.setRemove("online", "a"));
    }

    @Test
    @DisplayName("keys：按模式透传给 RedisTemplate")
    void keysDelegates()
    {
        when(redisTemplate.keys("user:*")).thenReturn(Set.of("user:1", "user:2"));
        assertEquals(2, cache.keys("user:*").size());
    }
}
