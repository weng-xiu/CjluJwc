package com.yu.common.spi.log;

import com.yu.common.core.domain.entity.SysLogininfor;

/**
 * 登录日志落库 SPI。
 */
public interface LoginInfoSink
{
    /**
     * 写入登录日志
     */
    void insertLogininfor(SysLogininfor logininfor);
}
