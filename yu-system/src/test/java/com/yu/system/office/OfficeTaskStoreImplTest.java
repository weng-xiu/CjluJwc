package com.yu.system.office;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Method;
import java.util.Date;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.yu.common.office.OfficeTask;
import com.yu.common.office.OfficeTaskResult;
import com.yu.system.mapper.OfficeTaskMapper;

/**
 * 异步任务存储实现测试：独立事务、limit 边界与错误信息截断。
 */
@ExtendWith(MockitoExtension.class)
class OfficeTaskStoreImplTest
{
    @Mock
    private OfficeTaskMapper officeTaskMapper;

    @InjectMocks
    private OfficeTaskStoreImpl store;

    @Test
    @DisplayName("进度与终态方法使用 REQUIRES_NEW，避免业务长事务遮挡轮询")
    void stateWrites_useIndependentTransactions() throws Exception
    {
        assertIndependentTransaction("updateProgress", Long.class, int.class, int.class);
        assertIndependentTransaction("complete", Long.class, OfficeTaskResult.class, Date.class);
        assertIndependentTransaction("fail", Long.class, String.class, Date.class);
        assertIndependentTransaction("failStaleRunning", Date.class, String.class, Date.class);
        assertIndependentTransaction("deleteExpired", Date.class, int.class);
    }

    @Test
    @DisplayName("状态迁移返回值原样委托 Mapper")
    void stateWrites_delegateAndReturnAffectedRows()
    {
        Date now = new Date();
        OfficeTaskResult result = OfficeTaskResult.message("{}", 1, 1);
        when(officeTaskMapper.markRunning(1L, now)).thenReturn(1);
        when(officeTaskMapper.updateProgress(1L, 1, 2)).thenReturn(1);
        when(officeTaskMapper.complete(1L, result, now)).thenReturn(1);
        when(officeTaskMapper.fail(1L, "failed", now)).thenReturn(1);

        assertTrue(store.markRunning(1L, now));
        assertEquals(1, store.updateProgress(1L, 1, 2));
        assertEquals(1, store.complete(1L, result, now));
        assertEquals(1, store.fail(1L, "failed", now));
    }

    @Test
    @DisplayName("错误信息 trim 后最多 1000 字符，null 原样保留")
    void fail_truncatesAndTrimsError()
    {
        Date now = new Date();
        String longError = "  " + "x".repeat(1200) + "  ";
        store.fail(1L, longError, now);
        store.fail(1L, null, now);

        ArgumentCaptor<String> error = ArgumentCaptor.forClass(String.class);
        verify(officeTaskMapper, times(2)).fail(eq(1L), error.capture(), eq(now));
        assertEquals(1000, error.getAllValues().get(0).length());
        assertNull(error.getAllValues().get(1));
    }

    @Test
    @DisplayName("最近任务、待执行扫描和清理批次 limit 分别收敛")
    void queries_clampLimits()
    {
        Date now = new Date();
        when(officeTaskMapper.findRecentByOwner(1L, 1)).thenReturn(List.of(new OfficeTask()));
        when(officeTaskMapper.findRecentByOwner(1L, 100)).thenReturn(List.of());
        when(officeTaskMapper.findPendingBefore(now, 1)).thenReturn(List.of());
        when(officeTaskMapper.findPendingBefore(now, 200)).thenReturn(List.of());
        when(officeTaskMapper.deleteExpired(now, 1)).thenReturn(0);
        when(officeTaskMapper.deleteExpired(now, 1000)).thenReturn(0);

        store.findRecentByOwner(1L, 0);
        store.findRecentByOwner(1L, 999);
        store.findPendingBefore(now, -1);
        store.findPendingBefore(now, 999);
        store.deleteExpired(now, 0);
        store.deleteExpired(now, 9999);

        verify(officeTaskMapper).findRecentByOwner(1L, 1);
        verify(officeTaskMapper).findRecentByOwner(1L, 100);
        verify(officeTaskMapper).findPendingBefore(now, 1);
        verify(officeTaskMapper).findPendingBefore(now, 200);
        verify(officeTaskMapper).deleteExpired(now, 1);
        verify(officeTaskMapper).deleteExpired(now, 1000);
    }

    private void assertIndependentTransaction(String methodName, Class<?>... parameterTypes) throws Exception
    {
        Method method = OfficeTaskStoreImpl.class.getMethod(methodName, parameterTypes);
        Transactional transactional = method.getAnnotation(Transactional.class);
        assertEquals(Propagation.REQUIRES_NEW, transactional.propagation());
        assertTrue(transactional.rollbackFor().length > 0);
    }
}
