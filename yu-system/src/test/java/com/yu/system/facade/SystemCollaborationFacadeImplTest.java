package com.yu.system.facade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.common.core.domain.entity.SysDept;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.office.OfficeTask;
import com.yu.common.utils.bean.FieldChange;
import com.yu.system.domain.SysMessage;
import com.yu.system.domain.SysNotice;
import com.yu.system.domain.SysPrintRecord;
import com.yu.system.domain.SysTodo;
import com.yu.system.servicedesk.ServiceDeskServiceImpl;
import com.yu.system.service.impl.AiChatTaskServiceImpl;
import com.yu.system.service.impl.AiLlmClientImpl;
import com.yu.system.service.impl.DataChangeAuditServiceImpl;
import com.yu.system.service.impl.SysAiChatServiceImpl;
import com.yu.system.service.impl.SysConfigServiceImpl;
import com.yu.system.service.impl.SysDeptServiceImpl;
import com.yu.system.service.impl.SysMessageServiceImpl;
import com.yu.system.service.impl.SysNoticeServiceImpl;
import com.yu.system.service.impl.SysNotifyServiceImpl;
import com.yu.system.service.impl.SysPrintServiceImpl;
import com.yu.system.service.impl.SysTodoServiceImpl;
import com.yu.system.service.impl.SysUserServiceImpl;

/**
 * A-2 系统域协作门面：只验证「逐方法原样委托」。
 *
 * @author cjlu
 */
@ExtendWith(MockitoExtension.class)
class SystemCollaborationFacadeImplTest
{
    @Mock
    private AiChatTaskServiceImpl aiChatTaskService;

    @Mock
    private AiLlmClientImpl aiLlmClient;

    @Mock
    private SysConfigServiceImpl configService;

    @Mock
    private DataChangeAuditServiceImpl dataChangeAuditService;

    @Mock
    private SysNoticeServiceImpl noticeService;

    @Mock
    private SysAiChatServiceImpl sysAiChatService;

    @Mock
    private SysDeptServiceImpl sysDeptService;

    @Mock
    private SysMessageServiceImpl sysMessageService;

    @Mock
    private SysNotifyServiceImpl sysNotifyService;

    @Mock
    private SysPrintServiceImpl sysPrintService;

    @Mock
    private SysTodoServiceImpl sysTodoService;

    @Mock
    private SysUserServiceImpl sysUserService;

    @Mock
    private ServiceDeskServiceImpl serviceDeskService;

    @InjectMocks
    private SystemCollaborationFacadeImpl facade;

    @Test
    @DisplayName("AI 能力原样委托")
    void aiMethods_delegate()
    {
        OfficeTask task = new OfficeTask();
        when(aiChatTaskService.submit("q", "s")).thenReturn(task);
        when(aiLlmClient.isEnabled()).thenReturn(true);
        when(aiLlmClient.describeEngine()).thenReturn("mock");
        when(sysAiChatService.suggestQuestions(3)).thenReturn(Collections.singletonList("问题"));

        assertSame(task, facade.submit("q", "s"));
        assertTrue(facade.isEnabled());
        assertEquals("mock", facade.describeEngine());
        assertEquals(1, facade.suggestQuestions(3).size());
    }

    @Test
    @DisplayName("参数、审计、公告原样委托")
    void configAuditNoticeMethods_delegate()
    {
        List<FieldChange> changes = Collections.emptyList();
        SysNotice notice = new SysNotice();
        when(configService.selectConfigByKey("k")).thenReturn("v");
        when(noticeService.insertNotice(notice)).thenReturn(1);

        assertEquals("v", facade.selectConfigByKey("k"));
        facade.recordDiff("t", "标签", "1", changes);
        assertEquals(1, facade.insertNotice(notice));
        verify(dataChangeAuditService).recordDiff("t", "标签", "1", changes);
    }

