package com.yu.system.servicedesk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import com.yu.common.exception.ServiceException;
import com.yu.system.domain.SysServiceRating;
import com.yu.system.domain.SysTodo;
import com.yu.system.domain.SysTodoCompletedStat;
import com.yu.system.mapper.SysServiceRatingMapper;
import com.yu.system.notify.MessagePushedEvent;
import com.yu.system.service.impl.SysTodoServiceImpl;

/**
 * N3 一站式服务大厅：时效看板分档与超时催办的单元验证。
 *
 * @author N3
 */
@ExtendWith(MockitoExtension.class)
class ServiceDeskServiceTest
{
    private static final long HOUR = 3600_000L;

    @Mock
    private SysTodoServiceImpl sysTodoService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private SysServiceRatingMapper serviceRatingMapper;

    @Spy
    private ServiceItemCatalog catalog = new ServiceItemCatalog();

    @InjectMocks
    private ServiceDeskServiceImpl service;

    private SysTodo todo(String businessType, long createdAtMillis)
    {
        SysTodo t = new SysTodo();
        t.setTodoId(1L);
        t.setReceiverId(100L);
        t.setTitle(businessType + " 事项");
        t.setBusinessType(businessType);
        t.setCreateTime(new Date(createdAtMillis));
        return t;
    }

    @Test
    @DisplayName("时效看板-正常/临期/超时正确分档")
    void dashboard_bucketsAging()
    {
        long now = 1_700_000_000_000L;
        List<SysTodo> pending = new ArrayList<>();
        pending.add(todo("gradeReview", now - 30 * HOUR));  // SLA 24h -> OVERDUE
        pending.add(todo("gradeReview", now - 18 * HOUR));  // SLA 24h -> NEAR_DUE
        pending.add(todo("warningAssist", now - 10 * HOUR)); // SLA 120h -> NORMAL

        ServiceDashboardVo vo = service.computeDashboard(pending, now);

        assertEquals(3, vo.getTotalPending());
        assertEquals(1, vo.getOverdueCount());
        assertEquals(1, vo.getNearDueCount());
        assertEquals(1, vo.getNormalCount());

        ServiceDashboardVo.ItemStat gradeReview = vo.getItems().stream()
                .filter(i -> "gradeReview".equals(i.getCode())).findFirst().orElseThrow();
        assertEquals(2, gradeReview.getTotal());
        assertEquals(1, gradeReview.getOverdue());
        assertEquals(1, gradeReview.getNearDue());
    }

    @Test
    @DisplayName("未知 businessType 回落 OTHER 仍纳入统计")
    void dashboard_unknownFallsBack()
    {
        long now = 1_700_000_000_000L;
        List<SysTodo> pending = List.of(todo("someUnknownFlow", now - 100 * HOUR));

        ServiceDashboardVo vo = service.computeDashboard(pending, now);

        assertEquals(1, vo.getOverdueCount());
        assertEquals("OTHER", vo.getItems().get(0).getCode());
    }

    @Test
    @DisplayName("超时催办-仅对超期待办经事件通道下发提醒")
    void urgeOverdue_publishesForOverdueOnly()
    {
        when(sysTodoService.selectTodoList(any(SysTodo.class))).thenReturn(new ArrayList<>(List.of(
                todo("gradeReview", System.currentTimeMillis() - 30 * HOUR),  // 超时
                todo("gradeReview", System.currentTimeMillis() - 1 * HOUR)))); // 正常

        int urged = service.urgeOverdue();

        assertEquals(1, urged);
        verify(eventPublisher, times(1)).publishEvent(any(MessagePushedEvent.class));
    }

    @Test
    @DisplayName("空待办-看板与催办均为零，不触碰事件通道")
    void emptyPending_isSafe()
    {
        when(sysTodoService.selectTodoList(any(SysTodo.class))).thenReturn(new ArrayList<>());

        ServiceDashboardVo vo = service.dashboard();
        int urged = service.urgeOverdue();

        assertEquals(0, vo.getTotalPending());
        assertEquals(0, urged);
        assertEquals(0, mockingDetails(eventPublisher).getInvocations().size());
    }

    @Test
    @DisplayName("F6 看板-合并已办数量与平均办理时长（含未知事项回落 OTHER）")
    void dashboard_mergesCompletedStats()
    {
        long now = 1_700_000_000_000L;
        List<SysTodo> pending = new ArrayList<>();
        pending.add(todo("gradeReview", now - 1 * HOUR));

        SysTodoCompletedStat done = new SysTodoCompletedStat();
        done.setBusinessType("gradeReview");
        done.setCompletedCount(3);
        done.setTimedCount(2);
        done.setTotalSeconds(7200L);
        SysTodoCompletedStat other = new SysTodoCompletedStat();
        other.setBusinessType("unknownFlow");
        other.setCompletedCount(1);
        other.setTimedCount(1);
        other.setTotalSeconds(3600L);

        ServiceDashboardVo vo = service.computeDashboard(pending, List.of(done, other), now);

        assertEquals(4, vo.getCompletedCount());
        assertEquals(1.0D, vo.getAvgHandleHours(), 0.001D);
        ServiceDashboardVo.ItemStat grade = vo.getItems().stream()
                .filter(i -> "gradeReview".equals(i.getCode())).findFirst().orElseThrow();
        assertEquals(3, grade.getCompletedCount());
        assertEquals(1.0D, grade.getAvgHandleHours(), 0.001D);
        ServiceDashboardVo.ItemStat fallback = vo.getItems().stream()
                .filter(i -> "OTHER".equals(i.getCode())).findFirst().orElseThrow();
        assertEquals(1, fallback.getCompletedCount());
        assertEquals(1.0D, fallback.getAvgHandleHours(), 0.001D);
    }

