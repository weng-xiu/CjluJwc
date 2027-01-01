package com.yu.dis.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.dis.domain.DisQualityTicket;
import com.yu.dis.domain.DisSyncTask;
import com.yu.dis.mapper.DisQualityTicketMapper;
import com.yu.dis.service.impl.DisSyncTaskServiceImpl;

/**
 * 质量异常工单服务测试（G5 覆盖率爬坡 · V6.40 · yu-dis）。
 *
 * <p>异常见单口径直接影响运维待办量，锁定：① 新增补默认状态/删除标记与创建时间，解决时自动回填解决时间；
 * ② 异常检测只对「有执行量且失败率达阈值」的任务生成工单，同任务同类型未关闭工单幂等去重；
 * ③ 严重程度按 50%/30% 分档；④ 空任务与零执行量不生成工单；⑤ 失败率保留两位小数。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DisQualityTicketServiceImplTest
{
    @Mock
    private DisQualityTicketMapper disQualityTicketMapper;

    @Mock
    private DisSyncTaskServiceImpl disSyncTaskService;

    @InjectMocks
    private DisQualityTicketServiceImpl service;

    @Test
    @DisplayName("新增补默认状态与删除标记，保留已有值")
    void insertsWithDefaults()
    {
        DisQualityTicket ticket = new DisQualityTicket();
        when(disQualityTicketMapper.insertDisQualityTicket(any())).thenReturn(1);

        assertEquals(1, service.insertDisQualityTicket(ticket));
        assertEquals("0", ticket.getStatus());
        assertEquals("0", ticket.getDelFlag());
        assertNotNull(ticket.getCreateTime());

        DisQualityTicket emptyStatus = new DisQualityTicket();
        emptyStatus.setStatus("");
        service.insertDisQualityTicket(emptyStatus);
        assertEquals("0", emptyStatus.getStatus());

        DisQualityTicket custom = new DisQualityTicket();
        custom.setStatus("1");
        custom.setDelFlag("2");
        service.insertDisQualityTicket(custom);
        assertEquals("1", custom.getStatus());
        assertEquals("2", custom.getDelFlag());
    }

    @Test
    @DisplayName("状态非已解决时回填更新中时间但不补解决时间；异常检测跳过空计数")
    void updateNonResolvedAndNullCounts()
    {
        DisQualityTicket ticket = new DisQualityTicket();
        ticket.setStatus("1");
        when(disQualityTicketMapper.updateDisQualityTicket(any())).thenReturn(1);
        service.updateDisQualityTicket(ticket);
        assertNull(ticket.getResolvedTime());
        assertNotNull(ticket.getUpdateTime());

        when(disSyncTaskService.selectDisSyncTaskList(any()))
                .thenReturn(Collections.singletonList(task(5L, "空计数", null, null)));
        assertEquals(0, service.detectAndGenerate(10, "admin"));
    }

    @Test
    @DisplayName("状态推进为已解决时回填解决时间")
    void fillsResolvedTime()
    {
        DisQualityTicket ticket = new DisQualityTicket();
        ticket.setStatus("2");
        when(disQualityTicketMapper.updateDisQualityTicket(any())).thenReturn(1);

        service.updateDisQualityTicket(ticket);
        assertNotNull(ticket.getResolvedTime());
        assertNotNull(ticket.getUpdateTime());

        DisQualityTicket withTime = new DisQualityTicket();
        withTime.setStatus("2");
        java.util.Date fixed = new java.util.Date();
        withTime.setResolvedTime(fixed);
        service.updateDisQualityTicket(withTime);
        assertSame(fixed, withTime.getResolvedTime());
    }

    @Test
    @DisplayName("查询与删除直接委托 Mapper")
    void delegatesCrud()
    {
        DisQualityTicket ticket = new DisQualityTicket();
        when(disQualityTicketMapper.selectDisQualityTicketByTicketId(1L)).thenReturn(ticket);
        when(disQualityTicketMapper.selectDisQualityTicketList(any()))
                .thenReturn(Collections.singletonList(ticket));
        when(disQualityTicketMapper.deleteDisQualityTicketByTicketIds(any())).thenReturn(2);

        assertSame(ticket, service.selectDisQualityTicketByTicketId(1L));
        assertEquals(1, service.selectDisQualityTicketList(new DisQualityTicket()).size());
        assertEquals(2, service.deleteDisQualityTicketByTicketIds(new Long[] { 1L, 2L }));
    }

    @Nested
    @DisplayName("异常检测")
    class Detect
    {
        @Test
        @DisplayName("无任务或零执行量时不生成工单")
        void skipsEmptyOrNoExecution()
        {
            when(disSyncTaskService.selectDisSyncTaskList(any())).thenReturn(null);
            assertEquals(0, service.detectAndGenerate(10, "admin"));

            when(disSyncTaskService.selectDisSyncTaskList(any())).thenReturn(Collections.emptyList());
            assertEquals(0, service.detectAndGenerate(10, "admin"));

            when(disSyncTaskService.selectDisSyncTaskList(any()))
                    .thenReturn(Collections.singletonList(task(1L, "任务A", 0, 0)));
            assertEquals(0, service.detectAndGenerate(10, "admin"));
            verify(disQualityTicketMapper, never()).insertDisQualityTicket(any());
        }

        @Test
        @DisplayName("失败率低于阈值或已有未关闭工单时跳过")
        void skipsBelowThresholdAndDuplicates()
        {
            when(disSyncTaskService.selectDisSyncTaskList(any())).thenReturn(Arrays.asList(
                    task(1L, "低失败率", 100, 5), task(2L, "已有工单", 100, 30)));
            when(disQualityTicketMapper.countOpenByTaskAndType(2L, "0")).thenReturn(1);

            assertEquals(0, service.detectAndGenerate(10, "admin"));
            verify(disQualityTicketMapper, never()).insertDisQualityTicket(any());
        }

        @Test
        @DisplayName("达阈值生成工单，严重程度按 50/30 分档")
        void generatesWithSeverity()
        {
            when(disSyncTaskService.selectDisSyncTaskList(any())).thenReturn(Arrays.asList(
                    task(1L, "高危任务", 100, 60),
                    task(2L, "中危任务", 100, 35),
                    task(3L, "低危任务", 100, 10)));
            when(disQualityTicketMapper.insertDisQualityTicket(any())).thenReturn(1);

            assertEquals(3, service.detectAndGenerate(10, "admin"));

            ArgumentCaptor<DisQualityTicket> captor = ArgumentCaptor.forClass(DisQualityTicket.class);
            verify(disQualityTicketMapper, org.mockito.Mockito.times(3)).insertDisQualityTicket(captor.capture());
            List<DisQualityTicket> tickets = captor.getAllValues();
            assertEquals("2", tickets.get(0).getSeverity());
            assertEquals(60.0, tickets.get(0).getFailRate());
            assertEquals("1", tickets.get(1).getSeverity());
            assertEquals("0", tickets.get(2).getSeverity());
            assertEquals("admin", tickets.get(0).getCreateBy());
            assertEquals("异常检测自动生成", tickets.get(0).getRemark());
            assertTrue(tickets.get(0).getAnomalyDetail().contains("失败率 60.00%"));
            assertNotNull(tickets.get(0).getCreateTime());
        }

        @Test
        @DisplayName("失败率四舍五入保留两位小数")
        void roundsFailRate()
        {
            when(disSyncTaskService.selectDisSyncTaskList(any()))
                    .thenReturn(Collections.singletonList(task(1L, "舍入", 3, 1)));
            when(disQualityTicketMapper.insertDisQualityTicket(any())).thenReturn(1);

            service.detectAndGenerate(10, "admin");

            ArgumentCaptor<DisQualityTicket> captor = ArgumentCaptor.forClass(DisQualityTicket.class);
            verify(disQualityTicketMapper).insertDisQualityTicket(captor.capture());
            assertEquals(33.33, captor.getValue().getFailRate());
        }
    }

    private DisSyncTask task(Long taskId, String name, Integer executeCount, Integer failCount)
    {
        DisSyncTask task = new DisSyncTask();
        task.setTaskId(taskId);
        task.setTaskName(name);
        task.setExecuteCount(executeCount);
        task.setFailCount(failCount);
        return task;
    }
}
