package com.yu.system.office;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;
import java.util.concurrent.RejectedExecutionException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.exception.ServiceException;
import com.yu.common.office.OfficeTask;
import com.yu.common.office.OfficeTaskHandlerRegistry;
import com.yu.common.office.OfficeTaskStore;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.system.mapper.OfficeTaskMapper;

/**
 * 异步任务服务测试：先落库再派发、拒绝终态与 owner/admin 访问边界。
 */
@ExtendWith(MockitoExtension.class)
class OfficeTaskServiceImplTest
{
    @Mock
    private OfficeTaskStore officeTaskStore;

    @Mock
    private OfficeTaskHandlerRegistry officeTaskHandlerRegistry;

    @Mock
    private OfficeTaskRunner officeTaskRunner;

    @InjectMocks
    private OfficeTaskServiceImpl service;

    private LoginUser loginUser;

    @BeforeEach
    void setUp()
    {
        ReflectionTestUtils.setField(service, "retentionDays", 7);
        SysUser user = new SysUser();
        user.setUserId(1L);
        user.setDeptId(10L);
        user.setUserName("tester");
        user.setRoles(List.of());
        loginUser = new LoginUser(1L, 10L, user, Set.of("aem:gradeRecord:import"));
    }

    @Test
    @DisplayName("提交任务先持久化身份快照和请求，再派发到有界线程池")
    void submit_persistsBeforeDispatch()
    {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getLoginUser).thenReturn(loginUser);
            when(officeTaskHandlerRegistry.contains("grade-import")).thenReturn(true);
            doAnswer(invocation ->
            {
                OfficeTask task = invocation.getArgument(0);
                task.setTaskId(9L);
                return null;
            }).when(officeTaskStore).insert(any(OfficeTask.class));

            OfficeTask result = service.submit("grade-import", "grade-record", "grades.xlsx",
                    new byte[] {1, 2}, new Request("GPA4"));

            assertEquals(9L, result.getTaskId());
            assertEquals(1L, result.getOwnerUserId());
            assertEquals("tester", result.getOwnerUsername());
            assertEquals(OfficeTask.STATUS_PENDING, result.getTaskStatus());
            assertNotNull(result.getPrincipalJson());
            assertNotNull(result.getRequestJson());
            assertFalse(result.getPrincipalJson().contains("password"));
            verify(officeTaskRunner).executeAsync(9L, "grade-import");
        }
    }

    @Test
    @DisplayName("活动任务唯一键冲突转换为业务提示")
    void submit_duplicateActiveTask()
    {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getLoginUser).thenReturn(loginUser);
            when(officeTaskHandlerRegistry.contains("grade-import")).thenReturn(true);
            doThrow(new org.springframework.dao.DuplicateKeyException("duplicate"))
                    .when(officeTaskStore).insert(any(OfficeTask.class));

            ServiceException error = assertThrows(ServiceException.class,
                    () -> service.submit("grade-import", "grade-record", null, null, null));
            assertEquals("相同业务已有异步任务在执行，请等待完成后再提交", error.getMessage());
        }
    }

    @Test
    @DisplayName("线程池拒绝时落失败终态，不回落到 HTTP 线程执行")
    void submit_rejectedQueueMarksFailed()
    {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getLoginUser).thenReturn(loginUser);
            when(officeTaskHandlerRegistry.contains("grade-import")).thenReturn(true);
            doAnswer(invocation ->
            {
                OfficeTask task = invocation.getArgument(0);
                task.setTaskId(11L);
                return null;
            }).when(officeTaskStore).insert(any(OfficeTask.class));
            doThrow(new RejectedExecutionException("queue full")).when(officeTaskRunner).executeAsync(11L, "grade-import");

            OfficeTask result = service.submit("grade-import", "grade-record", null, null, null);

            assertEquals(OfficeTask.STATUS_FAILED, result.getTaskStatus());
            assertNotNull(result.getEndTime());
            assertEquals("异步任务队列已满或线程池拒绝，请稍后重试", result.getErrorMsg());
            verify(officeTaskStore).fail(eq(11L), eq(result.getErrorMsg()), any());
        }
    }

    @Test
    @DisplayName("非 owner 访问返回 404，管理员可访问任意任务")
    void getTask_enforcesOwnership()
    {
        OfficeTask task = new OfficeTask();
        task.setTaskId(20L);
        task.setOwnerUserId(2L);
        when(officeTaskStore.findMetaById(20L)).thenReturn(task);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getUserId).thenReturn(1L);
            security.when(SecurityUtils::isAdmin).thenReturn(false);
            ServiceException denied = assertThrows(ServiceException.class, () -> service.getTask(20L));
            assertEquals(HttpStatus.NOT_FOUND.value(), denied.getCode());

            security.when(SecurityUtils::isAdmin).thenReturn(true);
            assertSame(task, service.getTask(20L));
        }
    }

    @Test
    @DisplayName("最近任务 limit 被收敛到 1..100")
    void listRecent_clampsLimit()
    {
        List<OfficeTask> rows = List.of(new OfficeTask());
        when(officeTaskStore.findRecentByOwner(1L, 100)).thenReturn(rows);
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getUserId).thenReturn(1L);
            assertSame(rows, service.listRecent(999));
            verify(officeTaskStore).findRecentByOwner(1L, 100);
        }
    }

    private static class Request
    {
        private final String algorithmCode;

        private Request(String algorithmCode)
        {
            this.algorithmCode = algorithmCode;
        }

        public String getAlgorithmCode()
        {
            return algorithmCode;
        }
    }
}
