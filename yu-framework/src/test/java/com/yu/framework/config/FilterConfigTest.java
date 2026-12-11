package com.yu.framework.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.common.filter.RefererFilter;
import com.yu.common.filter.RepeatableFilter;
import com.yu.common.filter.TraceIdFilter;
import com.yu.common.filter.XssFilter;

/**
 * 过滤器注册配置测试（G5 覆盖率爬坡 · V6.38 · yu-framework）。
 *
 * <p>过滤器顺序决定安全语义：XSS 与防盗链必须最高优先级、traceId 最前建立链路、可重复读过滤器兜底最后；
 * 盯住 4 个注册 Bean 的名称、路径、顺序与初始化参数，防止换路径或改顺序让防护静默失效。</p>
 *
 * @author G5
 */
class FilterConfigTest
{
    private FilterConfig config;

    @BeforeEach
    void setUp()
    {
        config = new FilterConfig();
        ReflectionTestUtils.setField(config, "excludes", "/system/notice,/common/upload");
        ReflectionTestUtils.setField(config, "urlPatterns", "/system/*,/monitor/*");
        ReflectionTestUtils.setField(config, "allowedDomains", "a.example.com,b.example.com");
    }

    @Test
    @DisplayName("XSS 过滤器：最高优先级、路径拆分、排除项进初始化参数")
    void registersXssFilter()
    {
        FilterRegistrationBean registration = config.xssFilterRegistration();

        assertTrue(registration.getFilter() instanceof XssFilter);
        assertEquals("xssFilter", registration.getFilterName());
        assertEquals(FilterRegistrationBean.HIGHEST_PRECEDENCE, registration.getOrder());
        assertEquals(Arrays.asList("/system/*", "/monitor/*"),
                new java.util.ArrayList<>(registration.getUrlPatterns()));
        assertEquals("/system/notice,/common/upload", registration.getInitParameters().get("excludes"));
    }

    @Test
    @DisplayName("防盗链过滤器：只作用于静态资源前缀并携带域名白名单")
    void registersRefererFilter()
    {
        FilterRegistrationBean registration = config.refererFilterRegistration();

        assertTrue(registration.getFilter() instanceof RefererFilter);
        assertEquals("refererFilter", registration.getFilterName());
        assertEquals("/profile/*", new java.util.ArrayList<>(registration.getUrlPatterns()).get(0));
        assertEquals("a.example.com,b.example.com", registration.getInitParameters().get("allowedDomains"));
    }

    @Test
    @DisplayName("可重复读过滤器：全路径、最低优先级")
    void registersRepeatableFilter()
    {
        FilterRegistrationBean registration = config.someFilterRegistration();

        assertTrue(registration.getFilter() instanceof RepeatableFilter);
        assertEquals("repeatableFilter", registration.getFilterName());
        assertEquals("/*", new java.util.ArrayList<>(registration.getUrlPatterns()).get(0));
        assertEquals(FilterRegistrationBean.LOWEST_PRECEDENCE, registration.getOrder());
    }

    @Test
    @DisplayName("链路追踪过滤器：全路径、最高优先级")
    void registersTraceIdFilter()
    {
        FilterRegistrationBean registration = config.traceIdFilterRegistration();

        assertTrue(registration.getFilter() instanceof TraceIdFilter);
        assertEquals("traceIdFilter", registration.getFilterName());
        assertEquals("/*", new java.util.ArrayList<>(registration.getUrlPatterns()).get(0));
        assertEquals(FilterRegistrationBean.HIGHEST_PRECEDENCE, registration.getOrder());
    }
}

