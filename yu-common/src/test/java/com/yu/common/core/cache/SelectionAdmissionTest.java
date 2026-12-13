package com.yu.common.core.cache;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;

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
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * 选课入口削峰组件测试（G5 覆盖率爬坡 · V6.34 · yu-framework）。
 *
 * <p>锁定降级契约：无轮次上下文不设闸门；脚本返回 {@code [allowed, seq]} 按位解析；
 * 返回体异常（非 List / 长度不足）与 Redis 抛错都必须<b>放行</b>（削峰不可成为选课单点），
 * 且键按轮次隔离、参数取自配置（rate/burst/now/ttl）。RedisTemplate 全 Mock，不连 Redis。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SelectionAdmissionTest
{
    @Mock
    private RedisTemplate<Object, Object> redisTemplate;

    @InjectMocks
    private SelectionAdmission selectionAdmission;

    @BeforeEach
    void setUp()
    {
        ReflectionTestUtils.setField(selectionAdmission, "ratePerSecond", 100L);
        ReflectionTestUtils.setField(selectionAdmission, "burst", 200L);
    }

    @Test
    @DisplayName("无轮次上下文直接放行且不访问 Redis")
    @SuppressWarnings("unchecked")
    void admitsWithoutRoundContext()
    {
        SelectionAdmission.Admission admission = selectionAdmission.tryAdmit(null);

        assertTrue(admission.isAllowed());
        assertEquals(0L, admission.getQueueNumber());
        verify(redisTemplate, never()).execute(any(RedisScript.class), anyList(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("脚本放行时返回排队号")
    @SuppressWarnings("unchecked")
    void admitsWhenTokenAvailable()
    {
        when(redisTemplate.execute(any(RedisScript.class), anyList(), any(), any(), any(), any()))
                .thenReturn(Arrays.asList(1L, 5L));

        SelectionAdmission.Admission admission = selectionAdmission.tryAdmit(7L);

        assertTrue(admission.isAllowed());
        assertEquals(5L, admission.getQueueNumber());
        // 键按轮次隔离，参数来自配置
        verify(redisTemplate).execute(any(RedisScript.class),
                eq(Arrays.asList("sel:admit:bucket:7", "sel:admit:seq:7")),
                eq("100"), eq("200"), anyString(), eq("60000"));
    }

    @Test
    @DisplayName("脚本拒绝时返回 allowed=false 与排队号")
    @SuppressWarnings("unchecked")
    void rejectsWhenBucketEmpty()
    {
        when(redisTemplate.execute(any(RedisScript.class), anyList(), any(), any(), any(), any()))
                .thenReturn(Arrays.asList(0L, 9L));

        SelectionAdmission.Admission admission = selectionAdmission.tryAdmit(7L);

        assertFalse(admission.isAllowed());
        assertEquals(9L, admission.getQueueNumber());
    }

    @Test
    @DisplayName("返回体不是 List 时降级放行")
    @SuppressWarnings("unchecked")
    void degradesWhenResultIsNotList()
    {
        when(redisTemplate.execute(any(RedisScript.class), anyList(), any(), any(), any(), any()))
                .thenReturn("unexpected");

        SelectionAdmission.Admission admission = selectionAdmission.tryAdmit(7L);

        assertTrue(admission.isAllowed());
        assertEquals(0L, admission.getQueueNumber());
    }

    @Test
    @DisplayName("返回体长度不足时降级放行")
    @SuppressWarnings("unchecked")
    void degradesWhenResultTooShort()
    {
        when(redisTemplate.execute(any(RedisScript.class), anyList(), any(), any(), any(), any()))
                .thenReturn(Collections.singletonList(1L));

        SelectionAdmission.Admission admission = selectionAdmission.tryAdmit(7L);

        assertTrue(admission.isAllowed());
        assertEquals(0L, admission.getQueueNumber());
    }

    @Test
    @DisplayName("Redis 抛错时降级放行，不阻塞选课")
    @SuppressWarnings("unchecked")
    void degradesWhenRedisFails()
    {
        when(redisTemplate.execute(any(RedisScript.class), anyList(), any(), any(), any(), any()))
                .thenThrow(new IllegalStateException("redis down"));

        SelectionAdmission.Admission admission = selectionAdmission.tryAdmit(7L);

        assertTrue(admission.isAllowed());
        assertEquals(0L, admission.getQueueNumber());
    }

    @Test
    @DisplayName("放行结果对象按构造参数暴露")
    void exposesAdmissionValue()
    {
        SelectionAdmission.Admission admission = new SelectionAdmission.Admission(true, 42L);

        assertTrue(admission.isAllowed());
        assertEquals(42L, admission.getQueueNumber());
    }
}
