package com.yu.dis.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.dis.domain.DisDataExchangeLog;
import com.yu.dis.mapper.DisDataExchangeLogMapper;

/**
 * 数据交换日志服务测试：查询/写入/单删/批删/清理委托透传。
 */
@ExtendWith(MockitoExtension.class)
class DisDataExchangeLogServiceImplTest
{
    @Mock
    private DisDataExchangeLogMapper disDataExchangeLogMapper;

    @InjectMocks
    private DisDataExchangeLogServiceImpl service;

    @Test
    @DisplayName("查询与写入：按ID、列表与新增透传")
    void selectAndInsert()
    {
        DisDataExchangeLog log = new DisDataExchangeLog();
        when(disDataExchangeLogMapper.selectDisDataExchangeLogByLogId(1L)).thenReturn(log);
        when(disDataExchangeLogMapper.selectDisDataExchangeLogList(log)).thenReturn(List.of(log));
        when(disDataExchangeLogMapper.insertDisDataExchangeLog(log)).thenReturn(1);

        assertSame(log, service.selectDisDataExchangeLogByLogId(1L));
        assertEquals(1, service.selectDisDataExchangeLogList(log).size());
        assertEquals(1, service.insertDisDataExchangeLog(log));
    }

    @Test
    @DisplayName("删除与清理：单删、批删与全量清理透传影响行数")
    void deleteAndClean()
    {
        when(disDataExchangeLogMapper.deleteDisDataExchangeLogByLogId(1L)).thenReturn(1);
        when(disDataExchangeLogMapper.deleteDisDataExchangeLogByLogIds(any())).thenReturn(3);
        when(disDataExchangeLogMapper.cleanDisDataExchangeLog()).thenReturn(5);

        assertEquals(1, service.deleteDisDataExchangeLogByLogId(1L));
        assertEquals(3, service.deleteDisDataExchangeLogByLogIds(new Long[] { 1L, 2L, 3L }));
        assertEquals(5, service.cleanDisDataExchangeLog());
        verify(disDataExchangeLogMapper).cleanDisDataExchangeLog();
    }
}
