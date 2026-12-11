package com.yu.web.core.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.common.config.RuoYiConfig;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;

/**
 * 接口文档配置单元测试（G5 覆盖率爬坡 · V6.44 · yu-admin）。
 *
 * <p>此前零覆盖。这里钉住三件事：认证方案固定是 header 里的 Bearer apikey
 * （前端拦截器按这个名字回填令牌，改名即全站 401）、文档标题/版本取自
 * {@code ruoyi.name / ruoyi.version}、以及 OpenAPI 上确实挂上了该安全方案。</p>
 *
 * @author G5
 */
class SwaggerConfigTest
{
    private SwaggerConfig swaggerConfig;

    @BeforeEach
    void setUp()
    {
        RuoYiConfig ruoYiConfig = new RuoYiConfig();
        ruoYiConfig.setName("CjluJwc");
        ruoYiConfig.setVersion("3.9.2");

        swaggerConfig = new SwaggerConfig();
        ReflectionTestUtils.setField(swaggerConfig, "ruoyiConfig", ruoYiConfig);
    }

    @Test
    @DisplayName("认证方案：header 中的 Bearer apikey")
    void securityScheme()
    {
        SecurityScheme scheme = swaggerConfig.securityScheme();

        assertEquals(SecurityScheme.Type.APIKEY, scheme.getType());
        assertEquals("Authorization", scheme.getName());
        assertEquals(SecurityScheme.In.HEADER, scheme.getIn());
        assertEquals("Bearer", scheme.getScheme());
    }

    @Test
    @DisplayName("摘要信息：标题固定、联系人取系统名、版本取系统版本号")
    void apiInfo()
    {
        Info info = swaggerConfig.getApiInfo();

        assertEquals("标题：若依管理系统_接口文档", info.getTitle());
        assertEquals("CjluJwc", info.getContact().getName());
        assertEquals("版本号:3.9.2", info.getVersion());
    }

    @Test
    @DisplayName("OpenAPI：挂上 apikey 方案并声明全局安全要求")
    void customOpenApi()
    {
        OpenAPI openAPI = swaggerConfig.customOpenApi();

        assertTrue(openAPI.getComponents().getSecuritySchemes().containsKey("apikey"));
        assertFalse(openAPI.getSecurity().isEmpty());
        assertTrue(openAPI.getSecurity().get(0).containsKey("apikey"));
        assertEquals("版本号:3.9.2", openAPI.getInfo().getVersion());
    }
}
