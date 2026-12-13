package com.yu.common.spi.log;

import com.yu.common.core.domain.entity.SysOperLog;

/**
 * 操作日志落库 SPI。
 */
public interface OperLogSink
{
    /**
     * 写入操作日志
     */
    void insertOperlog(SysOperLog operLog);
}
