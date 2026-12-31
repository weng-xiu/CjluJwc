package com.yu.common.utils.spring;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.aop.framework.Advised;
import org.springframework.aop.framework.AopContext;
import org.springframework.aop.TargetSource;
import org.springframework.context.ApplicationContext;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Spring 静态工具测试：上下文注入、按名/类型取 Bean、AOP 代理判定与回落原对象。
 */
class SpringUtilsTest
{
    @AfterEach
    void resetStaticFields()
    {
        ReflectionTestUtils.setField(SpringUtils.class, "beanFactory", null);
        ReflectionTestUtils.setField(SpringUtils.class, "applicationContext", null);
    }

    @Test
    @DisplayName("postProcessBeanFactory/setApplicationContext：保存静态引用")
    void storesFactoryAndContext()
    {
        SpringUtils utils = new SpringUtils();
        ConfigurableListableBeanFactory beanFactory = mock(ConfigurableListableBeanFactory.class);
        ApplicationContext ctx = mock(ApplicationContext.class);

        utils.postProcessBeanFactory(beanFactory);
        utils.setApplicationContext(ctx);

        assertSame(beanFactory, ReflectionTestUtils.getField(SpringUtils.class, "beanFactory"));
        assertSame(ctx, ReflectionTestUtils.getField(SpringUtils.class, "applicationContext"));
    }

    @Test
    @DisplayName("getBean：按名称与类型均委托 BeanFactory")
    void getBeanByTypeAndName()
    {
        ConfigurableListableBeanFactory beanFactory = mock(ConfigurableListableBeanFactory.class);
        Object byName = new Object();
        String byType = "bean";
        when(beanFactory.getBean(anyString())).thenReturn(byName);
        when(beanFactory.getBean(any(Class.class))).thenReturn(byType);
        new SpringUtils().postProcessBeanFactory(beanFactory);

        assertSame(byName, SpringUtils.getBean("demo"));
        assertSame(byType, SpringUtils.getBean(String.class));
    }

    @Test
    @DisplayName("getAopProxy：目标类匹配返回代理，否则回落原对象")
    void getAopProxySelectsProxyOrInvoker()
    {
        Invoker invoker = new Invoker();
        Advised proxy = mock(Advised.class);
        TargetSource targetSource = mock(TargetSource.class);
        when(proxy.getTargetSource()).thenReturn(targetSource);

        try (MockedStatic<AopContext> aop = mockStatic(AopContext.class))
        {
            aop.when(AopContext::currentProxy).thenReturn(proxy);

            org.mockito.Mockito.doReturn(Invoker.class).when(targetSource).getTargetClass();
            assertSame(proxy, SpringUtils.getAopProxy(invoker));

            org.mockito.Mockito.doReturn(String.class).when(targetSource).getTargetClass();
            assertSame(invoker, SpringUtils.getAopProxy(invoker));
        }
    }

    static class Invoker
    {
    }
}
