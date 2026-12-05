package com.yu.quartz.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.quartz.domain.SysJobLog;
import com.yu.quartz.mapper.SysJobLogMapper;

/**
 * 定时任务调度日志服务测试（G5 覆盖率爬坡 · V6.28 · yu-quartz）。
 *
 * <p>薄 CRUD 服务：查询纯委托、新增/删除/清空原样透传 Mapper，无任何容器依赖。纯 Mockito。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SysJobLogServiceImplTest
{
    @Mock
    private SysJobLogMapper jobLogMapper;

    @InjectMocks
    private SysJobLogServiceImpl jobLogService;

    private SysJobLog log(Long id)
    {
        SysJobLog l = new SysJobLog();
        l.setJobLogId(id);
        return l;
    }

    @Test
    @DisplayName("只读方法：列表与主键查询原样透传")
    void readMethods_delegate()
    {
        SysJobLog one = log(1L);
        when(jobLogMapper.selectJobLogList(any())).thenReturn(Collections.singletonList(one));
        when(jobLogMapper.selectJobLogById(1L)).thenReturn(one);

        assertEquals(1, jobLogService.selectJobLogList(new SysJobLog()).size());
        assertSame(one, jobLogService.selectJobLogById(1L));
    }

    @Test
    @DisplayName("addJobLog：透传 Mapper 插入")
    void addJobLog_delegates()
    {
        SysJobLog l = log(2L);
        jobLogService.addJobLog(l);
        verify(jobLogMapper).insertJobLog(l);
    }

    @Test
    @DisplayName("删除：单个、批量删除与清空原样透传")
    void deleteAndClean_delegate()
    {
        Long[] ids = { 1L, 2L };
        when(jobLogMapper.deleteJobLogByIds(ids)).thenReturn(2);
        when(jobLogMapper.deleteJobLogById(1L)).thenReturn(1);

        assertEquals(2, jobLogService.deleteJobLogByIds(ids));
        assertEquals(1, jobLogService.deleteJobLogById(1L));

        jobLogService.cleanJobLog();
        verify(jobLogMapper).cleanJobLog();
        verify(jobLogMapper).deleteJobLogByIds(ids);
        verify(jobLogMapper).deleteJobLogById(1L);
    }
}
