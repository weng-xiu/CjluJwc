package com.yu.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.common.core.domain.entity.SysLogininfor;
import com.yu.system.mapper.SysLogininforMapper;

/**
 * 登录日志服务测试（G5 覆盖率爬坡 · yu-system）。
 *
 * <p>登录日志是安全审计的原始数据，服务层必须原样传递查询条件与删除 ID，
 * 不得在委托过程中改写批次范围。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
class SysLogininforServiceImplTest
{
    @Mock
    private SysLogininforMapper logininforMapper;

    @InjectMocks
    private SysLogininforServiceImpl logininforService;

    @Test
    @DisplayName("登录日志查询与新增：原样委托 Mapper")
    void insertAndQuery_delegateToMapper()
    {
        SysLogininfor query = new SysLogininfor();
        SysLogininfor log = new SysLogininfor();
        List<SysLogininfor> logs = List.of(log);
        when(logininforMapper.selectLogininforList(query)).thenReturn(logs);

        logininforService.insertLogininfor(log);

        assertSame(logs, logininforService.selectLogininforList(query));
        verify(logininforMapper).insertLogininfor(log);
    }

    @Test
    @DisplayName("登录日志删除与清空：批量 ID 与清理动作原样传递")
    void deleteAndClean_delegateToMapper()
    {
        Long[] ids = { 1L, 2L };
        when(logininforMapper.deleteLogininforByIds(ids)).thenReturn(2);
        when(logininforMapper.cleanLogininfor()).thenReturn(1);

        assertEquals(2, logininforService.deleteLogininforByIds(ids));
        logininforService.cleanLogininfor();

        verify(logininforMapper).deleteLogininforByIds(ids);
        verify(logininforMapper).cleanLogininfor();
    }
}
