package com.yu.common.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.alibaba.fastjson2.JSON;

/**
 * JSON 敏感属性排除过滤器测试：链式登记排除项并在序列化时真正剔除。
 */
class PropertyPreExcludeFilterTest
{
    @Test
    @DisplayName("addExcludes 链式返回自身，序列化时剔除登记属性")
    void excludesRegisteredProperties()
    {
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("userName", "alice");
        source.put("password", "secret");
        source.put("token", "t-1");

        PropertyPreExcludeFilter filter = new PropertyPreExcludeFilter();
        assertSame(filter, filter.addExcludes("password", "token"));

        String json = JSON.toJSONString(source, filter);
        assertEquals("{\"userName\":\"alice\"}", json);
        assertFalse(json.contains("secret"));
        assertTrue(json.contains("alice"));
    }

    @Test
    @DisplayName("不登记任何排除项时序列化结果保持完整")
    void emptyExcludesKeepsAllProperties()
    {
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("a", 1);
        source.put("b", 2);

        String json = JSON.toJSONString(source, new PropertyPreExcludeFilter());

        assertEquals("{\"a\":1,\"b\":2}", json);
    }
}
