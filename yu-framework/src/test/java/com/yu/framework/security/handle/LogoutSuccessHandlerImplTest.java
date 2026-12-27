package com.yu.framework.security.handle;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.TimerTask;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.common.constant.CacheConstants;
import com.yu.common.constant.Constants;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.core.redis.RedisCache;
import com.yu.common.utils.i18n.MessageUtils;
import com.yu.common.utils.spring.SpringUtils;
import com.yu.framework.manager.AsyncManager;
import com.yu.framework.manager.factory.AsyncFactory;
import com.yu.framework.web.service.TokenService;

/**
 * 退出成功处理器测试（G5 覆盖率爬坡 · V8.15 · yu-framework）。
 *
 * <p>退出若漏清缓存，会让已注销用户的身份、密码错误计数残留。锁定：① 有会话时删令牌、清用户名/用户 ID/密码错误计数三类缓存并异步记退出审计；
 * ② 无会话只回成功、不清理；③ 用户 ID 缺失时跳过按 ID 的缓存，其余照清。</p>
 *
 * @author G5
 */
class LogoutSuccessHandlerImplTest
{
    private TokenService tokenService;

    private RedisCache redisCache;

    private LogoutSuccessHandlerImpl handler;

    private MockedStatic<SpringUtils> spring;

    private MockedStatic<AsyncManager> async;

    private MockedStatic<AsyncFactory> asyncFactory;

    private MockedStatic<MessageUtils> messages;

    private AsyncManager asyncManager;

    @BeforeEach
    void setUp()
    {
        tokenService = mock(TokenService.class);
        redisCache = mock(RedisCache.class);
        handler = new LogoutSuccessHandlerImpl();
        ReflectionTestUtils.setField(handler, "tokenService", tokenService);
        ReflectionTestUtils.setField(handler, "redisCache", redisCache);
        spring = mockStatic(SpringUtils.class);
        spring.when(() -> SpringUtils.getBean("asyncLogExecutor")).thenReturn(mock(ThreadPoolTaskExecutor.class));
        async = mockStatic(AsyncManager.class);
        asyncManager = mock(AsyncManager.class);
        async.when(AsyncManager::me).thenReturn(asyncManager);
        asyncFactory = mockStatic(AsyncFactory.class);
        asyncFactory.when(() -> AsyncFactory.recordLogininfor(anyString(), anyString(), anyString()))
                .thenReturn(mock(TimerTask.class));
        messages = mockStatic(MessageUtils.class);
        messages.when(() -> MessageUtils.message("user.logout.success")).thenReturn("退出成功");
    }

    @AfterEach
    void tearDown()
    {
        messages.close();
        asyncFactory.close();
        async.close();
        spring.close();
    }

    @Test
    @DisplayName("已登录用户退出：删令牌、清三类缓存并异步记退出审计")
    void logoutClearsCachesAndRecordsAudit() throws Exception
    {
        LoginUser loginUser = loginUser(7L, "zhangsan", "session-uuid");
        when(tokenService.getLoginUser(any())).thenReturn(loginUser);
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onLogoutSuccess(new MockHttpServletRequest(), response, null);

        verify(tokenService).delLoginUser("session-uuid");
        verify(redisCache).deleteObject(CacheConstants.SYS_USER_NAME_KEY + "zhangsan");
        verify(redisCache).deleteObject(CacheConstants.SYS_USER_ID_KEY + 7L);
        verify(redisCache).deleteObject(CacheConstants.PWD_ERR_CNT_KEY + "zhangsan");
        verify(asyncManager).execute(any(TimerTask.class));
        asyncFactory.verify(() -> AsyncFactory.recordLogininfor(eq("zhangsan"), eq(Constants.LOGOUT), eq("退出成功")));
        assertTrue(response.getContentAsString().contains("退出成功"));
    }

    @Test
    @DisplayName("无登录会话时只回成功，不清理缓存也不记审计")
    void logoutWithoutSessionJustResponds() throws Exception
    {
        when(tokenService.getLoginUser(any())).thenReturn(null);
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onLogoutSuccess(new MockHttpServletRequest(), response, null);

        verifyNoInteractions(redisCache, asyncManager);
        verify(tokenService, never()).delLoginUser(any());
        assertTrue(response.getContentAsString().contains("退出成功"));
    }

    @Test
    @DisplayName("用户 ID 缺失时跳过按 ID 的缓存清理，其余缓存照常清理")
    void logoutWithoutUserIdSkipsIdCache() throws Exception
    {
        LoginUser loginUser = loginUser(null, "lisi", "session-2");
        when(tokenService.getLoginUser(any())).thenReturn(loginUser);
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onLogoutSuccess(new MockHttpServletRequest(), response, null);

        verify(tokenService).delLoginUser("session-2");
        verify(redisCache).deleteObject(CacheConstants.SYS_USER_NAME_KEY + "lisi");
        verify(redisCache).deleteObject(CacheConstants.PWD_ERR_CNT_KEY + "lisi");
        verifyNoMoreInteractions(redisCache);
        assertTrue(response.getContentAsString().contains("退出成功"));
    }

    private LoginUser loginUser(Long userId, String userName, String token)
    {
        SysUser user = new SysUser();
        user.setUserId(userId);
        user.setUserName(userName);
        LoginUser loginUser = new LoginUser(user, Collections.emptySet());
        loginUser.setUserId(userId);
        loginUser.setToken(token);
        return loginUser;
    }
}