    @Test
    @DisplayName("F6 好差评-仅接收人可评价本人已办结待办，成功后落库")
    void submitRating_success()
    {
        SysTodo todo = completedTodo();
        when(sysTodoService.selectTodoById(5L)).thenReturn(todo);
        when(serviceRatingMapper.selectByTodoAndRater(5L, 100L)).thenReturn(null);
        when(serviceRatingMapper.insertRating(any(SysServiceRating.class))).thenReturn(1);

        int rows = service.submitRating(5L, 5, "  办理很快  ", 100L, "zhangsan");

        assertEquals(1, rows);
        ArgumentCaptor<SysServiceRating> captor = ArgumentCaptor.forClass(SysServiceRating.class);
        verify(serviceRatingMapper).insertRating(captor.capture());
        SysServiceRating saved = captor.getValue();
        assertEquals(5L, saved.getTodoId());
        assertEquals("gradeReview", saved.getBusinessType());
        assertEquals(9L, saved.getBusinessId());
        assertEquals(100L, saved.getReceiverId());
        assertEquals(100L, saved.getRaterId());
        assertEquals(5, saved.getScore());
        assertEquals("办理很快", saved.getContent());
        assertEquals("zhangsan", saved.getCreateBy());
        assertTrue(saved.getCreateTime() != null);
    }

    @Test
    @DisplayName("F6 好差评-入参缺失或评分越界直接拒绝")
    void submitRating_rejectsInvalidScoreAndIds()
    {
        assertThrows(ServiceException.class, () -> service.submitRating(null, 5, null, 100L, "u"));
        assertThrows(ServiceException.class, () -> service.submitRating(5L, 5, null, null, "u"));
        assertThrows(ServiceException.class, () -> service.submitRating(5L, null, null, 100L, "u"));
        assertThrows(ServiceException.class, () -> service.submitRating(5L, 0, null, 100L, "u"));
        assertThrows(ServiceException.class, () -> service.submitRating(5L, 6, null, 100L, "u"));
    }

    @Test
    @DisplayName("F6 好差评-待办不存在、未办结或非本人待办均拒绝")
    void submitRating_rejectsMissingUnfinishedOrForeignTodo()
    {
        ServiceException missing = assertThrows(ServiceException.class,
                () -> service.submitRating(404L, 5, null, 100L, "u"));
        assertEquals("待办不存在或已被删除", missing.getMessage());

        SysTodo pendingTodo = completedTodo();
        pendingTodo.setStatus("0");
        when(sysTodoService.selectTodoById(6L)).thenReturn(pendingTodo);
        ServiceException unfinished = assertThrows(ServiceException.class,
                () -> service.submitRating(6L, 5, null, 100L, "u"));
        assertEquals("待办尚未办结，暂不可评价", unfinished.getMessage());

        SysTodo foreign = completedTodo();
        foreign.setTodoId(7L);
        when(sysTodoService.selectTodoById(7L)).thenReturn(foreign);
        ServiceException notOwner = assertThrows(ServiceException.class,
                () -> service.submitRating(7L, 5, null, 999L, "u"));
        assertEquals("仅待办接收人可评价该事项", notOwner.getMessage());
    }

    @Test
    @DisplayName("F6 好差评-重复评价与超长内容均拒绝")
    void submitRating_rejectsDuplicateAndTooLongContent()
    {
        SysTodo todo = completedTodo();
        when(sysTodoService.selectTodoById(5L)).thenReturn(todo);
        when(serviceRatingMapper.selectByTodoAndRater(5L, 100L)).thenReturn(new SysServiceRating());
        ServiceException duplicate = assertThrows(ServiceException.class,
                () -> service.submitRating(5L, 5, null, 100L, "u"));
        assertEquals("该待办已评价，请勿重复提交", duplicate.getMessage());

        when(serviceRatingMapper.selectByTodoAndRater(5L, 100L)).thenReturn(null);
        String longContent = "x".repeat(501);
        ServiceException tooLong = assertThrows(ServiceException.class,
                () -> service.submitRating(5L, 5, longContent, 100L, "u"));
        assertTrue(tooLong.getMessage().contains("500"));
    }

    @Test
    @DisplayName("F6 好差评统计-计算平均分与好评率，空表返回全零")
    void ratingStat_computesAverageAndGoodRate()
    {
        ServiceRatingStatVo raw = new ServiceRatingStatVo();
        raw.setTotal(4);
        raw.setGoodCount(3);
        raw.setTotalScore(17L);
        when(serviceRatingMapper.selectStat()).thenReturn(raw);

        ServiceRatingStatVo stat = service.ratingStat();

        assertEquals(4, stat.getTotal());
        assertEquals(4.25D, stat.getAvgScore(), 0.001D);
        assertEquals(75.0D, stat.getGoodRate(), 0.001D);

        when(serviceRatingMapper.selectStat()).thenReturn(null);
        ServiceRatingStatVo empty = service.ratingStat();
        assertEquals(0, empty.getTotal());
        assertEquals(0D, empty.getAvgScore(), 0.001D);
        assertEquals(0D, empty.getGoodRate(), 0.001D);
    }

    private SysTodo completedTodo()
    {
        SysTodo t = new SysTodo();
        t.setTodoId(5L);
        t.setReceiverId(100L);
        t.setBusinessType("gradeReview");
        t.setBusinessId(9L);
        t.setStatus("1");
        t.setCreateTime(new Date(1_700_000_000_000L));
        t.setCompleteTime(new Date(1_700_000_003_600L));
        return t;
    }
}
