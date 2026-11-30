package com.yu.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.yu.common.core.domain.entity.SysDept;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.system.domain.SysUserOnline;

/**
 * 在线用户会话视图测试（G5 覆盖率爬坡 · yu-system）。
 *
 * <p>本服务无任何 Mapper/Redis 依赖，只做 {@link LoginUser} → {@link SysUserOnline} 的字段搬运
 * 与按 IP/用户名的等值筛选。断言重点是「筛选条件不匹配时必须返回 null 而非空对象」，以及
 * 登录用户或其内嵌用户缺失时的安全降级，避免在线列表把匿名/残缺会话渲染成有效行。</p>
 *
 * @author G5
 */
class SysUserOnlineServiceImplTest
{
    private final SysUserOnlineServiceImpl onlineService = new SysUserOnlineServiceImpl();

    private LoginUser loginUser()
    {
        SysUser user = new SysUser();
        user.setUserName("teacher01");
        SysDept dept = new SysDept();
        dept.setDeptName("计算机科学学院");
        user.setDept(dept);

        LoginUser loginUser = new LoginUser();
        loginUser.setToken("token-abc-123");
        loginUser.setUser(user);
        loginUser.setIpaddr("10.20.30.40");
        loginUser.setLoginLocation("湖北武汉");
        loginUser.setBrowser("Chrome 130");
        loginUser.setOs("Windows 11");
        loginUser.setLoginTime(1_700_000_000_000L);
        return loginUser;
    }

    @Test
    @DisplayName("登录地址匹配：返回完整搬运的在线视图，含部门名")
    void selectOnlineByIpaddr_matched()
    {
        LoginUser loginUser = loginUser();

        SysUserOnline online = onlineService.selectOnlineByIpaddr("10.20.30.40", loginUser);

        assertEquals("token-abc-123", online.getTokenId());
        assertEquals("teacher01", online.getUserName());
        assertEquals("10.20.30.40", online.getIpaddr());
        assertEquals("湖北武汉", online.getLoginLocation());
        assertEquals("Chrome 130", online.getBrowser());
        assertEquals("Windows 11", online.getOs());
        assertEquals(1_700_000_000_000L, online.getLoginTime());
        assertEquals("计算机科学学院", online.getDeptName());
    }

    @Test
    @DisplayName("登录地址不匹配：返回 null，不得返回空在线对象")
    void selectOnlineByIpaddr_mismatched()
    {
        assertNull(onlineService.selectOnlineByIpaddr("1.2.3.4", loginUser()));
    }

    @Test
    @DisplayName("用户名匹配：返回在线视图")
    void selectOnlineByUserName_matched()
    {
        SysUserOnline online = onlineService.selectOnlineByUserName("teacher01", loginUser());

        assertEquals("teacher01", online.getUserName());
        assertEquals("token-abc-123", online.getTokenId());
    }

    @Test
    @DisplayName("用户名不匹配：返回 null")
    void selectOnlineByUserName_mismatched()
    {
        assertNull(onlineService.selectOnlineByUserName("someone-else", loginUser()));
    }

    @Test
    @DisplayName("地址与用户名同时匹配：组合条件命中返回视图")
    void selectOnlineByInfo_bothMatched()
    {
        SysUserOnline online = onlineService.selectOnlineByInfo("10.20.30.40", "teacher01", loginUser());

        assertEquals("teacher01", online.getUserName());
        assertEquals("10.20.30.40", online.getIpaddr());
    }

    @Test
    @DisplayName("组合条件中仅一项匹配：整体不命中，返回 null")
    void selectOnlineByInfo_partialMismatch()
    {
        assertNull(onlineService.selectOnlineByInfo("10.20.30.40", "wrong-user", loginUser()));
        assertNull(onlineService.selectOnlineByInfo("9.9.9.9", "teacher01", loginUser()));
    }

    @Test
    @DisplayName("登录用户为 null：转换安全降级为 null，不抛 NPE")
    void loginUserToUserOnline_nullLoginUser()
    {
        assertNull(onlineService.loginUserToUserOnline(null));
    }

    @Test
    @DisplayName("内嵌 SysUser 为 null：转换安全降级为 null")
    void loginUserToUserOnline_nullEmbeddedUser()
    {
        assertNull(onlineService.loginUserToUserOnline(new LoginUser()));
    }

    @Test
    @DisplayName("内嵌用户无部门：视图仍成立，部门名为 null 而不是抛异常")
    void loginUserToUserOnline_withoutDept()
    {
        SysUser user = new SysUser();
        user.setUserName("student02");
        LoginUser loginUser = new LoginUser(user, null);
        loginUser.setToken("token-no-dept");

        SysUserOnline online = onlineService.loginUserToUserOnline(loginUser);

        assertEquals("student02", online.getUserName());
        assertEquals("token-no-dept", online.getTokenId());
        assertNull(online.getDeptName());
    }
}
