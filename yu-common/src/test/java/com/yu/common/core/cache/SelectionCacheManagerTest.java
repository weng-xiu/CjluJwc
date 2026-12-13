package com.yu.common.core.cache;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

/**
 * 选课缓存管理器测试（G5 覆盖率爬坡 · V6.34 · yu-framework）。
 *
 * <p>锁定缓存键与 TTL 契约：轮次信息 {@code sel:round:<id>} 5 分钟、学生已选 {@code sel:student:<sid>:<rid>} 30 秒；
 * 学生已选读取只认 List（历史脏值返回 null 交给调用方回源），清理走 delete 精确键。
 * 容量组已在 T-3 整组下线，本测试不覆盖任何 capacity 语义。RedisTemplate 全 Mock，不连 Redis。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SelectionCacheManagerTest
{
    @Mock
    private RedisTemplate<Object, Object> redisTemplate;

    @Mock
    private ValueOperations<Object, Object> valueOperations;

    @InjectMocks
    private SelectionCacheManager selectionCacheManager;

    @BeforeEach
    void setUp()
    {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    @DisplayName("读取轮次信息走 sel:round 键")
    void readsRoundInfo()
    {
        when(valueOperations.get("sel:round:9")).thenReturn("round-info");

        assertEquals("round-info", selectionCacheManager.getRoundInfo(9L));
    }

    @Test
    @DisplayName("缓存轮次信息 TTL 为 5 分钟")
    void cachesRoundInfoWithFiveMinuteTtl()
    {
        selectionCacheManager.setRoundInfo(9L, "round-info");

        verify(valueOperations).set("sel:round:9", "round-info", 5L, TimeUnit.MINUTES);
    }

    @Test
    @DisplayName("学生已选为空时返回 null")
    void returnsNullWhenStudentSelectionMissing()
    {
        when(valueOperations.get("sel:student:3:9")).thenReturn(null);

        assertNull(selectionCacheManager.getStudentSelections(3L, 9L));
    }

    @Test
    @DisplayName("学生已选为 List 时原样返回")
    void returnsStudentSelectionList()
    {
        List<Long> offeringIds = Arrays.asList(1001L, 1002L);
        when(valueOperations.get("sel:student:3:9")).thenReturn(offeringIds);

        assertSame(offeringIds, selectionCacheManager.getStudentSelections(3L, 9L));
    }

    @Test
    @DisplayName("学生已选为脏值（非 List）时返回 null")
    void returnsNullWhenStudentSelectionNotList()
    {
        when(valueOperations.get("sel:student:3:9")).thenReturn("dirty");

        assertNull(selectionCacheManager.getStudentSelections(3L, 9L));
    }

    @Test
    @DisplayName("缓存学生已选 TTL 为 30 秒")
    void cachesStudentSelectionWithThirtySecondTtl()
    {
        List<Long> offeringIds = Arrays.asList(1001L);

        selectionCacheManager.setStudentSelections(3L, 9L, offeringIds);

        verify(valueOperations).set("sel:student:3:9", offeringIds, 30L, TimeUnit.SECONDS);
    }

    @Test
    @DisplayName("清理学生缓存与轮次缓存各删各的键")
    void clearsStudentAndRoundKeys()
    {
        selectionCacheManager.clearStudentCache(3L, 9L);
        selectionCacheManager.clearRoundCache(9L);

        verify(redisTemplate).delete("sel:student:3:9");
        verify(redisTemplate).delete("sel:round:9");
    }
}
