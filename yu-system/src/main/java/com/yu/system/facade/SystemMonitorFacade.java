package com.yu.system.facade;

import com.yu.common.core.domain.entity.SysLogininfor;
import com.yu.common.core.domain.entity.SysOperLog;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.system.domain.SysUserOnline;
import java.util.List;

/**
 * 系统域监控门面（A-2）。
 *
 * <p>管理端只通过本门面使用登录日志、操作日志与在线用户能力，不再直接依赖 system 服务实现。</p>
 *
 * @author cjlu
 */
public interface SystemMonitorFacade
{
    /** 委托 {@code SysLogininforServiceImpl#cleanLogininfor}。 */
    void cleanLogininfor();

    /** 委托 {@code SysLogininforServiceImpl#deleteLogininforByIds}。 */
    int deleteLogininforByIds(Long[] infoIds);

    /** 委托 {@code SysLogininforServiceImpl#selectLogininforList}。 */
    List<SysLogininfor> selectLogininforList(SysLogininfor logininfor);

    /** 委托 {@code SysOperLogServiceImpl#cleanOperLog}。 */
    void cleanOperLog();

    /** 委托 {@code SysOperLogServiceImpl#deleteOperLogByIds}。 */
    int deleteOperLogByIds(Long[] operIds);

    /** 委托 {@code SysOperLogServiceImpl#selectOperLogList}。 */
    List<SysOperLog> selectOperLogList(SysOperLog operLog);

    /** 委托 {@code SysUserOnlineServiceImpl#loginUserToUserOnline}。 */
    SysUserOnline loginUserToUserOnline(LoginUser user);

    /** 委托 {@code SysUserOnlineServiceImpl#selectOnlineByInfo}。 */
    SysUserOnline selectOnlineByInfo(String ipaddr, String userName, LoginUser user);

    /** 委托 {@code SysUserOnlineServiceImpl#selectOnlineByIpaddr}。 */
    SysUserOnline selectOnlineByIpaddr(String ipaddr, LoginUser user);

    /** 委托 {@code SysUserOnlineServiceImpl#selectOnlineByUserName}。 */
    SysUserOnline selectOnlineByUserName(String userName, LoginUser user);
}
