package com.yu.system.facade;

import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.system.service.impl.SysLogininforServiceImpl;
import com.yu.system.service.impl.SysOperLogServiceImpl;
import com.yu.system.service.impl.SysUserOnlineServiceImpl;

/**
 * 系统域监控门面（A-2）：只验证逐方法原样委托。
 *
 * @author cjlu
 */
@ExtendWith(MockitoExtension.class)
class SystemMonitorFacadeImplTest
{
    @Mock
    private SysLogininforServiceImpl sysLogininforServiceImpl;

    @Mock
    private SysOperLogServiceImpl sysOperLogServiceImpl;

    @Mock
    private SysUserOnlineServiceImpl sysUserOnlineServiceImpl;

    @InjectMocks
    private SystemMonitorFacadeImpl facade;

    @Test
    @DisplayName("SysLogininforServiceImpl 方法原样委托")
    void delegates_SysLogininforServiceImpl()
    {
        facade.cleanLogininfor();
        verify(sysLogininforServiceImpl).cleanLogininfor();

        facade.deleteLogininforByIds((Long[]) null);
        verify(sysLogininforServiceImpl).deleteLogininforByIds((Long[]) null);

        facade.selectLogininforList(null);
        verify(sysLogininforServiceImpl).selectLogininforList(null);
    }

    @Test
    @DisplayName("SysOperLogServiceImpl 方法原样委托")
    void delegates_SysOperLogServiceImpl()
    {
        facade.cleanOperLog();
        verify(sysOperLogServiceImpl).cleanOperLog();

        facade.deleteOperLogByIds((Long[]) null);
        verify(sysOperLogServiceImpl).deleteOperLogByIds((Long[]) null);

        facade.selectOperLogList(null);
        verify(sysOperLogServiceImpl).selectOperLogList(null);
    }

    @Test
    @DisplayName("SysUserOnlineServiceImpl 方法原样委托")
    void delegates_SysUserOnlineServiceImpl()
    {
        facade.loginUserToUserOnline(null);
        verify(sysUserOnlineServiceImpl).loginUserToUserOnline(null);

        facade.selectOnlineByInfo(null, null, null);
        verify(sysUserOnlineServiceImpl).selectOnlineByInfo(null, null, null);

        facade.selectOnlineByIpaddr(null, null);
        verify(sysUserOnlineServiceImpl).selectOnlineByIpaddr(null, null);

        facade.selectOnlineByUserName(null, null);
        verify(sysUserOnlineServiceImpl).selectOnlineByUserName(null, null);
    }
}
