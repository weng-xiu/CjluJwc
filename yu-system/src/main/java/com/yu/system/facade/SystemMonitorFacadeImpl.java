package com.yu.system.facade;

import com.yu.common.core.domain.entity.SysLogininfor;
import com.yu.common.core.domain.entity.SysOperLog;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.system.domain.SysUserOnline;
import com.yu.system.service.impl.SysLogininforServiceImpl;
import com.yu.system.service.impl.SysOperLogServiceImpl;
import com.yu.system.service.impl.SysUserOnlineServiceImpl;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 系统域监控门面（A-2）实现：只做委托，不含业务逻辑。
 *
 * @author cjlu
 */
@Component
public class SystemMonitorFacadeImpl implements SystemMonitorFacade
{
    @Autowired
    private SysLogininforServiceImpl sysLogininforServiceImpl;

    @Autowired
    private SysOperLogServiceImpl sysOperLogServiceImpl;

    @Autowired
    private SysUserOnlineServiceImpl sysUserOnlineServiceImpl;

    @Override
    public void cleanLogininfor()
    {
        sysLogininforServiceImpl.cleanLogininfor();
    }

    @Override
    public int deleteLogininforByIds(Long[] infoIds)
    {
        return sysLogininforServiceImpl.deleteLogininforByIds(infoIds);
    }

    @Override
    public List<SysLogininfor> selectLogininforList(SysLogininfor logininfor)
    {
        return sysLogininforServiceImpl.selectLogininforList(logininfor);
    }

    @Override
    public void cleanOperLog()
    {
        sysOperLogServiceImpl.cleanOperLog();
    }

    @Override
    public int deleteOperLogByIds(Long[] operIds)
    {
        return sysOperLogServiceImpl.deleteOperLogByIds(operIds);
    }

    @Override
    public List<SysOperLog> selectOperLogList(SysOperLog operLog)
    {
        return sysOperLogServiceImpl.selectOperLogList(operLog);
    }

    @Override
    public SysUserOnline loginUserToUserOnline(LoginUser user)
    {
        return sysUserOnlineServiceImpl.loginUserToUserOnline(user);
    }

    @Override
    public SysUserOnline selectOnlineByInfo(String ipaddr, String userName, LoginUser user)
    {
        return sysUserOnlineServiceImpl.selectOnlineByInfo(ipaddr, userName, user);
    }

    @Override
    public SysUserOnline selectOnlineByIpaddr(String ipaddr, LoginUser user)
    {
        return sysUserOnlineServiceImpl.selectOnlineByIpaddr(ipaddr, user);
    }

    @Override
    public SysUserOnline selectOnlineByUserName(String userName, LoginUser user)
    {
        return sysUserOnlineServiceImpl.selectOnlineByUserName(userName, user);
    }
}