    @Test
    @DisplayName("用户与部门查询原样委托")
    void userDeptMethods_delegate()
    {
        SysUser user = new SysUser();
        SysDept dept = new SysDept();
        when(sysUserService.selectUserById(1L)).thenReturn(user);
        when(sysUserService.selectUserByUserName("admin")).thenReturn(user);
        when(sysDeptService.selectDeptById(2L)).thenReturn(dept);

        assertSame(user, facade.selectUserById(1L));
        assertSame(user, facade.selectUserByUserName("admin"));
        assertSame(dept, facade.selectDeptById(2L));
    }

    @Test
    @DisplayName("消息与通知原样委托")
    void messageNotifyMethods_delegate()
    {
        SysMessage message = new SysMessage();
        when(sysMessageService.countUnread(1L)).thenReturn(2);
        when(sysMessageService.markAllRead(1L)).thenReturn(2);
        when(sysMessageService.markRead(3L, 1L)).thenReturn(1);
        when(sysMessageService.selectMessageList(any())).thenReturn(Collections.singletonList(message));

        assertEquals(2, facade.countUnread(1L));
        assertEquals(2, facade.markAllRead(1L));
        assertEquals(1, facade.markRead(3L, 1L));
        assertEquals(1, facade.selectMessageList(new SysMessage()).size());
        facade.notifyUser(1L, "t", "标题", "内容", "biz", 9L, true, false);
        facade.notifyUserSite(1L, "t", "标题", "内容", "biz", 9L);
        verify(sysNotifyService).notifyUser(1L, "t", "标题", "内容", "biz", 9L, true, false);
        verify(sysNotifyService).notifyUserSite(1L, "t", "标题", "内容", "biz", 9L);
    }

    @Test
    @DisplayName("待办与凭证原样委托")
    void todoPrintMethods_delegate()
    {
        SysTodo todo = new SysTodo();
        SysPrintRecord record = new SysPrintRecord();
        Map<String, Object> row = Collections.emptyMap();
        when(sysTodoService.completeTodo(1L, 2L)).thenReturn(1);
        when(sysTodoService.countPending(2L)).thenReturn(3);
        when(sysTodoService.selectTodoList(any())).thenReturn(Collections.singletonList(todo));
        when(sysPrintService.issue("GRADE", 1L, 2L, "pdf")).thenReturn("NO-1");
        when(sysPrintService.render("GRADE", 1L, 2L)).thenReturn("<html/>");
        when(sysPrintService.renderByRecord(3L)).thenReturn("<html/>");
        when(sysPrintService.selectMyInvigilations(4L)).thenReturn(Collections.singletonList(row));
        when(sysPrintService.selectMySeats(4L)).thenReturn(Collections.singletonList(row));
        when(sysPrintService.selectRecordById(3L)).thenReturn(record);
        when(sysPrintService.selectRecordList(any())).thenReturn(Collections.singletonList(record));
        when(sysPrintService.selectStudentIdByUserId(4L)).thenReturn(5L);

        assertEquals(1, facade.completeTodo(1L, 2L));
        assertEquals(3, facade.countPending(2L));
        assertEquals(1, facade.selectTodoList(new SysTodo()).size());
        assertEquals("NO-1", facade.issue("GRADE", 1L, 2L, "pdf"));
        assertEquals("<html/>", facade.render("GRADE", 1L, 2L));
        assertEquals("<html/>", facade.renderByRecord(3L));
        assertEquals(1, facade.selectMyInvigilations(4L).size());
        assertEquals(1, facade.selectMySeats(4L).size());
        assertSame(record, facade.selectRecordById(3L));
        assertEquals(1, facade.selectRecordList(new SysPrintRecord()).size());
        assertEquals(5L, facade.selectStudentIdByUserId(4L));
        verify(sysPrintService).issue(eq("GRADE"), eq(1L), eq(2L), eq("pdf"));
    }

    @Test
    @DisplayName("F6 好差评提交原样委托")
    void todoRating_delegates()
    {
        when(serviceDeskService.submitRating(5L, 5, "很好", 7L, "zhangsan")).thenReturn(1);

        assertEquals(1, facade.submitTodoRating(5L, 5, "很好", 7L, "zhangsan"));
        verify(serviceDeskService).submitRating(5L, 5, "很好", 7L, "zhangsan");
    }
}
