package com.yu.framework.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Redis FastJson2 序列化器测试（G5 覆盖率爬坡 · V6.34 · yu-framework）。
 *
 * <p>锁定序列化契约：null 序列化为空字节数组、空字节反序列化为 null、正常对象可往返；
 * WriteClassName 会写 @type，反序列化必须过 autoType 白名单（本仓白名单为 com.yu 前缀），
 * 因此用同包测试内部类做往返，避免把「白名单失效」误判为「序列化器坏了」。</p>
 *
 * @author G5
 */
class FastJson2JsonRedisSerializerTest
{
    @Test
    @DisplayName("null 序列化为空字节数组")
    void serializesNullToEmptyBytes()
    {
        FastJson2JsonRedisSerializer<String> serializer = new FastJson2JsonRedisSerializer<>(String.class);

        assertEquals(0, serializer.serialize(null).length);
    }

    @Test
    @DisplayName("null 或空字节反序列化为 null")
    void deserializesNullAndEmptyToNull()
    {
        FastJson2JsonRedisSerializer<String> serializer = new FastJson2JsonRedisSerializer<>(String.class);

        assertNull(serializer.deserialize(null));
        assertNull(serializer.deserialize(new byte[0]));
    }

    @Test
    @DisplayName("字符串可往返且使用 UTF-8 编码")
    void roundTripsString()
    {
        FastJson2JsonRedisSerializer<String> serializer = new FastJson2JsonRedisSerializer<>(String.class);

        byte[] bytes = serializer.serialize("长江大学");

        assertEquals("\"长江大学\"", new String(bytes, StandardCharsets.UTF_8));
        assertEquals("长江大学", serializer.deserialize(bytes));
    }

    @Test
    @DisplayName("白名单内的对象带 @type 往返，字段不丢失")
    void roundTripsWhitelistedObject()
    {
        FastJson2JsonRedisSerializer<Payload> serializer = new FastJson2JsonRedisSerializer<>(Payload.class);
        Payload payload = new Payload();
        payload.setId(1001L);
        payload.setName("选课容量");

        String json = new String(serializer.serialize(payload), StandardCharsets.UTF_8);
        Payload restored = serializer.deserialize(json.getBytes(StandardCharsets.UTF_8));

        assertEquals(true, json.contains("@type"));
        assertEquals(1001L, restored.getId());
        assertEquals("选课容量", restored.getName());
    }

    @Test
    @DisplayName("非 JSON 字节抛出解析异常而不是静默返回 null")
    void rejectsMalformedBytes()
    {
        FastJson2JsonRedisSerializer<String> serializer = new FastJson2JsonRedisSerializer<>(String.class);

        assertThrows(RuntimeException.class, () -> serializer.deserialize("{not-json".getBytes(StandardCharsets.UTF_8)));
    }

    /** 白名单内的往返载体 */
    public static class Payload
    {
        private Long id;

        private String name;

        public Long getId()
        {
            return id;
        }

        public void setId(Long id)
        {
            this.id = id;
        }

        public String getName()
        {
            return name;
        }

        public void setName(String name)
        {
            this.name = name;
        }
    }
}
