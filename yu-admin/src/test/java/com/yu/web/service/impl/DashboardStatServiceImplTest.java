package com.yu.web.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.web.mapper.DashboardStatMapper;
import com.yu.web.service.CurrentSemesterCacheService;

/**
 * 教务驾驶舱服务单元测试（G5 覆盖率爬坡 · V6.44 · yu-admin）。
 *
 * <p>驾驶舱是「脏数据容忍度」要求最高的一处：任何一条预警等级码或选课结果码
 * 是 null / 非数字 / 越界，都必须回落成「未知」「其他」，不能让整块大屏 500。
 * 另外钉住学期来源——当前学期一律走 A3 缓存服务，且缓存未命中时以 null 学期
 * 查询核心指标（不能自己造一个 semesterId 去查）。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DashboardStatServiceImplTest
{
    @Mock
    private DashboardStatMapper dashboardStatMapper;

    @Mock
    private CurrentSemesterCacheService currentSemesterCacheService;

    @InjectMocks
    private DashboardStatServiceImpl service;

    @Test
    @DisplayName("总览：学期取自缓存并透传 semesterId，分布项编码翻译成中文")
    void overviewWithSemester()
    {
        when(currentSemesterCacheService.getCurrentSemester())
                .thenReturn(map("semesterId", 7L, "semesterName", "2026-2027-1"));
        when(dashboardStatMapper.selectCoreCounts(7L)).thenReturn(map("studentCount", 1000L));
        when(dashboardStatMapper.selectWarningLevelDistribution()).thenReturn(new ArrayList<>(Arrays.asList(
                map("level", 0, "total", 5L),
                map("level", 1, "total", 3L),
                map("level", 2, "total", 1L),
                map("level", 9, "total", 2L),
                map("level", "x", "total", 1L))));
        when(dashboardStatMapper.selectCoursePassTop(7L, 10)).thenReturn(new ArrayList<>(List.of(map("name", "高数"))));
        when(dashboardStatMapper.selectEnrollResultDistribution(7L)).thenReturn(new ArrayList<>(Arrays.asList(
                map("resultStatus", 1, "total", 10L),
                map("resultStatus", 2, "total", 2L),
                map("resultStatus", 3, "total", 1L),
                map("resultStatus", 0, "total", 4L),
                map("resultStatus", 8, "total", 1L),
                map("resultStatus", "y", "total", 1L))));
        when(dashboardStatMapper.selectGraduationStat()).thenReturn(map("graduateRate", 0.93d));

        Map<String, Object> overview = service.selectOverview();

        assertEquals(6, overview.size());
        assertEquals("2026-2027-1", ((Map<?, ?>) overview.get("semester")).get("semesterName"));
        verify(dashboardStatMapper).selectCoreCounts(7L);
        assertEquals(0.93d, ((Map<?, ?>) overview.get("graduationStat")).get("graduateRate"));

        List<?> warningDist = (List<?>) overview.get("warningDistribution");
        assertEquals(5, warningDist.size());
        assertEquals("一般", ((Map<?, ?>) warningDist.get(0)).get("name"));
        assertEquals("严重", ((Map<?, ?>) warningDist.get(1)).get("name"));
        assertEquals("高危", ((Map<?, ?>) warningDist.get(2)).get("name"));
        assertEquals("未知", ((Map<?, ?>) warningDist.get(3)).get("name"), "越界等级码回落未知");
        assertEquals("未知", ((Map<?, ?>) warningDist.get(4)).get("name"), "非数字等级码回落未知");
        assertEquals(5L, ((Map<?, ?>) warningDist.get(0)).get("value"));

        List<?> enrollDist = (List<?>) overview.get("enrollDistribution");
        assertEquals(6, enrollDist.size());
        assertEquals("已选", ((Map<?, ?>) enrollDist.get(0)).get("name"));
        assertEquals("落选", ((Map<?, ?>) enrollDist.get(1)).get("name"));
        assertEquals("退选", ((Map<?, ?>) enrollDist.get(2)).get("name"));
        assertEquals("其他", ((Map<?, ?>) enrollDist.get(3)).get("name"));
        assertEquals("其他", ((Map<?, ?>) enrollDist.get(4)).get("name"), "越界结果码回落其他");
        assertEquals("其他", ((Map<?, ?>) enrollDist.get(5)).get("name"), "非数字结果码回落其他");
    }

    @Test
    @DisplayName("总览：缓存未命中与分布查询返回 null 时按空集合渲染，学期值为 null")
    void overviewWithoutSemesterAndNullDistributions()
    {
        when(currentSemesterCacheService.getCurrentSemester()).thenReturn(null);
        when(dashboardStatMapper.selectCoreCounts(null)).thenReturn(map("studentCount", 0L));
        when(dashboardStatMapper.selectWarningLevelDistribution()).thenReturn(null);
        when(dashboardStatMapper.selectEnrollResultDistribution(null)).thenReturn(null);
        Map<String, Object> overview = service.selectOverview();

        assertNull(overview.get("semester"));
        assertTrue(((List<?>) overview.get("warningDistribution")).isEmpty());
        assertTrue(((List<?>) overview.get("enrollDistribution")).isEmpty());
        verify(dashboardStatMapper).selectCoreCounts(null);
        assertFalse(overview.containsKey("missing"));
    }

    @Test
    @DisplayName("总览：学期对象存在但 semesterId 缺失时不解析出学期号")
    void overviewWithSemesterWithoutId()
    {
        when(currentSemesterCacheService.getCurrentSemester()).thenReturn(map("semesterName", "2026-2027-1"));
        when(dashboardStatMapper.selectWarningLevelDistribution()).thenReturn(new ArrayList<>(List.of(map("level", -1))));
        when(dashboardStatMapper.selectEnrollResultDistribution(null)).thenReturn(new ArrayList<>(List.of(map("resultStatus", -1))));

        Map<String, Object> overview = service.selectOverview();

        verify(dashboardStatMapper).selectCoreCounts(null);
        assertEquals("未知", ((Map<?, ?>) ((List<?>) overview.get("warningDistribution")).get(0)).get("name"));
        assertEquals("其他", ((Map<?, ?>) ((List<?>) overview.get("enrollDistribution")).get(0)).get("name"));
    }

    private static Map<String, Object> map(Object... kv)
    {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2)
        {
            m.put(String.valueOf(kv[i]), kv[i + 1]);
        }
        return m;
    }
}
