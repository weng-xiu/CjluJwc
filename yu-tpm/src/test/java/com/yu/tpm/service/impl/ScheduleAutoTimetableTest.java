package com.yu.tpm.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.brm.facade.BrmCollaborationFacade;
import com.yu.tpm.domain.TpmSchedule;
import com.yu.tpm.domain.dto.AutoScheduleItem;
import com.yu.tpm.domain.dto.ForbiddenSlot;
import com.yu.tpm.domain.dto.SchedulableClassroom;
import com.yu.tpm.domain.dto.ScheduleCandidate;
import com.yu.tpm.mapper.TpmCourseOfferingMapper;
import com.yu.tpm.mapper.TpmScheduleMapper;

/**
 * T1 时间片自动排课贪心算法单元测试（Q1 核心算法回归防护）。
 *
 * <p>覆盖：无候选/无教室的短路分支、理论课成功编排（dryRun 不落库）、容量不足失败归因、
 * 非 dryRun 落库调用。算法约束：硬约束（教室容量、教师/教室时段不冲突）+ 软约束（类型/校区/楼宇/容量贴合评分）。</p>
 */
@ExtendWith(MockitoExtension.class)
class ScheduleAutoTimetableTest {

    @Mock private TpmScheduleMapper scheduleMapper;
    @Mock private BrmCollaborationFacade classroomMapper;
    @Mock private TpmCourseOfferingMapper courseOfferingMapper;

