package com.yu.common.spi.auth;

import java.util.Date;
import com.yu.common.core.domain.entity.SysUser;

/**
 * 认证所需的账户能力 SPI。
 *
 * <p>由业务层实现，framework 仅依赖本接口，避免 framework 反向依赖业务模块。</p>
 */
public interface AuthAccountService
{
    /**
     * 通过用户名查询用户
     */
    SysUser selectUserByUserName(String userName);

    /**
     * 通过用户名查询用户（不走缓存，用于认证等需要敏感字段的场景）
     */
    SysUser selectUserByUserNameWithoutCache(String userName);

    /**
     * 校验用户名称是否唯一
     */
    boolean checkUserNameUnique(SysUser user);

    /**
     * 注册用户信息
     */
    boolean registerUser(SysUser user);

    /**
     * 更新用户登录信息（IP 和登录时间）
     */
    void updateLoginInfo(Long userId, String loginIp, Date loginDate);
}
