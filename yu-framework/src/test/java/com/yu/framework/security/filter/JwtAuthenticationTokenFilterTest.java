package com.yu.framework.security.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.util.HashSet;
import java.util.Set;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.framework.web.service.TokenService;

/**
 * JWT 认证过滤器测试（G5 覆盖率爬坡 · V8.13 · yu-framework）。
 *
 * <p>过滤器是整条无状态认证链的入口，锁定：① 有效令牌刷新后写入安全上下文并放行；
 * ② 无令牌只放行、不刷新不写上下文；③ 已认证请求不重复刷新、不覆盖已有认证。</p>
 *
 * @author G5
 */
class JwtAuthenticationTokenFilterTest
{
    private TokenService tokenService;

    private JwtAuthenticationTokenFilter filter;

    private MockHttpServletRequest request;

    private MockHttpServletResponse response;

    private RecordingFilterChain chain;

    @BeforeEach
    void setUp()
    {
        tokenService = mock(TokenService.class);
        filter = new JwtAuthenticationTokenFilter();
        ReflectionTestUtils.setField(filter, "tokenService", tokenService);
        request = new MockHttpServletRequest("GET", "/api/profile");
        response = new MockHttpServletResponse();
        chain = new RecordingFilterChain();
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown()
    {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("有效令牌刷新后写入安全上下文并放行后续过滤链")
    void validTokenAuthenticatesAndContinues() throws Exception
    {
        LoginUser loginUser = newLoginUser();
        when(tokenService.getLoginUser(request)).thenReturn(loginUser);

        filter.doFilterInternal(request, response, chain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertSame(loginUser, authentication.getPrincipal());
        assertEquals(1, authentication.getAuthorities().size());
        verify(tokenService).verifyToken(loginUser);
        assertTrue(chain.invoked, "认证流程结束后必须继续过滤链");
    }

    @Test
    @DisplayName("无令牌时仅放行，不刷新令牌也不写上下文")
    void noTokenJustContinues() throws Exception
    {
        when(tokenService.getLoginUser(request)).thenReturn(null);

        filter.doFilterInternal(request, response, chain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(tokenService, never()).verifyToken(any());
        assertTrue(chain.invoked);
    }

    @Test
    @DisplayName("已认证请求不重复刷新、不覆盖已有认证")
    void existingAuthenticationShortCircuits() throws Exception
    {
        LoginUser loginUser = newLoginUser();
        when(tokenService.getLoginUser(request)).thenReturn(loginUser);
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken("already", null));

        filter.doFilterInternal(request, response, chain);

        assertSame("already", SecurityContextHolder.getContext().getAuthentication().getPrincipal());
        verify(tokenService, never()).verifyToken(any());
        assertTrue(chain.invoked);
    }

    private LoginUser newLoginUser()
    {
        SysUser user = new SysUser();
        user.setUserId(7L);
        user.setUserName("zhangsan");
        Set<String> permissions = new HashSet<>();
        permissions.add("system:user:list");
        LoginUser loginUser = new LoginUser(user, permissions);
        loginUser.setUserId(7L);
        loginUser.setToken("session-uuid");
        return loginUser;
    }

    private static class RecordingFilterChain implements FilterChain
    {
        private boolean invoked;

        @Override
        public void doFilter(ServletRequest request, ServletResponse response) throws IOException, ServletException
        {
            invoked = true;
        }
    }
}
