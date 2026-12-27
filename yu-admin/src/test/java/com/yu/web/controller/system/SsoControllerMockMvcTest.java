package com.yu.web.controller.system;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.yu.web.sso.SsoLoginService;

/**
 * F8 第三方免登接口契约测试：渠道列表、授权地址、回调换取令牌。
 */
@ExtendWith(MockitoExtension.class)
class SsoControllerMockMvcTest
{
    @Mock
    private SsoLoginService ssoLoginService;

    @InjectMocks
    private SsoController controller;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp()
    {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    @DisplayName("GET /sso/providers：返回已启用渠道列表")
    void providersReturnsList() throws Exception
    {
        when(ssoLoginService.enabledProviders()).thenReturn(List.of(Map.of("code", "wecom", "name", "企业微信")));

        mockMvc.perform(get("/sso/providers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0].code").value("wecom"));
    }

    @Test
    @DisplayName("GET /sso/authorize/{provider}：返回授权地址")
    void authorizeReturnsUrl() throws Exception
    {
        when(ssoLoginService.buildAuthorizeUrl("wecom")).thenReturn("https://open.weixin.qq.com/connect/oauth2/authorize?state=1");

        mockMvc.perform(get("/sso/authorize/wecom"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.authorizeUrl").value("https://open.weixin.qq.com/connect/oauth2/authorize?state=1"));
    }

    @Test
    @DisplayName("POST /sso/login：回调换取令牌，返回 token 键")
    void loginReturnsToken() throws Exception
    {
        when(ssoLoginService.login(anyString(), anyString())).thenReturn("sso-jwt");

        mockMvc.perform(post("/sso/login").param("code", "code-1").param("state", "state-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.token").value("sso-jwt"));
    }
}
