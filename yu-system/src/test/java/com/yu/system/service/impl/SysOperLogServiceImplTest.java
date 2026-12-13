package com.yu.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Date;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.common.core.domain.entity.SysOperLog;
import com.yu.system.mapper.SysOperLogMapper;

/**
 * 操作日志服务测试（G5 覆盖率爬坡 · yu-system）。
 *
 * <p>日志服务本身只做委托，但保留期清理参数必须原样传到 Mapper，
 * 避免“配置了保留天数却删错时间范围”的静默问题。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
class SysOperLogServiceImplTest
{
    @Mock
    private SysOperLogMapper operLogMapper;

    @InjectMocks
    private SysOperLogServiceImpl operLogService;

    @Test
    @DisplayName("操作日志查询与新增：原样委托 Mapper")
    void insertAndQuery_delegateToMapper()
    {
        SysOperLog query = new SysOperLog();
        SysOperLog log = new SysOperLog();
        List<SysOperLog> logs = List.of(log);
        when(operLogMapper.selectOperLogList(query)).thenReturn(logs);
        when(operLogMapper.selectOperLogById(9L)).thenReturn(log);

        operLogService.insertOperlog(log);

        assertSame(logs, operLogService.selectOperLogList(query));
        assertSame(log, operLogService.selectOperLogById(9L));
        verify(operLogMapper).insertOperlog(log);
    }

    @Test
    @DisplayName("操作日志删除与清空：批量 ID 原样传递")
    void deleteAndClean_delegateToMapper()
    {
        Long[] ids = { 1L, 2L };
        when(operLogMapper.deleteOperLogByIds(ids)).thenReturn(2);

        assertEquals(2, operLogService.deleteOperLogByIds(ids));
        operLogService.cleanOperLog();

        verify(operLogMapper).deleteOperLogByIds(ids);
        verify(operLogMapper).cleanOperLog();
    }

    @Test
    @DisplayName("保留期清理：截止时间与单批上限原样传递")
    void deleteExpired_preservesCutoffAndLimit()
    {
        Date cutoff = new Date(1_700_000_000_000L);
        when(operLogMapper.deleteExpired(cutoff, 500)).thenReturn(123);

        assertEquals(123, operLogService.deleteExpired(cutoff, 500));

        verify(operLogMapper).deleteExpired(cutoff, 500);
    }
}
