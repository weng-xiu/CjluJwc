package com.yu.portal.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.system.facade.SystemCollaborationFacade;

/**
 * 门户 AI 数值与配置读取工具测试（V8.36 · yu-portal）。
 *
 * <p>锁定空输入、非法数值、空配置三类边界：批量索引跳过无主键行、数值解析失败回退 null、
 * 配置缺省与非法值回退默认值，以及四舍五入/尾零裁剪与信号视图结构。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PortalAiValueUtilsTest
{
    @Mock
    private SystemCollaborationFacade configService;

    private static Map<String, Object> map(Object... kv)
    {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2)
        {
            m.put(String.valueOf(kv[i]), kv[i + 1]);
        }
        return m;
    }

    @Test
    @DisplayName("mapById：null 列表返回空表，无主键的行被跳过")
    void mapByIdSkipsRowsWithoutKey()
    {
        assertTrue(PortalAiValueUtils.mapById(null, "courseId").isEmpty());

        List<Map<String, Object>> rows = Arrays.asList(
                map("courseId", 1L, "name", "A"),
                map("name", "无主键"),
                map("courseId", "3", "name", "C"));

        Map<Long, Map<String, Object>> byId = PortalAiValueUtils.mapById(rows, "courseId");

        assertEquals(2, byId.size());
        assertEquals("A", byId.get(1L).get("name"));
        assertEquals("C", byId.get(3L).get("name"), "字符串主键也要能归一为 Long");
    }

    @Test
    @DisplayName("num：null 映射、null 值与非法文本都返回 null，数字与数字串正常归一")
    void numHandlesNullAndIllegalValues()
    {
        assertNull(PortalAiValueUtils.num(null, "x"));
        assertNull(PortalAiValueUtils.num(map("x", null), "x"));
        assertNull(PortalAiValueUtils.num(map("x", "not-a-number"), "x"));

        assertEquals(1.5d, PortalAiValueUtils.num(map("x", 1.5d), "x"));
        assertEquals(2d, PortalAiValueUtils.num(map("x", " 2 "), "x"));
        assertEquals(3d, PortalAiValueUtils.num(map("x", 3), "x"));
    }

    @Test
    @DisplayName("str：null 映射或 null 值返回 null，其余转字符串")
    void strHandlesNull()
    {
        assertNull(PortalAiValueUtils.str(null, "x"));
        assertNull(PortalAiValueUtils.str(map("x", null), "x"));
        assertEquals("v", PortalAiValueUtils.str(map("x", "v"), "x"));
        assertEquals("9", PortalAiValueUtils.str(map("x", 9), "x"));
    }

    @Test
    @DisplayName("整数/浮点配置：空值与非法值回退默认值，合法值去空格后解析")
    void configParsingFallsBackToDefault()
    {
        when(configService.selectConfigByKey("k.empty")).thenReturn("");
        when(configService.selectConfigByKey("k.illegal")).thenReturn("abc");
        when(configService.selectConfigByKey("k.ok")).thenReturn(" 12 ");

        assertEquals(8, PortalAiValueUtils.intConfig(configService, "k.empty", 8));
        assertEquals(8, PortalAiValueUtils.intConfig(configService, "k.illegal", 8));
        assertEquals(12, PortalAiValueUtils.intConfig(configService, "k.ok", 8));
        assertEquals(8, PortalAiValueUtils.parseConfig(null, 8));

        assertEquals(30d, PortalAiValueUtils.doubleConfig(configService, "k.empty", 30d));
        assertEquals(30d, PortalAiValueUtils.doubleConfig(configService, "k.illegal", 30d));
        assertEquals(12d, PortalAiValueUtils.doubleConfig(configService, "k.ok", 30d));
    }

    @Test
    @DisplayName("clamp/dbl/longOf/integerOf/round/trim：边界换算与小数尾零裁剪")
    void numericHelpers()
    {
        assertEquals(0d, PortalAiValueUtils.clamp(-1d));
        assertEquals(1d, PortalAiValueUtils.clamp(2d));
        assertEquals(0.5d, PortalAiValueUtils.clamp(0.5d));

        assertEquals(0d, PortalAiValueUtils.dbl(null));
        assertEquals(2.5d, PortalAiValueUtils.dbl(2.5d));

        assertNull(PortalAiValueUtils.longOf(null));
        assertEquals(9L, PortalAiValueUtils.longOf(9.8d));
        assertNull(PortalAiValueUtils.integerOf(null));
        assertEquals(9, PortalAiValueUtils.integerOf(9.8d));

        assertEquals(1.3d, PortalAiValueUtils.round1(1.25d));
        assertEquals(1.23d, PortalAiValueUtils.round2(1.234d));
        assertEquals("5", PortalAiValueUtils.trim(5d));
        assertEquals("1.23", PortalAiValueUtils.trim(1.234d));
    }

    @Test
    @DisplayName("dim/signal：视图字段齐备，信号值放大为百分制")
    void viewBuilders()
    {
        Map<String, Object> dim = PortalAiValueUtils.dim("PLAN", "方案", 0.8d, "说明");
        assertEquals("PLAN", dim.get("code"));
        assertEquals("方案", dim.get("name"));
        assertEquals(0.8d, ((Number) dim.get("value")).doubleValue());
        assertEquals("说明", dim.get("text"));

        Map<String, Object> signal = PortalAiValueUtils.signal("CAPACITY", "容量余量", 0.812d, 0.15d, "已选 10 人");
        assertEquals("CAPACITY", signal.get("code"));
        assertEquals(81.2d, ((Number) signal.get("value")).doubleValue());
        assertEquals(0.15d, ((Number) signal.get("weight")).doubleValue());
        assertEquals("已选 10 人", signal.get("detail"));
    }
}
