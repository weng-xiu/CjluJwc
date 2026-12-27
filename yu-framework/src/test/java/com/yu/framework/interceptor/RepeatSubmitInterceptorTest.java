package com.yu.framework.interceptor;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;

import com.yu.common.annotation.RepeatSubmit;

/**
 * 防重复提交拦截器骨架测试（G5 覆盖率爬坡 · V8.13 · yu-framework）。
 *
 * <p>重复提交会造成重复选课、重复缴费等真实副作用。这里锁定基类 {@code preHandle} 的分流：
 * ① 静态资源等非控制器方法直接放行；② 未标注 {@link RepeatSubmit} 的方法直接放行；
 * ③ 标注且未判重时放行；④ 标注且判为重复时回写提示并中断请求。</p>
 *
 * @author G5
 */
class RepeatSubmitInterceptorTest
{
    @Test
    @DisplayName("非控制器方法（静态资源等）直接放行，不进入判重")
    void nonHandlerMethodPasses() throws Exception
    {
        RecordingInterceptor interceptor = new RecordingInterceptor(false);

        assertTrue(interceptor.preHandle(new MockHttpServletRequest(), new MockHttpServletResponse(), new Object()));
        assertFalse(interceptor.checked, "非 HandlerMethod 不应触发判重");
    }

    @Test
    @DisplayName("未标注防重复注解的方法直接放行，不进入判重")
    void methodWithoutAnnotationPasses() throws Exception
    {
        RecordingInterceptor interceptor = new RecordingInterceptor(true);
        HandlerMethod handler = new HandlerMethod(new SampleController(), "plain");

        assertTrue(interceptor.preHandle(new MockHttpServletRequest(), new MockHttpServletResponse(), handler));
        assertFalse(interceptor.checked, "无 @RepeatSubmit 不应触发判重");
    }

    @Test
    @DisplayName("标注防重复注解且未判重时放行")
    void annotatedButNotRepeatPasses() throws Exception
    {
        RecordingInterceptor interceptor = new RecordingInterceptor(false);
        HandlerMethod handler = new HandlerMethod(new SampleController(), "submit");

        assertTrue(interceptor.preHandle(new MockHttpServletRequest(), new MockHttpServletResponse(), handler));
        assertTrue(interceptor.checked, "标注 @RepeatSubmit 后必须进入判重");
    }

    @Test
    @DisplayName("标注防重复注解且判为重复时回写提示并中断请求")
    void annotatedRepeatBlocks() throws Exception
    {
        RecordingInterceptor interceptor = new RecordingInterceptor(true);
        HandlerMethod handler = new HandlerMethod(new SampleController(), "submit");
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean passed = interceptor.preHandle(new MockHttpServletRequest(), response, handler);

        assertFalse(passed, "判为重复提交必须中断请求");
        assertTrue(response.getContentAsString().contains("不允许重复提交"),
                "应回写注解上的提示，实际=" + response.getContentAsString());
        assertTrue(interceptor.checked);
    }

    /** 判重结果可控的测试替身 */
    private static class RecordingInterceptor extends RepeatSubmitInterceptor
    {
        private final boolean repeat;

        private boolean checked;

        RecordingInterceptor(boolean repeat)
        {
            this.repeat = repeat;
        }

        @Override
        public boolean isRepeatSubmit(HttpServletRequest request, RepeatSubmit annotation)
        {
            this.checked = true;
            return repeat;
        }
    }

    /** 提供标注与未标注两种处理器方法 */
    static class SampleController
    {
        public void plain()
        {
        }

        @RepeatSubmit
        public void submit()
        {
        }
    }
}
