package com.yu.framework.manager.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.util.TimerTask;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.yu.common.constant.Constants;
import com.yu.common.core.domain.entity.SysLogininfor;
import com.yu.common.core.domain.entity.SysOperLog;
import com.yu.common.spi.log.LoginInfoSink;
import com.yu.common.spi.log.OperLogSink;
import com.yu.common.utils.http.UserAgentUtils;
import com.yu.common.utils.ip.AddressUtils;
import com.yu.common.utils.spring.SpringUtils;

/**
 * 异步审计工厂测试（G5 覆盖率爬坡 · V8.16 · yu-framework）。
 *
 * <p>锁定异步任务体：登录/退出/注册成功与失败状态映射、IP/UA 采集字段、操作日志补全地点后落库；
 * 这些任务跑在独立线程上，出错只会丢审计记录，必须用单测钉住。</p>
 *
 * @author G5
 */
class AsyncFactoryTest
{
    private MockedStatic<SpringUtils> spring;

    private MockedStatic<AddressUtils> address;

    private MockedStatic<UserAgentUtils> userAgent;

    private LoginInfoSink loginSink;

    private OperLogSink operSink;

    private MockHttpServletRequest request;

    @BeforeEach
    void setUp()
    {
        request = new MockHttpServletRequest("POST", "/login");
        request.addHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/120.0");
        request.setRemoteAddr("127.0.0.1");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        loginSink = mock(LoginInfoSink.class);
        operSink = mock(OperLogSink.class);
        spring = mockStatic(SpringUtils.class);
        spring.when(() -> SpringUtils.getBean(LoginInfoSink.class)).thenReturn(loginSink);
        spring.when(() -> SpringUtils.getBean(OperLogSink.class)).thenReturn(operSink);
        address = mockStatic(AddressUtils.class);
        address.when(() -> AddressUtils.getRealAddressByIP(anyString())).thenReturn("内网IP");
        userAgent = mockStatic(UserAgentUtils.class);
        userAgent.when(() -> UserAgentUtils.getOperatingSystem(anyString())).thenReturn("Windows 10");
        userAgent.when(() -> UserAgentUtils.getBrowser(anyString())).thenReturn("Chrome 120");
    }

    @AfterEach
    void tearDown()
    {
        userAgent.close();
        address.close();
        spring.close();
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    @DisplayName("登录成功：采集 IP/UA/地点并标记成功状态")
    void recordLogininfor_successMapsToSuccessStatus()
    {
        TimerTask task = AsyncFactory.recordLogininfor("zhangsan", Constants.LOGIN_SUCCESS, "登录成功");

        task.run();

        SysLogininfor saved = capturedLogininfor();
        assertEquals("zhangsan", saved.getUserName());
        assertEquals(Constants.SUCCESS, saved.getStatus());
        assertEquals("127.0.0.1", saved.getIpaddr());
        assertEquals("内网IP", saved.getLoginLocation());
        assertEquals("Windows 10", saved.getOs());
        assertEquals("Chrome 120", saved.getBrowser());
        assertEquals("登录成功", saved.getMsg());
    }

    @Test
    @DisplayName("退出与注册同样按成功入账")
    void recordLogininfor_logoutAndRegisterMapToSuccessStatus()
    {
        AsyncFactory.recordLogininfor("zhangsan", Constants.LOGOUT, "退出成功").run();
        AsyncFactory.recordLogininfor("lisi", Constants.REGISTER, "注册成功").run();

        ArgumentCaptor<SysLogininfor> captor = ArgumentCaptor.forClass(SysLogininfor.class);
        verify(loginSink, times(2)).insertLogininfor(captor.capture());
        assertEquals(Constants.SUCCESS, captor.getAllValues().get(0).getStatus());
        assertEquals(Constants.SUCCESS, captor.getAllValues().get(1).getStatus());
    }

    @Test
    @DisplayName("登录失败记失败状态，未知状态不臆造成功")
    void recordLogininfor_failureAndUnknownStatus()
    {
        AsyncFactory.recordLogininfor("zhangsan", Constants.LOGIN_FAIL, "密码错误").run();
        AsyncFactory.recordLogininfor("zhangsan", "Unknown", "未知状态").run();

        ArgumentCaptor<SysLogininfor> captor = ArgumentCaptor.forClass(SysLogininfor.class);
        verify(loginSink, times(2)).insertLogininfor(captor.capture());
        assertEquals(Constants.FAIL, captor.getAllValues().get(0).getStatus());
        assertNull(captor.getAllValues().get(1).getStatus(), "未知状态不得被静默标成成功或失败");
    }

    @Test
    @DisplayName("操作日志：落库前按操作 IP 补全操作地点")
    void recordOper_fillsLocationBeforeInsert()
    {
        address.when(() -> AddressUtils.getRealAddressByIP("203.0.113.9")).thenReturn("北京 北京");
        SysOperLog operLog = new SysOperLog();
        operLog.setOperIp("203.0.113.9");

        AsyncFactory.recordOper(operLog).run();

        assertEquals("北京 北京", operLog.getOperLocation());
        verify(operSink).insertOperlog(operLog);
    }

    private SysLogininfor capturedLogininfor()
    {
        ArgumentCaptor<SysLogininfor> captor = ArgumentCaptor.forClass(SysLogininfor.class);
        verify(loginSink).insertLogininfor(captor.capture());
        return captor.getValue();
    }
}
