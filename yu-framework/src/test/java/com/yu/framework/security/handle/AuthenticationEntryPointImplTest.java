package com.yu.framework.security.handle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;

import com.yu.common.constant.HttpStatus;

/**
 * 未认证入口处理器测试（G5 覆盖率爬坡 · V8.16 · yu-framework）。
 *
 * <p>锁定未登录访问受保护接口时返回统一 401 JSON 且回显请求路径，便于前端识别与排查。</p>
 *
 * @author G5
 */
class AuthenticationEntryPointImplTest
{
    @Test
    @DisplayName("未认证访问：返回 401 JSON 并回显请求路径")
    void commenceRendersUnauthorizedJson() throws Exception
    {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/system/user/list");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new AuthenticationEntryPointImpl().commence(request, response, new BadCredentialsException("bad"));

        assertEquals(200, response.getStatus(), "HTTP 状态沿用若依约定，业务码由 JSON 体承载");
        assertTrue(response.getContentType() != null && response.getContentType().startsWith("application/json"));
        String body = response.getContentAsString();
        assertTrue(body.contains("\"code\":" + HttpStatus.UNAUTHORIZED), "响应体需带 401 业务码：" + body);
        assertTrue(body.contains("/system/user/list"), "响应体需回显请求路径：" + body);
        assertTrue(body.contains("认证失败"), "响应体需带可读提示：" + body);
    }
}
