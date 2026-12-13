package com.yu.dis.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.yu.dis.mapper.DisDataExchangeLogMapper;
import com.yu.dis.domain.DisDataExchangeLog;

/**
 * 数据交换日志Service业务层处理
 * 
 * @author ruoyi
 * @date 2026-05-14
 */
@Service
public class DisDataExchangeLogServiceImpl 
{
    @Autowired
    private DisDataExchangeLogMapper disDataExchangeLogMapper;

    public DisDataExchangeLog selectDisDataExchangeLogByLogId(Long logId)
    {
        return disDataExchangeLogMapper.selectDisDataExchangeLogByLogId(logId);
    }

    public List<DisDataExchangeLog> selectDisDataExchangeLogList(DisDataExchangeLog disDataExchangeLog)
    {
        return disDataExchangeLogMapper.selectDisDataExchangeLogList(disDataExchangeLog);
    }

    @Transactional(rollbackFor = Exception.class)
    public int insertDisDataExchangeLog(DisDataExchangeLog disDataExchangeLog)
    {
        return disDataExchangeLogMapper.insertDisDataExchangeLog(disDataExchangeLog);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteDisDataExchangeLogByLogId(Long logId)
    {
        return disDataExchangeLogMapper.deleteDisDataExchangeLogByLogId(logId);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteDisDataExchangeLogByLogIds(Long[] logIds)
    {
        return disDataExchangeLogMapper.deleteDisDataExchangeLogByLogIds(logIds);
    }

    @Transactional(rollbackFor = Exception.class)
    public int cleanDisDataExchangeLog()
    {
        return disDataExchangeLogMapper.cleanDisDataExchangeLog();
    }
}
