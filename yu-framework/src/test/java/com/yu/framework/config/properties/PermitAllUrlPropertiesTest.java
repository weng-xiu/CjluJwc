package com.yu.framework.config.properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import com.yu.common.annotation.Anonymous;

/**
 * 匿名访问白名单扫描测试（G5 覆盖率爬坡 · V8.14 · yu-framework）。
 *
 * <p>白名单扫描决定哪些接口绕过鉴权，多扫等于越权放行、少扫等于正常请求被拒。锁定：
 * ① 方法级 {@link Anonymous} 的路径变量替换为通配符；② 类级 {@link Anonymous} 整类放行；
 * ③ 未标注路径不得进入白名单。</p>
 *
 * @author G5
 */
class PermitAllUrlPropertiesTest
{
    @Test
    @DisplayName("收集方法与类上 @Anonymous 的路径，并把路径变量替换为通配符")
    void collectsAnonymousUrls() throws Exception
    {
        Map<RequestMappingInfo, HandlerMethod> handlers = new LinkedHashMap<>();
        handlers.put(RequestMappingInfo.paths("/api/open/{id}").methods(RequestMethod.GET).build(),
                new HandlerMethod(new OpenController(), OpenController.class.getMethod("open")));
        handlers.put(RequestMappingInfo.paths("/api/closed").methods(RequestMethod.GET).build(),
                new HandlerMethod(new OpenController(), OpenController.class.getMethod("closed")));
        handlers.put(RequestMappingInfo.paths("/api/class/open").methods(RequestMethod.GET).build(),
                new HandlerMethod(new OpenClassController(), OpenClassController.class.getMethod("anything")));

        RequestMappingHandlerMapping mapping = mock(RequestMappingHandlerMapping.class);
        when(mapping.getHandlerMethods()).thenReturn(handlers);
        ApplicationContext context = mock(ApplicationContext.class);
        when(context.getBean("requestMappingHandlerMapping", RequestMappingHandlerMapping.class))
                .thenReturn(mapping);

        PermitAllUrlProperties properties = new PermitAllUrlProperties();
        properties.setApplicationContext(context);
        properties.afterPropertiesSet();

        List<String> urls = properties.getUrls();
        assertEquals(2, urls.size());
        assertTrue(urls.contains("/api/open/*"), "方法级 @Anonymous 的路径变量应替换为通配符");
        assertTrue(urls.contains("/api/class/open"), "类级 @Anonymous 应整类放行");
        assertFalse(urls.contains("/api/closed"), "未标注 @Anonymous 的路径不得放行");
    }

    static class OpenController
    {
        @Anonymous
        public void open()
        {
        }

        public void closed()
        {
        }
    }

    @Anonymous
    static class OpenClassController
    {
        public void anything()
        {
        }
    }
}
