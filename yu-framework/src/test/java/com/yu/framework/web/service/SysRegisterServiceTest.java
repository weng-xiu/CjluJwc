package com.yu.framework.web.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.RegisterBody;
import com.yu.common.exception.ServiceException;
import com.yu.common.spi.auth.AuthAccountService;
import com.yu.common.spi.auth.AuthConfigService;
import com.yu.common.utils.i18n.MessageUtils;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.common.utils.spring.SpringUtils;
import com.yu.framework.manager.AsyncManager;
import com.yu.framework.manager.factory.AsyncFactory;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SysRegisterServiceTest
{
    private static final String USERNAME = "teacher01";
    private static final String PASSWORD = "StrongPass1";

    @Mock
    private AuthAccountService userService;

    @Mock
    private AuthConfigService configService;

    @Mock
    private CaptchaValidator captchaValidator;

    @InjectMocks
    private SysRegisterService registerService;

    @Test
    @DisplayName("验证码开关启用时先执行验证码校验")
    void validatesCaptchaWhenEnabled()
    {
        RegisterBody body = body(USERNAME, PASSWORD);
        body.setCode("1234");
        body.setUuid("captcha-id");
        when(configService.selectCaptchaEnabled()).thenReturn(true);
        ServiceException error = new ServiceException("captcha");
        doThrow(error).when(captchaValidator).validate(USERNAME, "1234", "captcha-id");

        assertSame(error, assertThrows(ServiceException.class, () -> registerService.register(body)));
        verify(userService, never()).registerUser(any());
    }

    @Test
    @DisplayName("空用户名、空密码与非法用户名长度均被拒绝")
    void rejectsInvalidAccountFields()
    {
        ServiceException emptyName = assertThrows(ServiceException.class,
                () -> registerService.register(body("", PASSWORD)));
        assertEquals("用户名不能为空", emptyName.getMessage());
        ServiceException emptyPassword = assertThrows(ServiceException.class,
                () -> registerService.register(body(USERNAME, "")));
        assertEquals("用户密码不能为空", emptyPassword.getMessage());
        assertThrows(ServiceException.class, () -> registerService.register(body("a", PASSWORD)));
        assertThrows(ServiceException.class, () -> registerService.register(body("a".repeat(21), PASSWORD)));
    }

    @Test
    @DisplayName("密码强度：长度及大小写字母、数字缺一不可")
    void rejectsWeakPasswords()
    {
        String[] weakPasswords = {
                "Short1", "Aa1" + "x".repeat(18), "alllower1", "ALLUPPER1", "NoDigits"
        };
        for (String password : weakPasswords)
        {
            assertThrows(ServiceException.class, () -> registerService.register(body(USERNAME, password)), password);
        }
        verify(userService, never()).registerUser(any());
    }

    @Test
    @DisplayName("重复用户名与持久化失败均转成业务异常")
    void rejectsDuplicateAndPersistenceFailure()
    {
        when(userService.checkUserNameUnique(any())).thenReturn(false);
        ServiceException duplicate = assertThrows(ServiceException.class,
                () -> registerService.register(body(USERNAME, PASSWORD)));
        assertEquals("保存用户'teacher01'失败，注册账号已存在", duplicate.getMessage());

        when(userService.checkUserNameUnique(any())).thenReturn(true);
        when(userService.registerUser(any())).thenReturn(false);
        ServiceException failure = assertThrows(ServiceException.class,
                () -> registerService.register(body(USERNAME, PASSWORD)));
        assertEquals("注册失败,请联系系统管理人员", failure.getMessage());
    }

    @Test
    @DisplayName("成功注册：写入加密密码、昵称与密码更新时间并记录审计")
    void registersUser() throws Exception
    {
        when(userService.checkUserNameUnique(any())).thenReturn(true);
        when(userService.registerUser(any())).thenReturn(true);

        try (MockedStatic<SpringUtils> spring = mockStatic(SpringUtils.class))
        {
            ThreadPoolTaskExecutor executor = mock(ThreadPoolTaskExecutor.class);
            spring.when(() -> SpringUtils.getBean("asyncLogExecutor")).thenReturn(executor);
            try (MockedStatic<AsyncManager> async = mockStatic(AsyncManager.class);
                    MockedStatic<AsyncFactory> factory = mockStatic(AsyncFactory.class);
                    MockedStatic<MessageUtils> messages = mockStatic(MessageUtils.class);
                    MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
            {
                AsyncManager manager = mock(AsyncManager.class);
                async.when(AsyncManager::me).thenReturn(manager);
                security.when(() -> SecurityUtils.encryptPassword(PASSWORD)).thenReturn("encoded-password");

                assertEquals("", registerService.register(body(USERNAME, PASSWORD)));

                ArgumentCaptor<SysUser> captor = ArgumentCaptor.forClass(SysUser.class);
                verify(userService).registerUser(captor.capture());
                SysUser user = captor.getValue();
                assertEquals(USERNAME, user.getUserName());
                assertEquals(USERNAME, user.getNickName());
                assertEquals("encoded-password", user.getPassword());
                org.junit.jupiter.api.Assertions.assertNotNull(user.getPwdUpdateDate());
                verify(manager).execute(null);
            }
        }
    }

    private RegisterBody body(String username, String password)
    {
        RegisterBody body = new RegisterBody();
        body.setUsername(username);
        body.setPassword(password);
        return body;
    }
}
