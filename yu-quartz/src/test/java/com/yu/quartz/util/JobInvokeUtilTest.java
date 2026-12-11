package com.yu.quartz.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import com.yu.common.utils.spring.SpringUtils;
import com.yu.quartz.domain.SysJob;

/**
 * 任务调用工具测试（G5 覆盖率爬坡 · V6.39 · yu-quartz）。
 *
 * <p>invokeTarget 是定时任务唯一的动态入口，锁定：① bean 名/方法名/参数的三段解析；
 * ② 参数类型推断（字符串、布尔、长整型 L、浮点 D、其余整数）与带引号逗号不被拆开；
 * ③ 含包名的类路径走反射实例化、无包名走 Spring Bean；④ 无参/带参两条反射调用链。
 * SpringUtils 用静态 Mock 隔离容器。</p>
 *
 * @author G5
 */
class JobInvokeUtilTest
{
    private MockedStatic<SpringUtils> springUtils;

    @BeforeEach
    void setUp()
    {
        springUtils = mockStatic(SpringUtils.class);
    }

    @AfterEach
    void tearDown()
    {
        springUtils.close();
        Probe.lastArg = null;
        Probe.called = false;
    }

    @Test
    @DisplayName("解析 bean 名与方法名")
    void resolvesBeanAndMethod()
    {
        assertEquals("ryTask", JobInvokeUtil.getBeanName("ryTask.ryNoParams"));
        assertEquals("ryNoParams", JobInvokeUtil.getMethodName("ryTask.ryNoParams"));
        assertEquals("com.yu.quartz.util.Probe", JobInvokeUtil.getBeanName("com.yu.quartz.util.Probe.run('x')"));
        assertEquals("run", JobInvokeUtil.getMethodName("com.yu.quartz.util.Probe.run('x')"));
    }

    @Test
    @DisplayName("无参数返回 null，空括号同样返回 null")
    void resolvesNoParams()
    {
        assertNull(JobInvokeUtil.getMethodParams("ryTask.ryNoParams"));
        assertNull(JobInvokeUtil.getMethodParams("ryTask.run()"));
    }

    @Test
    @DisplayName("参数类型推断：字符串/布尔/长整型/浮点/整数")
    void infersParamTypes()
    {
        List<Object[]> params = JobInvokeUtil.getMethodParams("task.run('abc',true,10L,1.5D,7)");

        assertEquals(5, params.size());
        assertEquals("abc", params.get(0)[0]);
        assertTrue(params.get(0)[1] == String.class);
        assertEquals(Boolean.TRUE, params.get(1)[0]);
        assertTrue(params.get(1)[1] == Boolean.class);
        assertEquals(10L, params.get(2)[0]);
        assertTrue(params.get(2)[1] == Long.class);
        assertEquals(1.5D, params.get(3)[0]);
        assertTrue(params.get(3)[1] == Double.class);
        assertEquals(7, params.get(4)[0]);
        assertTrue(params.get(4)[1] == Integer.class);
    }

    @Test
    @DisplayName("引号内的逗号不拆分参数")
    void keepsQuotedComma()
    {
        List<Object[]> params = JobInvokeUtil.getMethodParams("task.run('a,b')");

        assertEquals(1, params.size());
        assertEquals("a,b", params.get(0)[0]);
    }

    @Test
    @DisplayName("参数类型与参数值按顺序展开")
    void expandsParamArrays()
    {
        List<Object[]> params = JobInvokeUtil.getMethodParams("task.run('x',5)");

        assertEquals(2, JobInvokeUtil.getMethodParamsType(params).length);
        assertTrue(JobInvokeUtil.getMethodParamsType(params)[1] == Integer.class);
        assertEquals("x", JobInvokeUtil.getMethodParamsValue(params)[0]);
    }

    @Test
    @DisplayName("含包名视为类路径，不含包名视为容器 Bean")
    void validatesClassName()
    {
        assertTrue(JobInvokeUtil.isValidClassName("com.yu.Task.run"));
        assertFalse(JobInvokeUtil.isValidClassName("ryTask.run"));
    }

    @Test
    @DisplayName("无包名走 Spring Bean 并调用带参方法")
    void invokesSpringBeanWithParams() throws Exception
    {
        springUtils.when(() -> SpringUtils.getBean("ryTask")).thenReturn(new Probe());
        SysJob job = job("ryTask.run('hello')");

        JobInvokeUtil.invokeMethod(job);

        assertTrue(Probe.called);
        assertEquals("hello", Probe.lastArg);
    }

    @Test
    @DisplayName("含包名走反射实例化并调用无参方法")
    void invokesClassByReflection() throws Exception
    {
        SysJob job = job(Probe.class.getName() + ".run()");

        JobInvokeUtil.invokeMethod(job);

        assertTrue(Probe.called);
        assertNull(Probe.lastArg);
    }

    @Test
    @DisplayName("目标方法不存在时抛 NoSuchMethodException")
    void failsWhenMethodMissing()
    {
        springUtils.when(() -> SpringUtils.getBean("ryTask")).thenReturn(new Probe());
        SysJob job = job("ryTask.notExists");

        assertThrows(NoSuchMethodException.class, () -> JobInvokeUtil.invokeMethod(job));
    }

    private SysJob job(String invokeTarget)
    {
        SysJob job = new SysJob();
        job.setInvokeTarget(invokeTarget);
        return job;
    }

    /** 反射目标：需 public 无参构造 */
    public static class Probe
    {
        static boolean called;

        static String lastArg;

        public Probe()
        {
        }

        public void run()
        {
            called = true;
        }

        public void run(String arg)
        {
            called = true;
            lastArg = arg;
        }
    }
}
