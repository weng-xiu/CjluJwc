package com.yu.sam.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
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
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.exception.ServiceException;
import com.yu.sam.domain.SamStudent;
import com.yu.sam.domain.SamThesis;
import com.yu.sam.domain.SamThesisProcess;
import com.yu.sam.domain.SamThesisTopic;
import com.yu.sam.mapper.SamStudentMapper;
import com.yu.sam.mapper.SamThesisMapper;
import com.yu.sam.mapper.SamThesisProcessMapper;
import com.yu.sam.mapper.SamThesisTopicMapper;
import com.yu.sam.service.impl.SamThesisServiceImpl;
import com.yu.system.domain.SysMessage;
import com.yu.system.domain.SysTodo;
import com.yu.system.notify.MessagePushedEvent;
import com.yu.system.notify.TodoPushedEvent;
import com.yu.system.service.impl.SysMessageServiceImpl;
import com.yu.system.service.impl.SysTodoServiceImpl;
import com.yu.system.service.impl.SysUserServiceImpl;

/**
 * 毕业论文全过程服务单元测试（G5 覆盖率爬坡）。
 *
 * <p>纯 Mockito 隔离 Mapper 与消息/待办服务，覆盖选题、提交、审核、查重、归档、抽检
 * 六条动作链路的状态机与越界分支；不启动 Spring、不连数据库。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SamThesisServiceImplTest {

    private static final Long THESIS_ID = 100L;
    private static final Long STUDENT_ID = 200L;
    private static final Long RECEIVER_ID = 9L;

    @Mock
    private SamThesisMapper samThesisMapper;

    @Mock
    private SamThesisProcessMapper samThesisProcessMapper;

    @Mock
    private SamThesisTopicMapper samThesisTopicMapper;

    @Mock
    private SamStudentMapper samStudentMapper;

    @Mock
    private SysMessageServiceImpl sysMessageService;

    @Mock
    private SysTodoServiceImpl sysTodoService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private SysUserServiceImpl sysUserService;

    @InjectMocks
    private SamThesisServiceImpl service;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "checkRateLimit", 30.0);
        when(sysUserService.selectUserByUserName(anyString())).thenReturn(user(RECEIVER_ID, "operator", "操作员"));
        when(samThesisMapper.insertSamThesis(any())).thenReturn(1);
        when(samThesisMapper.updateSamThesis(any())).thenReturn(1);
        when(samThesisProcessMapper.insertSamThesisProcess(any())).thenReturn(1);
    }

    private SysUser user(Long id, String userName, String nickName) {
        SysUser user = new SysUser();
        user.setUserId(id);
        user.setUserName(userName);
        user.setNickName(nickName);
        return user;
    }

    private SamThesis thesis(String stage, String status) {
        SamThesis thesis = new SamThesis();
        thesis.setThesisId(THESIS_ID);
        thesis.setStudentId(STUDENT_ID);
        thesis.setTopicName("论文A");
        thesis.setCurrentStage(stage);
        thesis.setStageStatus(status);
        thesis.setAdvisor("teacher1");
        thesis.setCheckPass("1");
        thesis.setCreateBy("student1");
        return thesis;
    }

    private SamThesisTopic topic(String name) {
        SamThesisTopic topic = new SamThesisTopic();
        topic.setTopicId(5L);
        topic.setTopicName(name);
        topic.setPlanYear("2026");
        topic.setStatus("1");
        topic.setAdvisor("t1");
        topic.setAdvisorName("教师一");
        return topic;
    }

    @Test
    @DisplayName("详情：档案不存在不查过程；存在则装配过程轴")
    void selectDetailWithProcess() {
        when(samThesisMapper.selectSamThesisByThesisId(1L)).thenReturn(null);
        assertNull(service.selectDetailWithProcess(1L));
        verify(samThesisProcessMapper, never()).selectByThesisId(any());

        when(samThesisMapper.selectSamThesisByThesisId(2L)).thenReturn(thesis("2", "0"));
        when(samThesisProcessMapper.selectByThesisId(2L)).thenReturn(Collections.singletonList(new SamThesisProcess()));
        assertNotNull(service.selectDetailWithProcess(2L).getProcesses());
    }

    @Test
    @DisplayName("查询委托与统计汇总：直通 Mapper 并带出查重阈值")
    void delegatesAndStatSummary() {
        SamThesis query = new SamThesis();
        when(samThesisMapper.selectSamThesisList(query)).thenReturn(Collections.singletonList(thesis("2", "0")));
        when(samThesisMapper.selectSamThesisByThesisId(THESIS_ID)).thenReturn(thesis("2", "0"));
        when(samThesisMapper.selectByStudentAndYear(STUDENT_ID, "2026")).thenReturn(thesis("2", "0"));
        when(samThesisMapper.selectLatestByStudentId(STUDENT_ID)).thenReturn(thesis("2", "0"));
        when(samThesisProcessMapper.selectByThesisId(THESIS_ID)).thenReturn(Collections.emptyList());
        when(samThesisMapper.statSummary(query)).thenReturn(Collections.singletonMap("total", 1));
        when(samThesisMapper.statByStage(query)).thenReturn(Collections.singletonList(Collections.singletonMap("stage", "2")));

        assertEquals(1, service.selectSamThesisList(query).size());
        assertNotNull(service.selectSamThesisByThesisId(THESIS_ID));
        assertNotNull(service.selectByStudentAndYear(STUDENT_ID, "2026"));
        assertNotNull(service.selectLatestByStudentId(STUDENT_ID));
        assertTrue(service.selectProcessByThesisId(THESIS_ID).isEmpty());

        Map<String, Object> summary = service.statSummary(query);
        assertNotNull(summary.get("summary"));
        assertNotNull(summary.get("stages"));
        assertEquals(30.0, summary.get("checkRateLimit"));
    }

    @Test
    @DisplayName("建档：学生/届别为空、重复建档、选题不存在或无题目均拒绝")
    void insertThesisValidation() {
        SamThesis empty = new SamThesis();
        empty.setPlanYear("2026");
        assertThrows(ServiceException.class, () -> service.insertSamThesis(empty));

        SamThesis noYear = new SamThesis();
        noYear.setStudentId(STUDENT_ID);
        assertThrows(ServiceException.class, () -> service.insertSamThesis(noYear));

        SamThesis duplicate = new SamThesis();
        duplicate.setStudentId(STUDENT_ID);
        duplicate.setPlanYear("2026");
        when(samThesisMapper.selectByStudentAndYear(STUDENT_ID, "2026")).thenReturn(thesis("2", "0"));
        assertThrows(ServiceException.class, () -> service.insertSamThesis(duplicate));

        SamThesis missingTopic = new SamThesis();
        missingTopic.setStudentId(STUDENT_ID);
        missingTopic.setPlanYear("2027");
        missingTopic.setTopicId(5L);
        when(samThesisTopicMapper.selectSamThesisTopicByTopicId(5L)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.insertSamThesis(missingTopic));

        SamThesis noTitle = new SamThesis();
        noTitle.setStudentId(STUDENT_ID);
        noTitle.setPlanYear("2028");
        assertThrows(ServiceException.class, () -> service.insertSamThesis(noTitle));
    }

    @Test
    @DisplayName("建档：选题名额已满拒绝；成功时回填题目/教师并写默认状态与留痕")
    void insertThesisSuccessAndTopicFull() {
        SamThesis full = new SamThesis();
        full.setStudentId(STUDENT_ID);
        full.setPlanYear("2026");
        full.setTopicId(5L);
        when(samThesisTopicMapper.selectSamThesisTopicByTopicId(5L)).thenReturn(topic("题目A"));
        when(samThesisTopicMapper.occupyTopic(5L)).thenReturn(0);
        assertThrows(ServiceException.class, () -> service.insertSamThesis(full));

        SamThesis thesis = new SamThesis();
        thesis.setStudentId(STUDENT_ID);
        thesis.setPlanYear("2026");
        thesis.setTopicId(5L);
        thesis.setCreateBy("admin");
        when(samThesisTopicMapper.occupyTopic(5L)).thenReturn(1);
        when(samThesisMapper.selectByStudentAndYear(STUDENT_ID, "2026")).thenReturn(null);

        assertEquals(1, service.insertSamThesis(thesis));
        ArgumentCaptor<SamThesis> captor = ArgumentCaptor.forClass(SamThesis.class);
        verify(samThesisMapper).insertSamThesis(captor.capture());
        SamThesis saved = captor.getValue();
        assertEquals("题目A", saved.getTopicName());
        assertEquals("t1", saved.getAdvisor());
        assertEquals("教师一", saved.getAdvisorName());
        assertEquals(SamThesisServiceImpl.STAGE_PROPOSAL, saved.getCurrentStage());
        assertEquals(SamThesisServiceImpl.ST_PENDING, saved.getStageStatus());
        assertEquals("0", saved.getIsQualified());
        assertEquals("0", saved.getSampleStatus());
        assertEquals("0", saved.getStatus());
        assertNotNull(saved.getCreateTime());

        ArgumentCaptor<SamThesisProcess> processCaptor = ArgumentCaptor.forClass(SamThesisProcess.class);
        verify(samThesisProcessMapper).insertSamThesisProcess(processCaptor.capture());
        assertEquals("论文建档", processCaptor.getValue().getTitle());
        assertEquals("1", processCaptor.getValue().getResult());
        assertEquals("操作员", processCaptor.getValue().getOperatorName());
    }

    @Test
    @DisplayName("修改：档案不存在拒绝；存在则刷新更新时间")
    void updateThesis() {
        when(samThesisMapper.selectSamThesisByThesisId(THESIS_ID)).thenReturn(null);
        SamThesis missing = new SamThesis();
        missing.setThesisId(THESIS_ID);
        assertThrows(ServiceException.class, () -> service.updateSamThesis(missing));

        when(samThesisMapper.selectSamThesisByThesisId(THESIS_ID)).thenReturn(thesis("2", "0"));
        SamThesis update = new SamThesis();
        update.setThesisId(THESIS_ID);
        assertEquals(1, service.updateSamThesis(update));
        assertNotNull(update.getUpdateTime());
    }

    @Test
    @DisplayName("删除：空数组直接返回；非空释放选题名额并删过程与档案")
    void deleteThesis() {
        assertEquals(0, service.deleteSamThesisByThesisIds(new Long[0]));
        assertEquals(0, service.deleteSamThesisByThesisIds(null));

        SamThesis withTopic = thesis("2", "0");
        withTopic.setTopicId(5L);
        SamThesis withoutTopic = thesis("2", "0");
        when(samThesisMapper.selectSamThesisByThesisId(THESIS_ID)).thenReturn(withTopic);
        when(samThesisMapper.selectSamThesisByThesisId(101L)).thenReturn(withoutTopic);
        when(samThesisMapper.deleteSamThesisByThesisIds(any())).thenReturn(2);

        assertEquals(2, service.deleteSamThesisByThesisIds(new Long[] { THESIS_ID, 101L }));
        verify(samThesisTopicMapper, times(1)).releaseTopic(5L);
        verify(samThesisProcessMapper).deleteByThesisIds(any());
    }

    @Test
    @DisplayName("学生选题：学籍/题目缺失、未开放、已选题、名额已满逐项拒绝")
    void chooseTopicValidation() {
        when(samStudentMapper.selectSamStudentByStudentId(STUDENT_ID)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.chooseTopic(STUDENT_ID, 5L, "student1"));

        when(samStudentMapper.selectSamStudentByStudentId(STUDENT_ID)).thenReturn(new SamStudent());
        when(samThesisTopicMapper.selectSamThesisTopicByTopicId(5L)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.chooseTopic(STUDENT_ID, 5L, "student1"));

        SamThesisTopic closed = topic("题目A");
        closed.setStatus("0");
        when(samThesisTopicMapper.selectSamThesisTopicByTopicId(5L)).thenReturn(closed);
        assertThrows(ServiceException.class, () -> service.chooseTopic(STUDENT_ID, 5L, "student1"));

        when(samThesisTopicMapper.selectSamThesisTopicByTopicId(5L)).thenReturn(topic("题目A"));
        when(samThesisMapper.selectByStudentAndYear(STUDENT_ID, "2026")).thenReturn(thesis("2", "0"));
        assertThrows(ServiceException.class, () -> service.chooseTopic(STUDENT_ID, 5L, "student1"));

        when(samThesisMapper.selectByStudentAndYear(STUDENT_ID, "2026")).thenReturn(null);
        when(samThesisTopicMapper.occupyTopic(5L)).thenReturn(0);
        assertThrows(ServiceException.class, () -> service.chooseTopic(STUDENT_ID, 5L, "student1"));
    }

    @Test
    @DisplayName("学生选题：成功建档、写开题留痕并推送站内消息")
    void chooseTopicSuccess() {
        when(samStudentMapper.selectSamStudentByStudentId(STUDENT_ID)).thenReturn(new SamStudent());
        when(samThesisTopicMapper.selectSamThesisTopicByTopicId(5L)).thenReturn(topic("题目A"));
        when(samThesisMapper.selectByStudentAndYear(STUDENT_ID, "2026")).thenReturn(null);
        when(samThesisTopicMapper.occupyTopic(5L)).thenReturn(1);

        SamThesis result = service.chooseTopic(STUDENT_ID, 5L, "student1");

        assertEquals("题目A", result.getTopicName());
        assertEquals(SamThesisServiceImpl.STAGE_PROPOSAL, result.getCurrentStage());
        assertEquals("0", result.getIsQualified());
        verify(samThesisMapper).insertSamThesis(result);
        ArgumentCaptor<SamThesisProcess> processCaptor = ArgumentCaptor.forClass(SamThesisProcess.class);
        verify(samThesisProcessMapper).insertSamThesisProcess(processCaptor.capture());
        assertEquals("选题确认", processCaptor.getValue().getTitle());
        verify(eventPublisher).publishEvent(any(MessagePushedEvent.class));
        verify(eventPublisher, never()).publishEvent(any(TodoPushedEvent.class));
    }

    @Test
    @DisplayName("提交材料：环节不符、非学生环节、重复提交、空内容均拒绝")
    void submitStageValidation() {
        when(samThesisMapper.selectSamThesisByThesisId(THESIS_ID)).thenReturn(thesis("2", "0"));
        assertThrows(ServiceException.class,
                () -> service.submitStage(THESIS_ID, "3", null, "内容", null, "student1"));

        when(samThesisMapper.selectSamThesisByThesisId(THESIS_ID)).thenReturn(thesis("4", "0"));
        assertThrows(ServiceException.class,
                () -> service.submitStage(THESIS_ID, "4", null, "内容", null, "student1"));

        SamThesis auditing = thesis("2", "1");
        when(samThesisMapper.selectSamThesisByThesisId(THESIS_ID)).thenReturn(auditing);
        assertThrows(ServiceException.class,
                () -> service.submitStage(THESIS_ID, "2", null, "内容", null, "student1"));

        when(samThesisMapper.selectSamThesisByThesisId(THESIS_ID)).thenReturn(thesis("2", "0"));
        assertThrows(ServiceException.class,
                () -> service.submitStage(THESIS_ID, "2", null, "  ", null, "student1"));

        when(samThesisMapper.selectSamThesisByThesisId(THESIS_ID)).thenReturn(thesis("x", "0"));
        assertThrows(ServiceException.class,
                () -> service.submitStage(THESIS_ID, "x", null, "内容", null, "student1"));
    }

    @Test
    @DisplayName("提交材料：成功置待审核，写 submit 留痕并推送待办+消息")
    void submitStageSuccess() {
        when(samThesisMapper.selectSamThesisByThesisId(THESIS_ID)).thenReturn(thesis("2", "0"));

        int rows = service.submitStage(THESIS_ID, "2", null, "已完成初稿", "proposal.pdf", "student1");

        assertEquals(1, rows);
        ArgumentCaptor<SamThesis> updateCaptor = ArgumentCaptor.forClass(SamThesis.class);
        verify(samThesisMapper).updateSamThesis(updateCaptor.capture());
        assertEquals(SamThesisServiceImpl.ST_AUDITING, updateCaptor.getValue().getStageStatus());

        ArgumentCaptor<SamThesisProcess> processCaptor = ArgumentCaptor.forClass(SamThesisProcess.class);
        verify(samThesisProcessMapper).insertSamThesisProcess(processCaptor.capture());
        assertEquals("submit", processCaptor.getValue().getAction());
        assertEquals("2", processCaptor.getValue().getResult());
        assertEquals("proposal.pdf", processCaptor.getValue().getAttachment());

        verify(eventPublisher).publishEvent(any(TodoPushedEvent.class));
        verify(eventPublisher).publishEvent(any(MessagePushedEvent.class));
    }

    @Test
    @DisplayName("提交材料：指导教师为空时不推送消息，操作人为空不留昵称但仍落痕迹")
    void submitStageWithoutAdvisorAndOperator() {
        SamThesis noAdvisor = thesis("2", "0");
        noAdvisor.setAdvisor(null);
        when(samThesisMapper.selectSamThesisByThesisId(THESIS_ID)).thenReturn(noAdvisor);

        service.submitStage(THESIS_ID, "2", "开题报告", "内容", null, null);

        verify(eventPublisher, never()).publishEvent(any());
        ArgumentCaptor<SamThesisProcess> processCaptor = ArgumentCaptor.forClass(SamThesisProcess.class);
        verify(samThesisProcessMapper).insertSamThesisProcess(processCaptor.capture());
        assertNull(processCaptor.getValue().getOperatorName());
    }

    @Test
    @DisplayName("审核：环节不符、非待审核、归档环节均拒绝")
    void auditStageValidation() {
        when(samThesisMapper.selectSamThesisByThesisId(THESIS_ID)).thenReturn(thesis("2", "1"));
        assertThrows(ServiceException.class,
                () -> service.auditStage(THESIS_ID, "3", true, null, null, "teacher1"));

        when(samThesisMapper.selectSamThesisByThesisId(THESIS_ID)).thenReturn(thesis("2", "0"));
        assertThrows(ServiceException.class,
                () -> service.auditStage(THESIS_ID, "2", true, null, null, "teacher1"));

        when(samThesisMapper.selectSamThesisByThesisId(THESIS_ID)).thenReturn(thesis("6", "1"));
        assertThrows(ServiceException.class,
                () -> service.auditStage(THESIS_ID, "6", true, null, null, "teacher1"));

        when(samThesisMapper.selectSamThesisByThesisId(null)).thenReturn(null);
        assertThrows(ServiceException.class,
                () -> service.auditStage(null, "2", true, null, null, "teacher1"));
    }

    @Test
    @DisplayName("审核通过：推进下一环节、核销待办并通知学生")
    void auditStagePass() {
        when(samThesisMapper.selectSamThesisByThesisId(THESIS_ID)).thenReturn(thesis("2", "1"));
        SysTodo match = new SysTodo();
        match.setTodoId(7L);
        match.setBusinessType("thesisStage");
        match.setBusinessId(THESIS_ID);
        SysTodo other = new SysTodo();
        other.setTodoId(8L);
        other.setBusinessType("other");
        other.setBusinessId(THESIS_ID);
        when(sysTodoService.selectTodoList(any())).thenReturn(Arrays.asList(match, other));

        int rows = service.auditStage(THESIS_ID, "2", true, null, null, "teacher1");

        assertEquals(1, rows);
        ArgumentCaptor<SamThesis> updateCaptor = ArgumentCaptor.forClass(SamThesis.class);
        verify(samThesisMapper).updateSamThesis(updateCaptor.capture());
        assertEquals(SamThesisServiceImpl.STAGE_MIDTERM, updateCaptor.getValue().getCurrentStage());
        assertEquals(SamThesisServiceImpl.ST_PENDING, updateCaptor.getValue().getStageStatus());
        verify(sysTodoService).completeTodo(7L, RECEIVER_ID);
        verify(sysTodoService, never()).completeTodo(eq(8L), anyLong());
        verify(eventPublisher).publishEvent(any(MessagePushedEvent.class));
    }

    @Test
    @DisplayName("审核通过：答辩环节写入答辩成绩；未知环节按归档兜底")
    void auditStageDefenseAndUnknownStage() {
        when(samThesisMapper.selectSamThesisByThesisId(THESIS_ID)).thenReturn(thesis("5", "1"));
        service.auditStage(THESIS_ID, "5", true, 88.5, null, "teacher1");
        ArgumentCaptor<SamThesis> defenseCaptor = ArgumentCaptor.forClass(SamThesis.class);
        verify(samThesisMapper).updateSamThesis(defenseCaptor.capture());
        assertEquals(88.5, defenseCaptor.getValue().getDefenseScore());
        assertEquals(SamThesisServiceImpl.STAGE_ARCHIVE, defenseCaptor.getValue().getCurrentStage());

        when(samThesisMapper.selectSamThesisByThesisId(THESIS_ID)).thenReturn(thesis("x", "1"));
        service.auditStage(THESIS_ID, "x", true, null, null, "teacher1");
        ArgumentCaptor<SamThesis> unknownCaptor = ArgumentCaptor.forClass(SamThesis.class);
        verify(samThesisMapper, times(2)).updateSamThesis(unknownCaptor.capture());
        assertEquals(SamThesisServiceImpl.STAGE_ARCHIVE, unknownCaptor.getAllValues().get(1).getCurrentStage());
    }

    @Test
    @DisplayName("审核退回：置已退回、使用兜底意见并吞掉待办查询异常")
    void auditStageRejectAndTodoFailure() {
        when(samThesisMapper.selectSamThesisByThesisId(THESIS_ID)).thenReturn(thesis("3", "1"));
        when(sysTodoService.selectTodoList(any())).thenThrow(new RuntimeException("db down"));

        int rows = service.auditStage(THESIS_ID, "3", false, null, null, "teacher1");

        assertEquals(1, rows);
        ArgumentCaptor<SamThesis> updateCaptor = ArgumentCaptor.forClass(SamThesis.class);
        verify(samThesisMapper).updateSamThesis(updateCaptor.capture());
        assertEquals(SamThesisServiceImpl.ST_REJECTED, updateCaptor.getValue().getStageStatus());
        assertNull(updateCaptor.getValue().getCurrentStage());
        ArgumentCaptor<MessagePushedEvent> eventCaptor = ArgumentCaptor.forClass(MessagePushedEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        assertTrue(eventCaptor.getValue().getMessage().getContent().contains("请按审核意见修改后重新提交"));
    }

    @Test
    @DisplayName("查重登记：环节不符与非法重复率拒绝")
    void recordCheckValidation() {
        when(samThesisMapper.selectSamThesisByThesisId(THESIS_ID)).thenReturn(thesis("5", "1"));
        assertThrows(ServiceException.class,
                () -> service.recordCheck(THESIS_ID, 10.0, null, null, "teacher1"));

        when(samThesisMapper.selectSamThesisByThesisId(THESIS_ID)).thenReturn(thesis("4", "1"));
        assertThrows(ServiceException.class,
                () -> service.recordCheck(THESIS_ID, null, null, null, "teacher1"));
        assertThrows(ServiceException.class,
                () -> service.recordCheck(THESIS_ID, -0.1, null, null, "teacher1"));
        assertThrows(ServiceException.class,
                () -> service.recordCheck(THESIS_ID, 100.1, null, null, "teacher1"));
    }

    @Test
    @DisplayName("查重达标：进入答辩环节并给师生各推一条消息")
    void recordCheckPass() {
        when(samThesisMapper.selectSamThesisByThesisId(THESIS_ID)).thenReturn(thesis("4", "1"));

        int rows = service.recordCheck(THESIS_ID, 30.0, "check.pdf", null, "teacher1");

        assertEquals(1, rows);
        ArgumentCaptor<SamThesis> captor = ArgumentCaptor.forClass(SamThesis.class);
        verify(samThesisMapper).updateSamThesis(captor.capture());
        assertEquals("1", captor.getValue().getCheckPass());
        assertEquals(SamThesisServiceImpl.STAGE_DEFENSE, captor.getValue().getCurrentStage());
        assertEquals(SamThesisServiceImpl.ST_PENDING, captor.getValue().getStageStatus());
        verify(eventPublisher, times(2)).publishEvent(any(MessagePushedEvent.class));
    }

    @Test
    @DisplayName("查重不达标：留在查重环节并置已退回")
    void recordCheckFail() {
        when(samThesisMapper.selectSamThesisByThesisId(THESIS_ID)).thenReturn(thesis("4", "1"));

        service.recordCheck(THESIS_ID, 30.1, null, "请降重", "teacher1");

        ArgumentCaptor<SamThesis> captor = ArgumentCaptor.forClass(SamThesis.class);
        verify(samThesisMapper).updateSamThesis(captor.capture());
        assertEquals("0", captor.getValue().getCheckPass());
        assertEquals(SamThesisServiceImpl.STAGE_CHECK, captor.getValue().getCurrentStage());
        assertEquals(SamThesisServiceImpl.ST_REJECTED, captor.getValue().getStageStatus());
    }

    @Test
    @DisplayName("成绩归档：环节不符与非法分数拒绝")
    void archiveGradeValidation() {
        when(samThesisMapper.selectSamThesisByThesisId(THESIS_ID)).thenReturn(thesis("5", "1"));
        assertThrows(ServiceException.class,
                () -> service.archiveGrade(THESIS_ID, 80.0, null, null, "teacher1"));

        when(samThesisMapper.selectSamThesisByThesisId(THESIS_ID)).thenReturn(thesis("6", "1"));
        assertThrows(ServiceException.class,
                () -> service.archiveGrade(THESIS_ID, null, null, null, "teacher1"));
        assertThrows(ServiceException.class,
                () -> service.archiveGrade(THESIS_ID, -1.0, null, null, "teacher1"));
        assertThrows(ServiceException.class,
                () -> service.archiveGrade(THESIS_ID, 101.0, null, null, "teacher1"));
    }

    @Test
    @DisplayName("成绩归档：分数折算五档等级，查重与及格共同决定合格结论")
    void archiveGradeLevels() {
        when(samThesisMapper.selectSamThesisByThesisId(THESIS_ID)).thenReturn(thesis("6", "2"));
        double[] scores = { 90.0, 85.0, 75.0, 65.0, 55.0 };
        String[] levels = { "0", "1", "2", "3", "4" };
        for (int i = 0; i < scores.length; i++) {
            service.archiveGrade(THESIS_ID, scores[i], 80.0, null, "teacher1");
            ArgumentCaptor<SamThesis> captor = ArgumentCaptor.forClass(SamThesis.class);
            verify(samThesisMapper, times(i + 1)).updateSamThesis(captor.capture());
            SamThesis update = captor.getAllValues().get(i);
            assertEquals(levels[i], update.getGradeLevel());
            assertEquals(scores[i] >= 60 ? "1" : "0", update.getIsQualified());
            assertEquals(SamThesisServiceImpl.ST_PASSED, update.getStageStatus());
            assertNotNull(update.getArchiveTime());
        }

        SamThesis unqualified = thesis("6", "2");
        unqualified.setCheckPass("0");
        when(samThesisMapper.selectSamThesisByThesisId(THESIS_ID)).thenReturn(unqualified);
        service.archiveGrade(THESIS_ID, 80.0, null, null, "teacher1");
        ArgumentCaptor<SamThesis> captor = ArgumentCaptor.forClass(SamThesis.class);
        verify(samThesisMapper, times(6)).updateSamThesis(captor.capture());
        assertEquals("0", captor.getValue().getIsQualified());
    }

    @Test
    @DisplayName("抽检：非法状态拒绝；送检/合格不撤结论，不合格撤回合格")
    void markSample() {
        when(samThesisMapper.selectSamThesisByThesisId(THESIS_ID)).thenReturn(thesis("6", "2"));
        assertThrows(ServiceException.class, () -> service.markSample(THESIS_ID, "0", null, "teacher1"));

        service.markSample(THESIS_ID, "1", null, "teacher1");
        ArgumentCaptor<SamThesis> first = ArgumentCaptor.forClass(SamThesis.class);
        verify(samThesisMapper).updateSamThesis(first.capture());
        assertNull(first.getValue().getIsQualified());
        ArgumentCaptor<SamThesisProcess> processCaptor = ArgumentCaptor.forClass(SamThesisProcess.class);
        verify(samThesisProcessMapper).insertSamThesisProcess(processCaptor.capture());
        assertEquals("抽检状态：已送抽检", processCaptor.getValue().getContent());
        assertEquals("1", processCaptor.getValue().getResult());

        service.markSample(THESIS_ID, "3", "不合格", "teacher1");
        ArgumentCaptor<SamThesis> third = ArgumentCaptor.forClass(SamThesis.class);
        verify(samThesisMapper, times(2)).updateSamThesis(third.capture());
        assertEquals("0", third.getValue().getIsQualified());
        assertEquals("3", third.getValue().getSampleStatus());
        ArgumentCaptor<SamThesisProcess> failProcess = ArgumentCaptor.forClass(SamThesisProcess.class);
        verify(samThesisProcessMapper, times(2)).insertSamThesisProcess(failProcess.capture());
        assertEquals("0", failProcess.getAllValues().get(1).getResult());
    }

    @Test
    @DisplayName("消息推送异常被吞掉，不影响主流程返回")
    void notifyFailureDoesNotBreakFlow() {
        when(samThesisMapper.selectSamThesisByThesisId(THESIS_ID)).thenReturn(thesis("2", "0"));
        doThrow(new RuntimeException("mq down")).when(eventPublisher).publishEvent(any(Object.class));

        assertEquals(1, service.submitStage(THESIS_ID, "2", null, "内容", null, "student1"));
    }

    @Test
    @DisplayName("学生登录名回退：无 user_id 用学号，用户不存在也用学号，存在则用登录名")
    void studentLoginNameFallback() {
        SamThesis noAdvisor = thesis("4", "1");
        noAdvisor.setAdvisor(null);
        when(samThesisMapper.selectSamThesisByThesisId(THESIS_ID)).thenReturn(noAdvisor);

        SamStudent noUser = new SamStudent();
        noUser.setStudentId(STUDENT_ID);
        noUser.setStudentNo("S001");
        when(samStudentMapper.selectSamStudentByStudentId(STUDENT_ID)).thenReturn(noUser);
        service.recordCheck(THESIS_ID, 10.0, null, null, "teacher1");

        SamStudent userMissing = new SamStudent();
        userMissing.setStudentId(STUDENT_ID);
        userMissing.setStudentNo("S002");
        userMissing.setUserId(77L);
        when(samStudentMapper.selectSamStudentByStudentId(STUDENT_ID)).thenReturn(userMissing);
        when(sysUserService.selectUserById(77L)).thenReturn(null);
        service.recordCheck(THESIS_ID, 10.0, null, null, "teacher1");

        SamStudent withUser = new SamStudent();
        withUser.setStudentId(STUDENT_ID);
        withUser.setStudentNo("S003");
        withUser.setUserId(78L);
        when(samStudentMapper.selectSamStudentByStudentId(STUDENT_ID)).thenReturn(withUser);
        when(sysUserService.selectUserById(78L)).thenReturn(user(12L, "stu-login", "学生"));
        service.recordCheck(THESIS_ID, 10.0, null, null, "teacher1");

        verify(eventPublisher, times(3)).publishEvent(any(MessagePushedEvent.class));
    }
}