    @InjectMocks
    private ScheduleOptimizationServiceImpl service;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "defaultCapacity", 30);
        ReflectionTestUtils.setField(service, "cfgDefaultWeeklyHours", 2);
    }

    private ScheduleCandidate candidate(Long offeringId, Integer maxStudents, Integer totalHours,
                                        Integer practiceHours, Long teacherId) {
        ScheduleCandidate c = new ScheduleCandidate();
        c.setOfferingId(offeringId);
        c.setCourseName("课程" + offeringId);
        c.setMaxStudents(maxStudents);
        c.setTotalHours(totalHours);
        c.setPracticeHours(practiceHours);
        c.setTeacherId(teacherId);
        c.setCampusId(1L);
        return c;
    }

    private SchedulableClassroom room(Long id, Integer capacity, String typeName) {
        SchedulableClassroom r = new SchedulableClassroom();
        r.setClassroomId(id);
        r.setClassroomName("教室" + id);
        r.setCapacity(capacity);
        r.setTypeName(typeName);
        r.setBuildingId(1L);
        r.setCampusId(1L);
        return r;
    }

    @Test
    @DisplayName("无待排开课：直接返回零统计")
    void noCandidates() {
        when(courseOfferingMapper.selectOfferingsToSchedule(1L)).thenReturn(new ArrayList<>());
        Map<String, Object> r = service.autoScheduleTimetable(1L, true, 5, 8, 2, 16);
        assertEquals(0, r.get("totalCandidates"));
        assertTrue(((String) r.get("message")).contains("没有需要自动排课"));
    }

    @Test
    @DisplayName("有候选但无可用教室：全部失败并归因")
    void noRooms_allFailed() {
        when(courseOfferingMapper.selectOfferingsToSchedule(1L))
                .thenReturn(new ArrayList<>(Arrays.asList(candidate(10L, 40, 32, 0, 5L))));
        when(scheduleMapper.selectSchedulableClassrooms()).thenReturn(new ArrayList<>());
        Map<String, Object> r = service.autoScheduleTimetable(1L, true, 5, 8, 2, 16);
        assertEquals(1, r.get("failedOfferings"));
        assertEquals(0, r.get("scheduledOfferings"));
    }

    @Test
    @DisplayName("理论课成功编排：dryRun 预览不落库，会话数=周课时/连堂节数")
    void theoryCourse_previewOnly() {
        when(courseOfferingMapper.selectOfferingsToSchedule(1L))
                .thenReturn(new ArrayList<>(Arrays.asList(candidate(10L, 40, 32, 0, 5L))));
        when(scheduleMapper.selectSchedulableClassrooms())
                .thenReturn(new ArrayList<>(Arrays.asList(room(1L, 50, "普通教室"))));
        when(scheduleMapper.selectSchedulesBySemester(1L)).thenReturn(new ArrayList<>());

        // totalHours 32 / weeks 16 = 周2课时；periodsPerSession 2 => 1 次会话/周
        Map<String, Object> r = service.autoScheduleTimetable(1L, true, 5, 8, 2, 16);

        assertEquals(1, r.get("scheduledOfferings"));
        assertEquals(1, r.get("totalSessions"));
        List<AutoScheduleItem> items = (List<AutoScheduleItem>) r.get("items");
        assertEquals(1L, items.get(0).getClassroomId());
        verify(scheduleMapper, times(0)).insertTpmSchedule(any());
    }

    @Test
    @DisplayName("容量不足：无满足 reqCap 的教室则失败")
    void capacityInsufficient_fails() {
        when(courseOfferingMapper.selectOfferingsToSchedule(1L))
                .thenReturn(new ArrayList<>(Arrays.asList(candidate(10L, 100, 32, 0, 5L))));
        when(scheduleMapper.selectSchedulableClassrooms())
                .thenReturn(new ArrayList<>(Arrays.asList(room(1L, 50, "普通教室")))); // 50 < 100
        when(scheduleMapper.selectSchedulesBySemester(1L)).thenReturn(new ArrayList<>());

        Map<String, Object> r = service.autoScheduleTimetable(1L, true, 5, 8, 2, 16);

        assertEquals(0, r.get("scheduledOfferings"));
        assertEquals(1, r.get("failedOfferings"));
    }

    @Test
    @DisplayName("非 dryRun：成功编排后逐条落库")
    void applyMode_persists() {
        when(courseOfferingMapper.selectOfferingsToSchedule(1L))
                .thenReturn(new ArrayList<>(Arrays.asList(candidate(10L, 40, 32, 0, 5L))));
        when(scheduleMapper.selectSchedulableClassrooms())
                .thenReturn(new ArrayList<>(Arrays.asList(room(1L, 50, "普通教室"))));
        when(scheduleMapper.selectSchedulesBySemester(1L)).thenReturn(new ArrayList<>());
        when(scheduleMapper.insertTpmSchedule(any())).thenReturn(1);

        Map<String, Object> r = service.autoScheduleTimetable(1L, false, 5, 8, 2, 16);

        assertEquals(1, r.get("inserted"));
        verify(scheduleMapper, times(1)).insertTpmSchedule(any());
    }

    @Test
    @DisplayName("同一教师两次会话不排在相同时段（教师硬约束）")
    void teacherConstraint_noOverlap() {
        // 周4课时 / 连堂2节 = 2 次会话，同一教师
        when(courseOfferingMapper.selectOfferingsToSchedule(1L))
                .thenReturn(new ArrayList<>(Arrays.asList(candidate(10L, 40, 64, 0, 5L))));
        when(scheduleMapper.selectSchedulableClassrooms())
                .thenReturn(new ArrayList<>(Arrays.asList(room(1L, 50, "普通教室"), room(2L, 50, "普通教室"))));
        when(scheduleMapper.selectSchedulesBySemester(1L)).thenReturn(new ArrayList<>());

        Map<String, Object> r = service.autoScheduleTimetable(1L, true, 5, 8, 2, 16);

        List<AutoScheduleItem> items = (List<AutoScheduleItem>) r.get("items");
        assertEquals(2, items.size());
        // 两次会话的(星期,起始节)不应完全相同
        boolean distinct = !(items.get(0).getWeekDay().equals(items.get(1).getWeekDay())
                && items.get(0).getStartPeriod().equals(items.get(1).getStartPeriod()));
        assertTrue(distinct, "同教师两次会话应落在不同时间片");
    }

    @Test
    @DisplayName("可空参数缺省回退配置值，候选为空安全返回零统计")
    @SuppressWarnings("unchecked")
    void nullArgsUseConfigDefaults() {
        ReflectionTestUtils.setField(service, "cfgDaysPerWeek", 5);
        ReflectionTestUtils.setField(service, "cfgPeriodsPerDay", 8);
        ReflectionTestUtils.setField(service, "cfgPeriodsPerSession", 2);
        ReflectionTestUtils.setField(service, "cfgTotalWeeks", 16);
        when(courseOfferingMapper.selectOfferingsToSchedule(1L)).thenReturn(null);

        Map<String, Object> r = service.autoScheduleTimetable(1L, true, null, null, null, null, null);

        assertEquals("capacity", r.get("strategy"));
        assertEquals(5, r.get("daysPerWeek"));
        assertEquals(8, r.get("periodsPerDay"));
        assertEquals(2, r.get("periodsPerSession"));
        assertEquals(16, r.get("totalWeeks"));
        assertEquals(0, r.get("totalCandidates"));
    }

    @Test
    @DisplayName("可排教室列表为 null 时按无可用教室全部失败")
    void roomsNull_allFailed() {
        when(courseOfferingMapper.selectOfferingsToSchedule(1L))
                .thenReturn(new ArrayList<>(Arrays.asList(candidate(10L, 40, 32, 0, 5L))));
        when(scheduleMapper.selectSchedulableClassrooms()).thenReturn(null);

        Map<String, Object> r = service.autoScheduleTimetable(1L, true, 5, 8, 2, 16);

        assertEquals(1, r.get("failedOfferings"));
        assertEquals(0, r.get("scheduledOfferings"));
        assertEquals("自动排课失败：没有可用教室", r.get("message"));
    }

    @Test
    @DisplayName("既有排课与教师禁排时间片预热占用网格，非法记录跳过")
    @SuppressWarnings("unchecked")
    void existingSchedulesAndForbiddenSlotsPrewarmGrid() {
        when(courseOfferingMapper.selectOfferingsToSchedule(1L))
                .thenReturn(new ArrayList<>(Arrays.asList(candidate(10L, 40, 16, 0, 5L))));
        when(scheduleMapper.selectSchedulableClassrooms())
                .thenReturn(new ArrayList<>(Arrays.asList(room(1L, 50, "普通教室"), room(2L, 50, "普通教室"))));

        TpmSchedule nullDay = new TpmSchedule();
        TpmSchedule outOfRange = new TpmSchedule();
        outOfRange.setWeekDay(9);
        outOfRange.setStartPeriod(1);
        outOfRange.setEndPeriod(2);
        TpmSchedule existing = new TpmSchedule();
        existing.setWeekDay(1);
        existing.setStartPeriod(1);
        existing.setEndPeriod(2);
        existing.setClassroomId(1L);
        existing.setTeacherId(5L);
        when(scheduleMapper.selectSchedulesBySemester(1L))
                .thenReturn(new ArrayList<>(Arrays.asList(nullDay, outOfRange, existing)));

        ForbiddenSlot badTeacher = new ForbiddenSlot();
        badTeacher.setWeekDay(1);
        badTeacher.setStartPeriod(1);
        badTeacher.setEndPeriod(2);
        ForbiddenSlot badDay = new ForbiddenSlot();
        badDay.setTeacherId(5L);
        badDay.setWeekDay(8);
        badDay.setStartPeriod(1);
        badDay.setEndPeriod(2);
        ForbiddenSlot valid = new ForbiddenSlot();
        valid.setTeacherId(5L);
        valid.setWeekDay(2);
        valid.setStartPeriod(1);
        valid.setEndPeriod(2);
        when(scheduleMapper.selectForbiddenSlotsBySemester(1L))
                .thenReturn(new ArrayList<>(Arrays.asList(badTeacher, badDay, valid)));

        Map<String, Object> r = service.autoScheduleTimetable(1L, true, 5, 8, 2, 16);

        assertEquals(1, r.get("scheduledOfferings"));
        assertEquals(1, r.get("totalSessions"));
        AutoScheduleItem item = ((List<AutoScheduleItem>) r.get("items")).get(0);
        assertTrue(!(item.getWeekDay() == 1 && item.getStartPeriod() == 1), "应避开既占用的周一1-2节");
        assertTrue(!(item.getWeekDay() == 2 && item.getStartPeriod() == 1), "应避开教师禁排的周二1-2节");
    }

    @Test
    @DisplayName("部分会话无可用时间片：按已排入次数记录失败原因，空课程名回退开课ID标签")
    @SuppressWarnings("unchecked")
    void partialPlacementAndNullCourseNameLabel() {
        ScheduleCandidate c = candidate(30L, null, 64, 0, null);
        c.setCourseName(null);
        when(courseOfferingMapper.selectOfferingsToSchedule(1L))
                .thenReturn(new ArrayList<>(Arrays.asList(c)));
        when(scheduleMapper.selectSchedulableClassrooms())
                .thenReturn(new ArrayList<>(Arrays.asList(room(1L, 50, "普通教室"))));
        // 周二1-2节已被占用 → 两个会话只能排入一次
        TpmSchedule occupiedDay2 = new TpmSchedule();
        occupiedDay2.setWeekDay(2);
        occupiedDay2.setStartPeriod(1);
        occupiedDay2.setEndPeriod(2);
        occupiedDay2.setClassroomId(1L);
        when(scheduleMapper.selectSchedulesBySemester(1L))
                .thenReturn(new ArrayList<>(Arrays.asList(occupiedDay2)));

        Map<String, Object> r = service.autoScheduleTimetable(1L, true, 2, 2, 2, 16);

        assertEquals(1, r.get("scheduledOfferings"));
        assertEquals(1, r.get("totalSessions"));
        List<String> failReasons = (List<String>) r.get("failReasons");
        assertEquals(1, failReasons.size());
        assertTrue(failReasons.get(0).contains("开课[ID30]：计划2次/周，实际排入1次"));
        AutoScheduleItem item = ((List<AutoScheduleItem>) r.get("items")).get(0);
        assertEquals(30L, item.getOfferingId());
    }

    @Test
    @DisplayName("实践类课程容量不足：失败原因标注实践类")
    @SuppressWarnings("unchecked")
    void labCourseFailureReasonsIncludePracticeLabel() {
        when(courseOfferingMapper.selectOfferingsToSchedule(1L))
                .thenReturn(new ArrayList<>(Arrays.asList(candidate(40L, 100, 32, 4, null))));
        when(scheduleMapper.selectSchedulableClassrooms())
                .thenReturn(new ArrayList<>(Arrays.asList(room(1L, 50, "普通教室"))));
        when(scheduleMapper.selectSchedulesBySemester(1L)).thenReturn(new ArrayList<>());
        when(scheduleMapper.selectForbiddenSlotsBySemester(1L)).thenReturn(new ArrayList<>());

        Map<String, Object> r = service.autoScheduleTimetable(1L, true, 5, 8, 2, 16);

        assertEquals(1, r.get("failedOfferings"));
        List<String> failReasons = (List<String>) r.get("failReasons");
        assertEquals(1, failReasons.size());
        assertTrue(failReasons.get(0).contains("实践类"));
    }

    @Test
    @DisplayName("候选排序策略：受限优先（实践课先行）与学时降序")
    @SuppressWarnings("unchecked")
    void strategySortingConstrainedFirstAndHoursDesc() {
        List<ScheduleCandidate> baseList = Arrays.asList(
                candidate(10L, 30, 32, 0, null),
                candidate(20L, 50, 16, 4, null),
                candidate(30L, 60, 64, 0, null),
                candidate(40L, null, null, null, null));
        when(courseOfferingMapper.selectOfferingsToSchedule(1L))
                .thenAnswer(inv -> new ArrayList<>(baseList))
                .thenAnswer(inv -> new ArrayList<>(baseList));
        when(scheduleMapper.selectSchedulableClassrooms())
                .thenReturn(new ArrayList<>(Arrays.asList(
                        room(1L, 100, "普通教室"), room(2L, 100, "普通教室"),
                        room(3L, 100, "普通教室"), room(4L, 100, "普通教室"))));
        when(scheduleMapper.selectSchedulesBySemester(1L)).thenReturn(new ArrayList<>());
        when(scheduleMapper.selectForbiddenSlotsBySemester(1L)).thenReturn(new ArrayList<>());

        Map<String, Object> r1 = service.autoScheduleTimetable(1L, true, 5, 8, 2, 16, "constrainedFirst");
        List<AutoScheduleItem> items1 = (List<AutoScheduleItem>) r1.get("items");
        assertEquals(Arrays.asList(20L, 30L, 30L, 10L, 40L),
                items1.stream().map(AutoScheduleItem::getOfferingId).collect(java.util.stream.Collectors.toList()));

        Map<String, Object> r2 = service.autoScheduleTimetable(1L, true, 5, 8, 2, 16, "hoursDesc");
        List<AutoScheduleItem> items2 = (List<AutoScheduleItem>) r2.get("items");
        assertEquals(Arrays.asList(30L, 30L, 10L, 20L, 40L),
                items2.stream().map(AutoScheduleItem::getOfferingId).collect(java.util.stream.Collectors.toList()));
    }
}
