package com.yu.brm.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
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

import com.yu.brm.domain.BrmClassroomBorrow;
import com.yu.brm.mapper.BrmBorrowConflictMapper;
import com.yu.brm.mapper.BrmClassroomBorrowMapper;

/**
 * 教室借用服务测试（G5 覆盖率爬坡 · V6.25 · yu-brm）。
 *
 * <p>锁定真实业务规则：新增借用默认「待院系审核」状态、B1 冲突校验的入参空值守卫与
 * 排课/借用双冲突聚合（含明细最多展示 3 条的截断、星期数字转中文的合法/越界/非数字分支）、
 * 占用日历在 classroomId 为 null 时不查库。纯 Mockito，不启容器。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BrmClassroomBorrowServiceImplTest
{
    @Mock
    private BrmClassroomBorrowMapper brmClassroomBorrowMapper;

    @Mock
    private BrmBorrowConflictMapper brmBorrowConflictMapper;

    @InjectMocks
    private BrmClassroomBorrowServiceImpl borrowService;

    private BrmClassroomBorrow borrow(Long id)
    {
        BrmClassroomBorrow b = new BrmClassroomBorrow();
        b.setBorrowId(id);
        return b;
    }

    @Test
    @DisplayName("只读方法：主键与列表查询原样透传")
    void readMethods_delegate()
    {
        BrmClassroomBorrow one = borrow(1L);
        when(brmClassroomBorrowMapper.selectBrmClassroomBorrowByBorrowId(1L)).thenReturn(one);
        when(brmClassroomBorrowMapper.selectBrmClassroomBorrowList(any()))
                .thenReturn(Collections.singletonList(one));

        assertSame(one, borrowService.selectBrmClassroomBorrowByBorrowId(1L));
        assertEquals(1, borrowService.selectBrmClassroomBorrowList(new BrmClassroomBorrow()).size());
    }

    @Test
    @DisplayName("新增：审核状态为空时默认置 0（待院系审核），补创建时间")
    void insert_defaultsApproveStatus()
    {
        BrmClassroomBorrow b = borrow(null);
        when(brmClassroomBorrowMapper.insertBrmClassroomBorrow(b)).thenReturn(1);

        assertEquals(1, borrowService.insertBrmClassroomBorrow(b));
        assertEquals("0", b.getApproveStatus());
        assertTrue(b.getCreateTime() != null);
    }

    @Test
    @DisplayName("新增：空白审核状态同样补默认值；已有状态保持不变")
    void insert_blankStatusDefaults_andKeepsExisting()
    {
        BrmClassroomBorrow blank = borrow(null);
        blank.setApproveStatus("   ");
        when(brmClassroomBorrowMapper.insertBrmClassroomBorrow(blank)).thenReturn(1);
        borrowService.insertBrmClassroomBorrow(blank);
        assertEquals("0", blank.getApproveStatus());

        BrmClassroomBorrow given = borrow(null);
        given.setApproveStatus("2");
        when(brmClassroomBorrowMapper.insertBrmClassroomBorrow(given)).thenReturn(1);
        borrowService.insertBrmClassroomBorrow(given);
        assertEquals("2", given.getApproveStatus());
    }

    @Test
    @DisplayName("修改：补更新时间并透传")
    void update_setsTimestamp()
    {
        BrmClassroomBorrow b = borrow(1L);
        when(brmClassroomBorrowMapper.updateBrmClassroomBorrow(b)).thenReturn(1);
        assertEquals(1, borrowService.updateBrmClassroomBorrow(b));
        assertTrue(b.getUpdateTime() != null);
    }

    @Test
    @DisplayName("删除：单个与批量删除原样透传")
    void delete_delegates()
    {
        when(brmClassroomBorrowMapper.deleteBrmClassroomBorrowByBorrowId(1L)).thenReturn(1);
        Long[] ids = { 1L, 2L };
        when(brmClassroomBorrowMapper.deleteBrmClassroomBorrowByBorrowIds(ids)).thenReturn(2);

        assertEquals(1, borrowService.deleteBrmClassroomBorrowByBorrowId(1L));
        assertEquals(2, borrowService.deleteBrmClassroomBorrowByBorrowIds(ids));
    }

    @Test
    @DisplayName("冲突校验：classroomId 或日期为空直接返回空列表，不查任何 Mapper")
    void checkConflict_nullArgs_returnsEmpty()
    {
        Date d = new Date();
        assertTrue(borrowService.checkConflict(null, d, "08:00", "10:00", null).isEmpty());
        assertTrue(borrowService.checkConflict(1L, null, "08:00", "10:00", null).isEmpty());

        verify(brmBorrowConflictMapper, never()).countScheduleConflict(any(), any());
        verify(brmBorrowConflictMapper, never()).countBorrowConflict(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("冲突校验：无排课无借用冲突时返回空列表")
    void checkConflict_noConflict_returnsEmpty()
    {
        when(brmBorrowConflictMapper.countScheduleConflict(eq(1L), any())).thenReturn(0);
        when(brmBorrowConflictMapper.countBorrowConflict(any(), any(), any(), any(), any())).thenReturn(0);

        List<String> conflicts = borrowService.checkConflict(1L, new Date(), "08:00", "10:00", null);
        assertTrue(conflicts.isEmpty());
    }

    @Test
    @DisplayName("冲突校验：排课冲突聚合明细，星期数字转中文，节次区间写入提示")
    void checkConflict_scheduleConflict_buildsDetail()
    {
        Map<String, Object> detail = new HashMap<>();
        detail.put("courseName", "高等数学");
        detail.put("weekDay", 3);
        detail.put("startPeriod", 1);
        detail.put("endPeriod", 2);
        when(brmBorrowConflictMapper.countScheduleConflict(eq(1L), any())).thenReturn(1);
        when(brmBorrowConflictMapper.listScheduleConflict(eq(1L), any()))
                .thenReturn(Collections.singletonList(detail));
        when(brmBorrowConflictMapper.countBorrowConflict(any(), any(), any(), any(), any())).thenReturn(0);

        List<String> conflicts = borrowService.checkConflict(1L, new Date(), "08:00", "10:00", null);
        assertEquals(1, conflicts.size());
        String msg = conflicts.get(0);
        assertTrue(msg.contains("高等数学"));
        assertTrue(msg.contains("周三"));
        assertTrue(msg.contains("1-2节"));
    }

    @Test
    @DisplayName("冲突校验：排课明细超过 3 条时截断并追加「等」")
    void checkConflict_scheduleDetail_truncatesAtThree()
    {
        List<Map<String, Object>> details = new java.util.ArrayList<>();
        for (int i = 1; i <= 5; i++)
        {
            Map<String, Object> m = new HashMap<>();
            m.put("courseName", "课程" + i);
            m.put("weekDay", 1);
            m.put("startPeriod", i);
            m.put("endPeriod", i);
            details.add(m);
        }
        when(brmBorrowConflictMapper.countScheduleConflict(eq(1L), any())).thenReturn(5);
        when(brmBorrowConflictMapper.listScheduleConflict(eq(1L), any())).thenReturn(details);
        when(brmBorrowConflictMapper.countBorrowConflict(any(), any(), any(), any(), any())).thenReturn(0);

        List<String> conflicts = borrowService.checkConflict(1L, new Date(), "08:00", "10:00", null);
        String msg = conflicts.get(0);
        assertTrue(msg.contains("课程1"));
        assertTrue(msg.contains("课程3"));
        assertTrue(msg.endsWith(" 等"));
        assertTrue(!msg.contains("课程4"));
    }

    @Test
    @DisplayName("冲突校验：星期越界(8)与非数字(文字)走兜底原样返回，不抛异常")
    void checkConflict_weekDayFallback_handlesInvalid()
    {
        Map<String, Object> outOfRange = new HashMap<>();
        outOfRange.put("courseName", "课A");
        outOfRange.put("weekDay", 8);
        outOfRange.put("startPeriod", 1);
        outOfRange.put("endPeriod", 2);
        Map<String, Object> notNumber = new HashMap<>();
        notNumber.put("courseName", "课B");
        notNumber.put("weekDay", "周三");
        notNumber.put("startPeriod", 3);
        notNumber.put("endPeriod", 4);
        when(brmBorrowConflictMapper.countScheduleConflict(eq(1L), any())).thenReturn(2);
        when(brmBorrowConflictMapper.listScheduleConflict(eq(1L), any()))
                .thenReturn(java.util.Arrays.asList(outOfRange, notNumber));
        when(brmBorrowConflictMapper.countBorrowConflict(any(), any(), any(), any(), any())).thenReturn(0);

        List<String> conflicts = borrowService.checkConflict(1L, new Date(), "08:00", "10:00", null);
        String msg = conflicts.get(0);
        assertTrue(msg.contains("周8"));
        assertTrue(msg.contains("周周三"));
    }

    @Test
    @DisplayName("冲突校验：借用时段重叠时追加在用申请条数提示，可与排课冲突并存")
    void checkConflict_borrowConflict_addsMessage()
    {
        when(brmBorrowConflictMapper.countScheduleConflict(eq(1L), any())).thenReturn(0);
        when(brmBorrowConflictMapper.countBorrowConflict(any(), any(), any(), any(), any())).thenReturn(3);

        List<String> conflicts = borrowService.checkConflict(1L, new Date(), "08:00", "10:00", 99L);
        assertEquals(1, conflicts.size());
        assertTrue(conflicts.get(0).contains("已有 3 条"));
    }

    @Test
    @DisplayName("占用日历：classroomId 非空时返回借用与周排课两份数据")
    void occupancy_withClassroom_returnsBoth()
    {
        Date begin = new Date();
        Date end = new Date();
        when(brmBorrowConflictMapper.listBorrowOccupancy(1L, begin, end))
                .thenReturn(Collections.singletonList(new HashMap<>()));
        when(brmBorrowConflictMapper.listWeeklySchedule(1L))
                .thenReturn(Collections.singletonList(new HashMap<>()));

        Map<String, Object> result = borrowService.classroomOccupancy(1L, begin, end);
        assertEquals(1, ((List<?>) result.get("borrows")).size());
        assertEquals(1, ((List<?>) result.get("weeklySchedule")).size());
    }

    @Test
    @DisplayName("占用日历：classroomId 为空时两份列表均为空且不查库")
    void occupancy_nullClassroom_returnsEmptyWithoutQuery()
    {
        Map<String, Object> result = borrowService.classroomOccupancy(null, new Date(), new Date());
        assertTrue(((List<?>) result.get("borrows")).isEmpty());
        assertTrue(((List<?>) result.get("weeklySchedule")).isEmpty());
        verify(brmBorrowConflictMapper, never()).listBorrowOccupancy(any(), any(), any());
        verify(brmBorrowConflictMapper, never()).listWeeklySchedule(any());
    }
}
