package com.yu.tpm.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.brm.domain.BrmTeacher;
import com.yu.brm.facade.BrmCollaborationFacade;
import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.exception.ServiceException;
import com.yu.common.monitor.BizMetrics;
import com.yu.common.core.cache.SelectionCacheManager;
import com.yu.tpm.domain.TpmCourseLibrary;
import com.yu.tpm.domain.TpmCourseOffering;
import com.yu.tpm.domain.TpmSchedule;
import com.yu.tpm.domain.TpmSelectionEnrollment;
import com.yu.tpm.domain.TpmSelectionRound;
import com.yu.tpm.domain.dto.ConflictWarning;
import com.yu.tpm.domain.dto.CourseSuggestion;
import com.yu.tpm.mapper.TpmCourseLibraryMapper;
import com.yu.tpm.mapper.TpmCourseOfferingMapper;
import com.yu.tpm.mapper.TpmScheduleMapper;
import com.yu.tpm.mapper.TpmSelectionEnrollmentMapper;
import com.yu.tpm.mapper.TpmSelectionRoundMapper;
import com.yu.tpm.service.impl.TpmSelectionRuleServiceImpl;
import com.yu.tpm.service.LotteryProgressListener;

/**
 * 选课名单服务单元测试（G5 覆盖率爬坡 · V6.62）。
 *
 * <p>纯 Mockito 隔离开课/排课/课程库/轮次/名单 Mapper 与规则、缓存、埋点服务，
 * 覆盖冲突检测、替代课程建议、原子选课、抽签、候补递补、退课与改选状态机。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TpmSelectionEnrollmentServiceImplTest {

    private static final Long STUDENT_ID = 401L;
    private static final Long ROUND_ID = 501L;
    private static final Long TARGET_OFFERING = 601L;

    @Mock
    private TpmSelectionEnrollmentMapper tpmSelectionEnrollmentMapper;

    @Mock
    private TpmScheduleMapper tpmScheduleMapper;

    @Mock
    private TpmCourseOfferingMapper tpmCourseOfferingMapper;

    @Mock
    private TpmCourseLibraryMapper tpmCourseLibraryMapper;

    @Mock
    private TpmSelectionRoundMapper tpmSelectionRoundMapper;

    @Mock
    private BrmCollaborationFacade brmTeacherService;

    @Mock
    private SelectionCacheManager selectionCacheManager;

    @Mock
    private TpmSelectionRuleServiceImpl tpmSelectionRuleService;

    @Mock
    private BizMetrics bizMetrics;

    @InjectMocks
    private TpmSelectionEnrollmentServiceImpl service;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "defaultMaxCredits", 30.0);
        when(tpmSelectionRuleService.validate(any(), any(), any())).thenReturn(Collections.emptyList());
        when(tpmSelectionEnrollmentMapper.insertTpmSelectionEnrollment(any())).thenReturn(1);
        when(tpmSelectionEnrollmentMapper.updateTpmSelectionEnrollment(any())).thenReturn(1);
        when(tpmSelectionEnrollmentMapper.deleteTpmSelectionEnrollmentByEnrollId(any())).thenReturn(1);
        when(tpmSelectionEnrollmentMapper.deleteTpmSelectionEnrollmentByEnrollIds(any())).thenReturn(2);
        when(tpmSelectionEnrollmentMapper.batchUpdateLotteryResult(any(), any())).thenReturn(1);
        when(tpmSelectionEnrollmentMapper.selectByStudentAndRound(any(), any()))
                .thenReturn(Collections.emptyList());
        when(tpmCourseOfferingMapper.recountEnrolled(any())).thenReturn(0);
        when(tpmCourseOfferingMapper.releaseSeat(any())).thenReturn(1);
        when(tpmScheduleMapper.selectTpmScheduleList(any())).thenReturn(Collections.emptyList());
        when(tpmScheduleMapper.selectByOfferingIds(any())).thenReturn(Collections.emptyList());
    }

    private TpmSelectionEnrollment enrollment(Long enrollId, Long offeringId, String resultStatus) {
        TpmSelectionEnrollment enrollment = new TpmSelectionEnrollment();
        enrollment.setEnrollId(enrollId);
        enrollment.setStudentId(STUDENT_ID);
        enrollment.setRoundId(ROUND_ID);
        enrollment.setCourseOfferingId(offeringId);
        enrollment.setResultStatus(resultStatus);
        return enrollment;
    }

    private TpmCourseOffering offering(Long offeringId, Integer max, Integer enrolled, Long courseId) {
        TpmCourseOffering offering = new TpmCourseOffering();
        offering.setOfferingId(offeringId);
        offering.setMaxStudents(max);
        offering.setEnrolledCount(enrolled);
        offering.setCourseId(courseId);
        offering.setSemesterId(9L);
        offering.setOfferingStatus("1");
        return offering;
    }

    private TpmCourseLibrary course(Long courseId, String name, Double credit) {
        TpmCourseLibrary course = new TpmCourseLibrary();
        course.setCourseId(courseId);
        course.setCourseName(name);
        course.setCredit(credit);
        return course;
    }

    private TpmSchedule schedule(Long offeringId, int weekDay, int startPeriod, int endPeriod,
                                 Integer startWeek, Integer endWeek) {
        TpmSchedule schedule = new TpmSchedule();
        schedule.setOfferingId(offeringId);
        schedule.setWeekDay(weekDay);
        schedule.setStartPeriod(startPeriod);
        schedule.setEndPeriod(endPeriod);
        schedule.setStartWeek(startWeek);
        schedule.setEndWeek(endWeek);
        return schedule;
    }

    private TpmSelectionRound round(String status) {
        TpmSelectionRound round = new TpmSelectionRound();
        round.setRoundId(ROUND_ID);
        round.setRoundStatus(status);
        return round;
    }

    @Test
    @DisplayName("查询与增删改直通 Mapper，并在变更后按开课重算名额")
    void crudAndRecount() {
        when(tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentByEnrollId(1L))
                .thenReturn(enrollment(1L, TARGET_OFFERING, "1"));
        when(tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentList(any()))
                .thenReturn(Collections.singletonList(enrollment(1L, TARGET_OFFERING, "1")));

        assertNotNull(service.selectTpmSelectionEnrollmentByEnrollId(1L));
        assertEquals(1, service.selectTpmSelectionEnrollmentList(new TpmSelectionEnrollment()).size());

        TpmSelectionEnrollment insert = enrollment(null, TARGET_OFFERING, "1");
        assertEquals(1, service.insertTpmSelectionEnrollment(insert));
        assertNotNull(insert.getCreateTime());

        TpmSelectionEnrollment before = enrollment(2L, 602L, "1");
        when(tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentByEnrollId(2L)).thenReturn(before);
        TpmSelectionEnrollment update = enrollment(2L, TARGET_OFFERING, "1");
        assertEquals(1, service.updateTpmSelectionEnrollment(update));
        assertNotNull(update.getUpdateTime());

        TpmSelectionEnrollment noId = enrollment(null, TARGET_OFFERING, "1");
        assertEquals(1, service.updateTpmSelectionEnrollment(noId));

        assertEquals(1, service.deleteTpmSelectionEnrollmentByEnrollId(2L));
        assertEquals(2, service.deleteTpmSelectionEnrollmentByEnrollIds(null));

        when(tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentByEnrollId(3L))
                .thenReturn(enrollment(3L, 603L, "1"));
        when(tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentByEnrollId(4L)).thenReturn(null);
        assertEquals(2, service.deleteTpmSelectionEnrollmentByEnrollIds(new Long[] { 3L, 4L }));

        ArgumentCaptor<List<Long>> captor = ArgumentCaptor.forClass(List.class);
        verify(tpmCourseOfferingMapper, times(6)).recountEnrolled(captor.capture());
        assertEquals(Arrays.asList(602L), captor.getAllValues().get(2));
        assertEquals(Arrays.asList(603L), captor.getAllValues().get(5));
    }

    @Test
    @DisplayName("冲突检测：重复选课优先返回，且不再叠加其他警告")
    void conflictDuplicate() {
        when(tpmSelectionEnrollmentMapper.selectByStudentAndRound(STUDENT_ID, ROUND_ID))
                .thenReturn(Collections.singletonList(enrollment(1L, TARGET_OFFERING, "1")));

        List<ConflictWarning> warnings = service.checkSelectionConflicts(STUDENT_ID, TARGET_OFFERING, ROUND_ID);

        assertEquals(1, warnings.size());
        assertEquals("DUPLICATE_COURSE", warnings.get(0).getConflictType());
    }

    @Test
    @DisplayName("冲突检测：时间冲突带出课程名，并追加规则校验结果")
    void conflictTimeAndRule() {
        when(tpmSelectionEnrollmentMapper.selectByStudentAndRound(STUDENT_ID, ROUND_ID))
                .thenReturn(Collections.singletonList(enrollment(1L, 602L, "1")));
        when(tpmScheduleMapper.selectTpmScheduleList(any()))
                .thenReturn(Collections.singletonList(schedule(TARGET_OFFERING, 1, 1, 2, 1, 16)));
        when(tpmScheduleMapper.selectByOfferingIds(any()))
                .thenReturn(Collections.singletonList(schedule(602L, 1, 1, 2, 1, 16)));
        when(tpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId(602L))
                .thenReturn(offering(602L, 10, 1, 700L));
        when(tpmCourseLibraryMapper.selectTpmCourseLibraryByCourseId(700L))
                .thenReturn(course(700L, "数据结构", 3.0));
        when(tpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId(TARGET_OFFERING))
                .thenReturn(offering(TARGET_OFFERING, 10, 1, 701L));
        when(tpmCourseLibraryMapper.selectTpmCourseLibraryByCourseId(701L))
                .thenReturn(course(701L, "算法设计", 4.0));
        when(tpmSelectionRuleService.validate(ROUND_ID, STUDENT_ID, TARGET_OFFERING))
                .thenReturn(Collections.singletonList("专业不符"));

        List<ConflictWarning> warnings = service.checkSelectionConflicts(STUDENT_ID, TARGET_OFFERING, ROUND_ID);

        assertTrue(warnings.stream().anyMatch(w -> "TIME_CONFLICT".equals(w.getConflictType())
                && w.getMessage().contains("数据结构")));
        assertTrue(warnings.stream().anyMatch(w -> "RULE_VIOLATION".equals(w.getConflictType())
                && w.getMessage().contains("专业不符")));
        assertTrue(warnings.stream().noneMatch(w -> "CREDIT_OVERFLOW".equals(w.getConflictType())));
    }

    @Test
    @DisplayName("冲突检测：学分超限与课程已满分别告警，开课缺失时不告警")
    void conflictCreditAndFull() {
        when(tpmSelectionEnrollmentMapper.selectByStudentAndRound(STUDENT_ID, ROUND_ID))
                .thenReturn(Collections.singletonList(enrollment(1L, 602L, "1")));
        when(tpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId(602L))
                .thenReturn(offering(602L, 10, 1, 700L));
        when(tpmCourseLibraryMapper.selectTpmCourseLibraryByCourseId(700L))
                .thenReturn(course(700L, "高数", 28.0));
        when(tpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId(TARGET_OFFERING))
                .thenReturn(offering(TARGET_OFFERING, 5, 5, 701L));
        when(tpmCourseLibraryMapper.selectTpmCourseLibraryByCourseId(701L))
                .thenReturn(course(701L, "物理", 4.0));

        List<ConflictWarning> warnings = service.checkSelectionConflicts(STUDENT_ID, TARGET_OFFERING, ROUND_ID);
        assertTrue(warnings.stream().anyMatch(w -> "CREDIT_OVERFLOW".equals(w.getConflictType())));
        assertTrue(warnings.stream().anyMatch(w -> "COURSE_FULL".equals(w.getConflictType())));

        when(tpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId(TARGET_OFFERING)).thenReturn(null);
        when(tpmSelectionEnrollmentMapper.selectByStudentAndRound(STUDENT_ID, ROUND_ID)).thenReturn(null);
        assertTrue(service.checkSelectionConflicts(STUDENT_ID, TARGET_OFFERING, ROUND_ID).isEmpty());
    }

    @Test
    @DisplayName("冲突检测：开课与课程缺失时姓名留空仍报告时间冲突")
    void conflictWithoutCourseName() {
        when(tpmSelectionEnrollmentMapper.selectByStudentAndRound(STUDENT_ID, ROUND_ID))
                .thenReturn(Collections.singletonList(enrollment(1L, 602L, "1")));
        when(tpmScheduleMapper.selectTpmScheduleList(any()))
                .thenReturn(Collections.singletonList(schedule(TARGET_OFFERING, 2, 3, 4, 1, 16)));
        when(tpmScheduleMapper.selectByOfferingIds(any()))
                .thenReturn(Collections.singletonList(schedule(602L, 2, 3, 4, 1, 16)));
        when(tpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId(602L)).thenReturn(null);
        when(tpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId(TARGET_OFFERING)).thenReturn(null);

        List<ConflictWarning> warnings = service.checkSelectionConflicts(STUDENT_ID, TARGET_OFFERING, ROUND_ID);

        assertTrue(warnings.stream().anyMatch(w -> "TIME_CONFLICT".equals(w.getConflictType())
                && "".equals(w.getConflictCourseName())));
    }

    @Test
    @DisplayName("替代课程：目标缺失或没有同课程开课时返回空")
    void alternativeEmpty() {
        when(tpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId(TARGET_OFFERING)).thenReturn(null);
        assertTrue(service.getAlternativeCourses(STUDENT_ID, TARGET_OFFERING, ROUND_ID).isEmpty());

        when(tpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId(TARGET_OFFERING))
                .thenReturn(offering(TARGET_OFFERING, 10, 1, 700L));
        when(tpmCourseOfferingMapper.selectTpmCourseOfferingList(any())).thenReturn(null);
        assertTrue(service.getAlternativeCourses(STUDENT_ID, TARGET_OFFERING, ROUND_ID).isEmpty());

        when(tpmCourseOfferingMapper.selectTpmCourseOfferingList(any())).thenReturn(Collections.emptyList());
        assertTrue(service.getAlternativeCourses(STUDENT_ID, TARGET_OFFERING, ROUND_ID).isEmpty());
    }

    @Test
    @DisplayName("替代课程：过滤自身、已满与时间冲突，保留可选项并补齐教师与时间描述")
    void alternativeFiltering() {
        when(tpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId(TARGET_OFFERING))
                .thenReturn(offering(TARGET_OFFERING, 10, 1, 700L));
        TpmCourseOffering self = offering(TARGET_OFFERING, 10, 1, 700L);
        TpmCourseOffering full = offering(602L, 10, 10, 700L);
        TpmCourseOffering conflict = offering(603L, 10, 1, 700L);
        TpmCourseOffering ok = offering(604L, 10, 1, 700L);
        when(tpmCourseOfferingMapper.selectTpmCourseOfferingList(any()))
                .thenReturn(Arrays.asList(self, full, conflict, ok));
        when(tpmCourseLibraryMapper.selectTpmCourseLibraryByCourseId(700L))
                .thenReturn(course(700L, "数据结构", 3.0));

        when(tpmSelectionEnrollmentMapper.selectByStudentAndRound(STUDENT_ID, ROUND_ID))
                .thenReturn(Collections.singletonList(enrollment(1L, 701L, "1")));
        when(tpmScheduleMapper.selectByOfferingIds(any()))
                .thenReturn(Collections.singletonList(schedule(701L, 1, 1, 2, 1, 16)));
        when(tpmScheduleMapper.selectTpmScheduleList(any()))
                .thenReturn(Collections.singletonList(schedule(603L, 1, 1, 2, 1, 16)))
                .thenReturn(Collections.singletonList(schedule(604L, 2, 3, 4, 1, 16)));
        ok.setTeacherId(5L);
        BrmTeacher teacher = new BrmTeacher();
        teacher.setTeacherName("李老师");
        when(brmTeacherService.selectBrmTeacherByTeacherId(5L)).thenReturn(teacher);

        List<CourseSuggestion> suggestions = service.getAlternativeCourses(STUDENT_ID, TARGET_OFFERING, ROUND_ID);

        assertEquals(1, suggestions.size());
        CourseSuggestion suggestion = suggestions.get(0);
        assertEquals(604L, suggestion.getCourseOfferingId());
        assertEquals("数据结构", suggestion.getCourseName());
        assertEquals(3.0, suggestion.getCredit());
        assertEquals("李老师", suggestion.getTeacherName());
        assertTrue(suggestion.getScheduleDesc().contains("周二"));
    }

    @Test
    @DisplayName("替代课程：课程与教师缺失时留空，排课为空时提示暂无排课")
    void alternativeWithoutCourseAndTeacher() {
        when(tpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId(TARGET_OFFERING))
                .thenReturn(offering(TARGET_OFFERING, 10, 1, 700L));
        TpmCourseOffering ok = offering(604L, 10, null, 700L);
        when(tpmCourseOfferingMapper.selectTpmCourseOfferingList(any()))
                .thenReturn(Collections.singletonList(ok));
        when(tpmCourseLibraryMapper.selectTpmCourseLibraryByCourseId(700L)).thenReturn(null);

        List<CourseSuggestion> suggestions = service.getAlternativeCourses(STUDENT_ID, TARGET_OFFERING, ROUND_ID);

        assertEquals(1, suggestions.size());
        assertEquals("", suggestions.get(0).getCourseName());
        assertNull(suggestions.get(0).getCredit());
        assertNull(suggestions.get(0).getTeacherName());
        assertEquals("暂无排课信息", suggestions.get(0).getScheduleDesc());
    }

    @Test
    @DisplayName("选课：轮次缺失或非进行中时拒绝并给出状态描述")
    void enrollRoundValidation() {
        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(null);
        assertTrue(service.enrollWithValidation(STUDENT_ID, TARGET_OFFERING, ROUND_ID).get("msg").toString()
                .contains("轮次不存在"));

        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(round("0"));
        assertTrue(service.enrollWithValidation(STUDENT_ID, TARGET_OFFERING, ROUND_ID).get("msg").toString()
                .contains("未开始"));

        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(round("2"));
        assertTrue(service.enrollWithValidation(STUDENT_ID, TARGET_OFFERING, ROUND_ID).get("msg").toString()
                .contains("已结束"));

        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(round("9"));
        assertTrue(service.enrollWithValidation(STUDENT_ID, TARGET_OFFERING, ROUND_ID).get("msg").toString()
                .contains("未知"));
    }

    @Test
    @DisplayName("选课：达到门数上限或存在冲突时拒绝")
    void enrollLimitAndConflict() {
        TpmSelectionRound round = round("1");
        round.setMaxCoursesPerStudent(1);
        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(round);
        when(tpmSelectionEnrollmentMapper.selectByStudentAndRound(STUDENT_ID, ROUND_ID))
                .thenReturn(Collections.singletonList(enrollment(1L, 701L, "1")));
        assertTrue(service.enrollWithValidation(STUDENT_ID, TARGET_OFFERING, ROUND_ID).get("msg").toString()
                .contains("门数上限"));

        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(round("1"));
        when(tpmSelectionEnrollmentMapper.selectByStudentAndRound(STUDENT_ID, ROUND_ID))
                .thenReturn(Collections.singletonList(enrollment(1L, TARGET_OFFERING, "1")));
        assertTrue(service.enrollWithValidation(STUDENT_ID, TARGET_OFFERING, ROUND_ID).get("msg").toString()
                .contains("选课失败"));
    }

    @Test
    @DisplayName("选课：名额占用失败区分课程异常与已满，并记录超卖埋点")
    void enrollOccupyFailure() {
        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(round("1"));
        when(tpmCourseOfferingMapper.occupySeat(TARGET_OFFERING)).thenReturn(0);
        when(tpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId(TARGET_OFFERING)).thenReturn(null);
        assertTrue(service.enrollWithValidation(STUDENT_ID, TARGET_OFFERING, ROUND_ID).get("msg").toString()
                .contains("课程信息异常"));

        when(tpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId(TARGET_OFFERING))
                .thenReturn(offering(TARGET_OFFERING, 10, 9, 700L));
        assertTrue(service.enrollWithValidation(STUDENT_ID, TARGET_OFFERING, ROUND_ID).get("msg").toString()
                .contains("课程已满"));
        verify(bizMetrics).recordOversell();
    }

    @Test
    @DisplayName("选课：唯一键冲突翻成业务异常，成功时写入选课记录并清缓存")
    void enrollSuccessAndDuplicateKey() {
        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(round("1"));
        when(tpmCourseOfferingMapper.occupySeat(TARGET_OFFERING)).thenReturn(1);
        when(tpmSelectionEnrollmentMapper.insertTpmSelectionEnrollment(any()))
                .thenThrow(new DuplicateKeyException("dup"));
        assertThrows(ServiceException.class,
                () -> service.enrollWithValidation(STUDENT_ID, TARGET_OFFERING, ROUND_ID, 2));

        org.mockito.Mockito.doReturn(1).when(tpmSelectionEnrollmentMapper)
                .insertTpmSelectionEnrollment(any());
        AjaxResult ok = service.enrollWithValidation(STUDENT_ID, TARGET_OFFERING, ROUND_ID, 2);
        assertTrue(ok.isSuccess());

        ArgumentCaptor<TpmSelectionEnrollment> captor = ArgumentCaptor.forClass(TpmSelectionEnrollment.class);
        verify(tpmSelectionEnrollmentMapper, times(2)).insertTpmSelectionEnrollment(captor.capture());
        TpmSelectionEnrollment saved = captor.getAllValues().get(1);
        assertEquals("1", saved.getResultStatus());
        assertEquals("0", saved.getLotteryResult());
        assertEquals(Integer.valueOf(2), saved.getPriority());
        assertNotNull(saved.getSelectTime());
        verify(selectionCacheManager).clearStudentCache(STUDENT_ID, ROUND_ID);

        AjaxResult noPriority = service.enrollWithValidation(STUDENT_ID, TARGET_OFFERING, ROUND_ID);
        assertTrue(noPriority.isSuccess());
    }

    @Test
    @DisplayName("抽签：轮次缺失或状态不符返回软失败")
    void lotteryValidation() {
        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(null);
        Map<String, Object> missing = service.runLottery(ROUND_ID);
        assertEquals(Boolean.FALSE, missing.get("success"));
        assertTrue(missing.get("message").toString().contains("轮次不存在"));

        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(round("0"));
        Map<String, Object> wrongStatus = service.runLottery(ROUND_ID, 1L);
        assertEquals(Boolean.FALSE, wrongStatus.get("success"));
        assertTrue(wrongStatus.get("message").toString().contains("不允许抽签"));
    }

    @Test
    @DisplayName("抽签：无报名记录或报名列表为空时成功且统计为 0")
    void lotteryNoRecords() {
        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(round("1"));
        when(tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentList(any())).thenReturn(null);
        Map<String, Object> nullResult = service.runLottery(ROUND_ID);
        assertEquals(Boolean.TRUE, nullResult.get("success"));
        assertEquals(0, nullResult.get("lotteryCourses"));

        when(tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentList(any()))
                .thenReturn(Collections.emptyList());
        Map<String, Object> emptyResult = service.runLottery(ROUND_ID);
        assertEquals(0, emptyResult.get("failCount"));
        verify(tpmSelectionEnrollmentMapper, never()).batchUpdateLotteryResult(any(), any());
    }

    @Test
    @DisplayName("抽签：未超容量全部中签，落库并结束轮次")
    void lotteryUnderCapacity() {
        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(round("1"));
        TpmSelectionEnrollment e1 = enrollment(1L, TARGET_OFFERING, "1");
        TpmSelectionEnrollment e2 = enrollment(2L, TARGET_OFFERING, "1");
        when(tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentList(any()))
                .thenReturn(Arrays.asList(e1, e2));
        when(tpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId(TARGET_OFFERING))
                .thenReturn(offering(TARGET_OFFERING, 5, 2, 700L));
        List<int[]> progress = new ArrayList<>();
        LotteryProgressListener listener = (processed, total, admitted, rejected) ->
                progress.add(new int[] { processed, total, admitted, rejected });

        Map<String, Object> result = service.runLottery(ROUND_ID, 42L, listener);

        assertEquals(Boolean.TRUE, result.get("success"));
        assertEquals(0, result.get("lotteryCourses"));
        assertEquals(2, result.get("successCount"));
        assertEquals(0, result.get("failCount"));
        assertEquals(42L, result.get("seed"));
        assertEquals("1", e1.getLotteryResult());
        assertNull(e1.getWaitlistRank());
        assertFalse(progress.isEmpty());
        verify(tpmSelectionEnrollmentMapper).batchUpdateLotteryResult(any(), any());
        verify(tpmCourseOfferingMapper).recountEnrolled(any());

        ArgumentCaptor<TpmSelectionRound> roundCaptor = ArgumentCaptor.forClass(TpmSelectionRound.class);
        verify(tpmSelectionRoundMapper).updateTpmSelectionRound(roundCaptor.capture());
        assertEquals("2", roundCaptor.getValue().getRoundStatus());
        assertEquals(Long.valueOf(42L), roundCaptor.getValue().getLotterySeed());
        assertNotNull(roundCaptor.getValue().getLotteryTime());
    }

    @Test
    @DisplayName("抽签：超容量随机抽签写入候补排名")
    void lotteryOverCapacity() {
        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(round("1"));
        List<TpmSelectionEnrollment> enrollments = new ArrayList<>();
        for (long i = 1; i <= 3; i++) {
            enrollments.add(enrollment(i, TARGET_OFFERING, "1"));
        }
        when(tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentList(any())).thenReturn(enrollments);
        when(tpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId(TARGET_OFFERING))
                .thenReturn(offering(TARGET_OFFERING, 1, 3, 700L));

        Map<String, Object> result = service.runLottery(ROUND_ID, 7L);

        assertEquals(1, result.get("lotteryCourses"));
        assertEquals(1, result.get("successCount"));
        assertEquals(2, result.get("failCount"));
        long winners = enrollments.stream().filter(e -> "1".equals(e.getLotteryResult())).count();
        long losers = enrollments.stream().filter(e -> "2".equals(e.getLotteryResult())).count();
        assertEquals(1, winners);
        assertEquals(2, losers);
        assertTrue(enrollments.stream().filter(e -> "2".equals(e.getResultStatus()))
                .allMatch(e -> e.getWaitlistRank() != null));
    }

    @Test
    @DisplayName("抽签：weighted 模式按志愿排序，弹性扩容后不再超容量")
    void lotteryWeightedAndElastic() {
        TpmSelectionRound weighted = round("1");
        weighted.setLotteryMode("weighted");
        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(weighted);
        List<TpmSelectionEnrollment> enrollments = new ArrayList<>();
        TpmSelectionEnrollment first = enrollment(1L, TARGET_OFFERING, "1");
        first.setPriority(1);
        TpmSelectionEnrollment second = enrollment(2L, TARGET_OFFERING, "1");
        second.setPriority(1);
        TpmSelectionEnrollment third = enrollment(3L, TARGET_OFFERING, "1");
        third.setPriority(2);
        enrollments.add(second);
        enrollments.add(third);
        enrollments.add(first);
        enrollments.add(enrollment(4L, TARGET_OFFERING, "1"));
        when(tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentList(any())).thenReturn(enrollments);
        TpmCourseOffering elastic = offering(TARGET_OFFERING, 2, 4, 700L);
        elastic.setElasticEnabled("1");
        elastic.setElasticStep(2);
        elastic.setElasticMax(3);
        when(tpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId(TARGET_OFFERING)).thenReturn(elastic);

        Map<String, Object> result = service.runLottery(ROUND_ID, 9L);

        assertEquals(1, result.get("lotteryCourses"));
        assertEquals(3, result.get("successCount"));
        assertEquals(1, result.get("failCount"));
        assertEquals(Integer.valueOf(3), elastic.getMaxStudents());
        verify(tpmCourseOfferingMapper).updateTpmCourseOffering(elastic);
    }

    @Test
    @DisplayName("抽签：开课缺失的报名组被跳过，仍重算与结束轮次")
    void lotterySkipsMissingOffering() {
        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(round("1"));
        when(tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentList(any()))
                .thenReturn(Collections.singletonList(enrollment(1L, TARGET_OFFERING, "1")));
        when(tpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId(TARGET_OFFERING)).thenReturn(null);

        Map<String, Object> result = service.runLottery(ROUND_ID, 3L);

        assertEquals(Boolean.TRUE, result.get("success"));
        assertEquals(0, result.get("successCount"));
        verify(tpmSelectionEnrollmentMapper, never()).batchUpdateLotteryResult(any(), any());
        verify(tpmCourseOfferingMapper).recountEnrolled(any());
    }

    @Test
    @DisplayName("候补递补：开课缺失、无空位、无候补时直接返回")
    void promoteEarlyReturns() {
        when(tpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId(TARGET_OFFERING)).thenReturn(null);
        assertEquals(0, service.promoteWaitlist(TARGET_OFFERING).get("promoted"));

        when(tpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId(TARGET_OFFERING))
                .thenReturn(offering(TARGET_OFFERING, 5, 5, 700L));
        when(tpmSelectionEnrollmentMapper.countAdmittedByOffering(TARGET_OFFERING)).thenReturn(5);
        assertEquals(0, service.promoteWaitlist(TARGET_OFFERING).get("promoted"));

        when(tpmSelectionEnrollmentMapper.countAdmittedByOffering(TARGET_OFFERING)).thenReturn(3);
        when(tpmSelectionEnrollmentMapper.selectWaitlistByOffering(TARGET_OFFERING)).thenReturn(null);
        assertEquals(0, service.promoteWaitlist(TARGET_OFFERING).get("promoted"));

        when(tpmSelectionEnrollmentMapper.selectWaitlistByOffering(TARGET_OFFERING))
                .thenReturn(Collections.emptyList());
        assertTrue(service.promoteWaitlist(TARGET_OFFERING).get("message").toString().contains("无候补学生"));
    }

    @Test
    @DisplayName("候补递补：按空位数递补，占座失败或条件迁移失败即停止")
    void promoteWaitlistBranches() {
        when(tpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId(TARGET_OFFERING))
                .thenReturn(offering(TARGET_OFFERING, 5, 3, 700L));
        when(tpmSelectionEnrollmentMapper.countAdmittedByOffering(TARGET_OFFERING)).thenReturn(3);
        TpmSelectionEnrollment w1 = enrollment(11L, TARGET_OFFERING, "2");
        TpmSelectionEnrollment w2 = enrollment(12L, TARGET_OFFERING, "2");
        TpmSelectionEnrollment w3 = enrollment(13L, TARGET_OFFERING, "2");
        when(tpmSelectionEnrollmentMapper.selectWaitlistByOffering(TARGET_OFFERING))
                .thenReturn(Arrays.asList(w1, w2, w3));
        when(tpmCourseOfferingMapper.occupySeat(TARGET_OFFERING)).thenReturn(1);
        when(tpmSelectionEnrollmentMapper.promoteFromWaitlist(any(), any())).thenReturn(1);

        Map<String, Object> result = service.promoteWaitlist(TARGET_OFFERING);
        assertEquals(2, result.get("promoted"));
        assertEquals(5, result.get("admitted"));
        verify(selectionCacheManager, times(2)).clearStudentCache(STUDENT_ID, ROUND_ID);

        when(tpmSelectionEnrollmentMapper.selectWaitlistByOffering(TARGET_OFFERING))
                .thenReturn(Collections.singletonList(w1));
        when(tpmCourseOfferingMapper.occupySeat(TARGET_OFFERING)).thenReturn(0);
        assertEquals(0, service.promoteWaitlist(TARGET_OFFERING).get("promoted"));

        when(tpmCourseOfferingMapper.occupySeat(TARGET_OFFERING)).thenReturn(1);
        when(tpmSelectionEnrollmentMapper.promoteFromWaitlist(any(), any())).thenReturn(0);
        assertEquals(0, service.promoteWaitlist(TARGET_OFFERING).get("promoted"));
        verify(tpmCourseOfferingMapper, times(1)).releaseSeat(TARGET_OFFERING);
    }

    @Test
    @DisplayName("退课：记录/状态/轮次校验与条件迁移失败均拒绝")
    void dropValidation() {
        when(tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentByEnrollId(1L)).thenReturn(null);
        assertFalse(service.dropCourse(1L).isSuccess());

        when(tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentByEnrollId(1L))
                .thenReturn(enrollment(1L, TARGET_OFFERING, "2"));
        assertFalse(service.dropCourse(1L).isSuccess());

        when(tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentByEnrollId(1L))
                .thenReturn(enrollment(1L, TARGET_OFFERING, "1"));
        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(null);
        assertTrue(service.dropCourse(1L).get("msg").toString().contains("轮次不存在"));

        TpmSelectionEnrollment notLottery = enrollment(1L, TARGET_OFFERING, "1");
        notLottery.setLotteryResult("0");
        when(tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentByEnrollId(1L)).thenReturn(notLottery);
        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(round("2"));
        assertTrue(service.dropCourse(1L).get("msg").toString().contains("不允许退课"));

        TpmSelectionEnrollment lottery = enrollment(1L, TARGET_OFFERING, "1");
        lottery.setLotteryResult("1");
        when(tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentByEnrollId(1L)).thenReturn(lottery);
        when(tpmSelectionEnrollmentMapper.dropIfEnrolled(any(), any())).thenReturn(0);
        assertTrue(service.dropCourse(1L).get("msg").toString().contains("不允许退课"));
    }

    @Test
    @DisplayName("退课：成功释放名额并清缓存，抽签中签者触发候补递补")
    void dropSuccess() {
        TpmSelectionEnrollment lottery = enrollment(1L, TARGET_OFFERING, "1");
        lottery.setLotteryResult("1");
        when(tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentByEnrollId(1L)).thenReturn(lottery);
        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(round("2"));
        when(tpmSelectionEnrollmentMapper.dropIfEnrolled(any(), any())).thenReturn(1);

        AjaxResult result = service.dropCourse(1L);

        assertTrue(result.isSuccess());
        verify(tpmCourseOfferingMapper).releaseSeat(TARGET_OFFERING);
        verify(selectionCacheManager).clearStudentCache(STUDENT_ID, ROUND_ID);
        verify(tpmCourseOfferingMapper).selectTpmCourseOfferingByOfferingId(TARGET_OFFERING);
    }

    @Test
    @DisplayName("改选：记录/状态/目标/轮次与窗口校验")
    void swapValidation() {
        when(tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentByEnrollId(1L)).thenReturn(null);
        assertFalse(service.swapCourse(1L, TARGET_OFFERING).isSuccess());

        when(tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentByEnrollId(1L))
                .thenReturn(enrollment(1L, TARGET_OFFERING, "2"));
        assertFalse(service.swapCourse(1L, TARGET_OFFERING).isSuccess());

        TpmSelectionEnrollment enrollment = enrollment(1L, TARGET_OFFERING, "1");
        when(tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentByEnrollId(1L)).thenReturn(enrollment);
        assertTrue(service.swapCourse(1L, TARGET_OFFERING).get("msg").toString().contains("不同的目标课程"));
        assertTrue(service.swapCourse(1L, null).get("msg").toString().contains("不同的目标课程"));

        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(null);
        assertTrue(service.swapCourse(1L, 602L).get("msg").toString().contains("轮次不存在"));

        TpmSelectionRound closed = round("1");
        closed.setAllowDropAdjust("0");
        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(closed);
        assertTrue(service.swapCourse(1L, 602L).get("msg").toString().contains("未开放退改选"));

        TpmSelectionRound future = round("1");
        future.setAllowDropAdjust("1");
        future.setDropAdjustStart(new Date(System.currentTimeMillis() + 3600_000L));
        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(future);
        assertTrue(service.swapCourse(1L, 602L).get("msg").toString().contains("尚未开始"));

        TpmSelectionRound past = round("1");
        past.setAllowDropAdjust("1");
        past.setDropAdjustEnd(new Date(System.currentTimeMillis() - 3600_000L));
        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(past);
        assertTrue(service.swapCourse(1L, 602L).get("msg").toString().contains("已结束"));
    }

    @Test
    @DisplayName("改选：新课程冲突、名额占用失败与条件迁移失败均拒绝")
    void swapConflictAndSeatFailures() {
        TpmSelectionEnrollment enrollment = enrollment(1L, TARGET_OFFERING, "1");
        TpmSelectionRound round = round("1");
        round.setAllowDropAdjust("1");
        when(tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentByEnrollId(1L)).thenReturn(enrollment);
        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(round);

        when(tpmSelectionEnrollmentMapper.selectByStudentAndRound(STUDENT_ID, ROUND_ID))
                .thenReturn(Collections.singletonList(enrollment(1L, 602L, "1")));
        assertTrue(service.swapCourse(1L, 602L).get("msg").toString().contains("改选失败"));

        when(tpmSelectionEnrollmentMapper.selectByStudentAndRound(STUDENT_ID, ROUND_ID))
                .thenReturn(Collections.emptyList());
        when(tpmCourseOfferingMapper.occupySeat(602L)).thenReturn(0);
        when(tpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId(602L)).thenReturn(null);
        assertTrue(service.swapCourse(1L, 602L).get("msg").toString().contains("目标课程信息异常"));

        when(tpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId(602L))
                .thenReturn(offering(602L, 5, 4, 700L));
        assertTrue(service.swapCourse(1L, 602L).get("msg").toString().contains("目标课程已满"));
        verify(bizMetrics).recordOversell();

        when(tpmCourseOfferingMapper.occupySeat(602L)).thenReturn(1);
        when(tpmSelectionEnrollmentMapper.swapIfEnrolled(any(), any(), any(), any())).thenReturn(0);
        assertTrue(service.swapCourse(1L, 602L).get("msg").toString().contains("不允许改选"));
        verify(tpmCourseOfferingMapper).releaseSeat(602L);
    }

    @Test
    @DisplayName("改选：成功占用新名额、条件迁移并释放旧名额")
    void swapSuccess() {
        TpmSelectionEnrollment enrollment = enrollment(1L, TARGET_OFFERING, "1");
        TpmSelectionRound round = round("1");
        round.setAllowDropAdjust("1");
        when(tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentByEnrollId(1L)).thenReturn(enrollment);
        when(tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(ROUND_ID)).thenReturn(round);
        when(tpmSelectionEnrollmentMapper.selectByStudentAndRound(STUDENT_ID, ROUND_ID))
                .thenReturn(Collections.emptyList());
        when(tpmCourseOfferingMapper.occupySeat(602L)).thenReturn(1);
        when(tpmSelectionEnrollmentMapper.swapIfEnrolled(eq(1L), eq(TARGET_OFFERING), eq(602L), any()))
                .thenReturn(1);

        AjaxResult result = service.swapCourse(1L, 602L);

        assertTrue(result.isSuccess());
        verify(tpmCourseOfferingMapper).releaseSeat(TARGET_OFFERING);
        verify(selectionCacheManager).clearStudentCache(STUDENT_ID, ROUND_ID);
    }
}
