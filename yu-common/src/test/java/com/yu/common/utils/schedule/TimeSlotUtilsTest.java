package com.yu.common.utils.schedule;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 排课时间段冲突判定契约测试：星期、节次、周次三层必须同时交叉才算冲突。
 */
class TimeSlotUtilsTest
{
    @Test
    @DisplayName("同一星期、节次与周次都交叉时判定冲突")
    void conflictWhenAllDimensionsOverlap()
    {
        assertTrue(TimeSlotUtils.hasTimeConflict(1, 1, 4, 1, 16, 1, 3, 6, 8, 16));
        assertTrue(TimeSlotUtils.hasTimeConflict(7, 5, 6, 10, 12, 7, 5, 6, 10, 12), "完全相同的边界时段冲突");
    }

    @Test
    @DisplayName("星期不同、节次不交叉或周次不交叉，任一维度分离即不冲突")
    void noConflictWhenAnyDimensionSeparates()
    {
        assertFalse(TimeSlotUtils.hasTimeConflict(1, 1, 4, 1, 16, 2, 1, 4, 1, 16), "星期不同");
        assertFalse(TimeSlotUtils.hasTimeConflict(3, 1, 2, 1, 16, 3, 3, 4, 1, 16), "节次不交叉");
        assertFalse(TimeSlotUtils.hasTimeConflict(3, 1, 4, 1, 8, 3, 1, 4, 10, 16), "周次不交叉");
    }

    @Test
    @DisplayName("节次交叉：端点相接算交叉，完全分离不算")
    void periodsOverlapBoundaries()
    {
        assertTrue(TimeSlotUtils.hasPeriodsOverlap(1, 2, 2, 3), "端点相接算同一节课");
        assertTrue(TimeSlotUtils.hasPeriodsOverlap(4, 6, 1, 5));
        assertFalse(TimeSlotUtils.hasPeriodsOverlap(1, 2, 3, 4));
        assertFalse(TimeSlotUtils.hasPeriodsOverlap(5, 6, 1, 4));
    }

    @Test
    @DisplayName("周次交叉：端点相接算交叉，完全分离不算")
    void weeksOverlapBoundaries()
    {
        assertTrue(TimeSlotUtils.hasWeeksOverlap(1, 8, 8, 16), "端点周相接算交叉");
        assertTrue(TimeSlotUtils.hasWeeksOverlap(10, 12, 1, 11));
        assertFalse(TimeSlotUtils.hasWeeksOverlap(1, 8, 9, 16));
        assertFalse(TimeSlotUtils.hasWeeksOverlap(12, 16, 1, 11));
    }
}
