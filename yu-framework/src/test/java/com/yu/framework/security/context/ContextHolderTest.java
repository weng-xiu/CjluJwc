package com.yu.framework.security.context;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.yu.framework.datasource.DynamicDataSourceContextHolder;

/**
 * 线程/请求上下文持有者测试（G5 覆盖率爬坡 · V6.34 · yu-framework）。
 *
 * <p>三者都是「写—读—清」的上下文传递原语，一旦泄漏就会串号（数据源串库、权限串接口、身份串用户），
 * 故除常规读写外，额外断言 ThreadLocal 的两个关键语义：清理后回到 null、跨线程不可见。
 * PermissionContextHolder 依附 RequestContextHolder，用 MockHttpServletRequest 构造请求作用域。</p>
 *
 * @author G5
 */
class ContextHolderTest
{
    @AfterEach
    void tearDown()
    {
        DynamicDataSourceContextHolder.clearDataSourceType();
        AuthenticationContextHolder.clearContext();
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    @DisplayName("数据源上下文写入后当前线程可见，清理后为空")
    void dynamicDataSourceContextRoundTrip()
    {
        assertNull(DynamicDataSourceContextHolder.getDataSourceType());

        DynamicDataSourceContextHolder.setDataSourceType("slave");

        assertEquals("slave", DynamicDataSourceContextHolder.getDataSourceType());
        DynamicDataSourceContextHolder.clearDataSourceType();
        assertNull(DynamicDataSourceContextHolder.getDataSourceType());
    }

    @Test
    @DisplayName("数据源上下文不跨线程泄漏")
    void dynamicDataSourceContextIsThreadLocal() throws Exception
    {
        DynamicDataSourceContextHolder.setDataSourceType("master");
        AtomicReference<String> otherThreadValue = new AtomicReference<>("unset");
        Thread worker = new Thread(() -> otherThreadValue.set(DynamicDataSourceContextHolder.getDataSourceType()));
        worker.start();
        worker.join();

        assertNull(otherThreadValue.get());
        assertEquals("master", DynamicDataSourceContextHolder.getDataSourceType());
    }

    @Test
    @DisplayName("认证上下文写入后取回同一实例，清理后为空")
    void authenticationContextRoundTrip()
    {
        assertNull(AuthenticationContextHolder.getContext());
        Authentication authentication = new UsernamePasswordAuthenticationToken("admin", "n/a");

        AuthenticationContextHolder.setContext(authentication);
        assertSame(authentication, AuthenticationContextHolder.getContext());

        AuthenticationContextHolder.clearContext();
        assertNull(AuthenticationContextHolder.getContext());
    }

    @Test
    @DisplayName("权限上下文写入请求作用域后可读回")
    void permissionContextRoundTrip()
    {
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));

        PermissionContextHolder.setContext("tpm:plan:query");

        assertEquals("tpm:plan:query", PermissionContextHolder.getContext());
    }
}
