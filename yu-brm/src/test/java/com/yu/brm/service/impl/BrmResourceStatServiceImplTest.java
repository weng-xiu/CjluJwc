package com.yu.brm.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.brm.mapper.BrmResourceStatMapper;

/**
 * 资源利用分析服务测试（G5 覆盖率爬坡 · V6.25 · yu-brm）。
 *
 * <p>该服务是只读聚合层，三个 {@code @Value} 调参字段用 {@link ReflectionTestUtils} 注入，
 * 不启 Spring 容器。锁定真实计算规则：教室利用率 = 周节次 /(每天节次 × 工作日) 的百分比口径、
 * overview 的设备状态分桶与教师活跃口径、各查询返回 null 时的空列表兜底。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BrmResourceStatServiceImplTest
{
    @Mock
    private BrmResourceStatMapper brmResourceStatMapper;

    @InjectMocks
    private BrmResourceStatServiceImpl resourceStatService;

    @BeforeEach
    void setUp()
    {
        // 与生产默认值一致：每天 8 节、每周 5 工作日、维保阈值 180 天
        ReflectionTestUtils.setField(resourceStatService, "periodsPerDay", 8);
        ReflectionTestUtils.setField(resourceStatService, "workingDays", 5);
        ReflectionTestUtils.setField(resourceStatService, "maintenanceDueDays", 180);
    }

    private Map<String, Object> roomRow(long weeklySessions)
    {
        Map<String, Object> m = new HashMap<>();
        m.put("weeklySessions", weeklySessions);
        return m;
    }

    @Test
    @DisplayName("教室利用率：null 入参回退空列表；有数据时按 周节次/(8*5) 算百分比并回填 utilizationRate")
    void classroomUtilization_computesRateAndGuardsNull()
    {
        when(brmResourceStatMapper.classroomUtilization(eq(1L), any())).thenReturn(null);
        assertTrue(resourceStatService.classroomUtilization(1L, null).isEmpty());

        List<Map<String, Object>> rows = new ArrayList<>(Arrays.asList(
                roomRow(20L), roomRow(0L)));
        when(brmResourceStatMapper.classroomUtilization(eq(1L), eq(2L))).thenReturn(rows);

        List<Map<String, Object>> result = resourceStatService.classroomUtilization(1L, 2L);
        // 20 / 40 * 100 = 50.0
        assertEquals(50.0, (Double) result.get(0).get("utilizationRate"), 0.001);
        assertEquals(0.0, (Double) result.get(1).get("utilizationRate"), 0.001);
    }

    @Test
    @DisplayName("教师工作量与维保到期：null 回退空列表，正常列表原样透传")
    void teacherWorkloadAndMaintenanceDue_guardNull()
    {
        when(brmResourceStatMapper.teacherWorkload(1L)).thenReturn(null);
        when(brmResourceStatMapper.maintenanceDueList(180)).thenReturn(null);
        assertTrue(resourceStatService.teacherWorkload(1L).isEmpty());
        assertTrue(resourceStatService.maintenanceDue().isEmpty());

        Map<String, Object> t = new HashMap<>();
        t.put("weeklySessions", 12L);
        when(brmResourceStatMapper.teacherWorkload(1L)).thenReturn(Collections.singletonList(t));
        assertEquals(1, resourceStatService.teacherWorkload(1L).size());
        verify(brmResourceStatMapper).maintenanceDueList(180);
    }

    @Test
    @DisplayName("overview：聚合教室总数/在用/闲置/平均利用率，设备按 status 0/1 分桶，教师活跃与人均节次")
    void overview_aggregatesAllDimensions()
    {
        // 两间教室：一间 20 节（在用）、一间 0 节（闲置），平均利用率 = 20/(2*8*5)*100 = 25.0
        when(brmResourceStatMapper.classroomUtilization(eq(1L), any()))
                .thenReturn(new ArrayList<>(Arrays.asList(roomRow(20L), roomRow(0L))));
        // 设备：正常 3 台、停用 2 台
        Map<String, Object> normal = new HashMap<>();
        normal.put("status", "0");
        normal.put("cnt", 3L);
        Map<String, Object> disabled = new HashMap<>();
        disabled.put("status", "1");
        disabled.put("cnt", 2L);
        when(brmResourceStatMapper.equipmentStatusSummary())
                .thenReturn(Arrays.asList(normal, disabled));
        // 维保到期 1 条
        when(brmResourceStatMapper.maintenanceDueList(anyInt()))
                .thenReturn(Collections.singletonList(new HashMap<>()));
        // 教师：两人，一人 12 节活跃、一人 0 节，人均 = 12/1 = 12.0
        Map<String, Object> active = new HashMap<>();
        active.put("weeklySessions", 12L);
        Map<String, Object> idle = new HashMap<>();
        idle.put("weeklySessions", 0L);
        when(brmResourceStatMapper.teacherWorkload(1L))
                .thenReturn(new ArrayList<>(Arrays.asList(active, idle)));

        Map<String, Object> result = resourceStatService.overview(1L);

        @SuppressWarnings("unchecked")
        Map<String, Object> classroom = (Map<String, Object>) result.get("classroom");
        assertEquals(2, classroom.get("total"));
        assertEquals(1, classroom.get("used"));
        assertEquals(1, classroom.get("idle"));
        assertEquals(25.0, (Double) classroom.get("avgUtilizationRate"), 0.001);

        @SuppressWarnings("unchecked")
        Map<String, Object> equipment = (Map<String, Object>) result.get("equipment");
        assertEquals(5, equipment.get("total"));
        assertEquals(3, equipment.get("normal"));
        assertEquals(2, equipment.get("disabled"));
        assertEquals(1, equipment.get("dueCount"));

        @SuppressWarnings("unchecked")
        Map<String, Object> teacher = (Map<String, Object>) result.get("teacher");
        assertEquals(2, teacher.get("total"));
        assertEquals(1, teacher.get("active"));
        assertEquals(12.0, (Double) teacher.get("avgWeeklySessions"), 0.001);
    }

    @Test
    @DisplayName("overview：所有聚合查询为 null/空时不报错，各维度归零")
    void overview_allEmpty_returnsZeros()
    {
        when(brmResourceStatMapper.classroomUtilization(any(), any()))
                .thenReturn(new ArrayList<>());
        when(brmResourceStatMapper.equipmentStatusSummary()).thenReturn(null);
        when(brmResourceStatMapper.maintenanceDueList(anyInt()))
                .thenReturn(new ArrayList<>());
        when(brmResourceStatMapper.teacherWorkload(any())).thenReturn(new ArrayList<>());

        Map<String, Object> result = resourceStatService.overview(1L);

        @SuppressWarnings("unchecked")
        Map<String, Object> classroom = (Map<String, Object>) result.get("classroom");
        assertEquals(0, classroom.get("total"));
        assertEquals(0.0, (Double) classroom.get("avgUtilizationRate"), 0.001);
        @SuppressWarnings("unchecked")
        Map<String, Object> equipment = (Map<String, Object>) result.get("equipment");
        assertEquals(0, equipment.get("total"));
        assertEquals(0, equipment.get("dueCount"));
        @SuppressWarnings("unchecked")
        Map<String, Object> teacher = (Map<String, Object>) result.get("teacher");
        assertEquals(0, teacher.get("total"));
        assertEquals(0.0, (Double) teacher.get("avgWeeklySessions"), 0.001);
    }
}
