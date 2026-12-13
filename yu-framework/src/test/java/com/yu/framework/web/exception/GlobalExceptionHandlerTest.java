package com.yu.framework.web.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindException;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingPathVariableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.core.MethodParameter;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import com.yu.common.constant.HttpStatus;
import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.exception.DemoModeException;
import com.yu.common.exception.ServiceException;

/**
 * 全局异常处理器测试（G5 覆盖率爬坡 · V6.38 · yu-framework）。
 *
 * <p>异常兜底直接决定前端看到的错误文案与状态码，锁定：① 权限/方法不支持/路径变量缺失/参数类型不匹配分别回明确提示；
 * ② 业务异常带 code 时回该 code，不带时回默认；③ 唯一键冲突只回统一提示、不透 MySQL 原文；
 * ④ 上传超限回 10MB 口径提示；⑤ 运行时/系统异常回原始 message；⑥ 校验异常取第一条默认提示。</p>
 *
 * @author G5
 */
class GlobalExceptionHandlerTest
{
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/test/path");

    @Test
    @DisplayName("权限不足回 403 与统一提示")
    void handlesAccessDenied()
    {
        AjaxResult result = handler.handleAccessDeniedException(new AccessDeniedException("denied"), request);

        assertEquals(HttpStatus.FORBIDDEN, result.get("code"));
        assertEquals("没有权限，请联系管理员授权", result.get("msg"));
    }

    @Test
    @DisplayName("请求方式不支持回原异常信息")
    void handlesMethodNotSupported()
    {
        AjaxResult result = handler.handleHttpRequestMethodNotSupported(
                new HttpRequestMethodNotSupportedException("POST"), request);

        assertTrue(String.valueOf(result.get("msg")).contains("POST"));
    }

    @Test
    @DisplayName("业务异常带 code 用该 code，不带用默认 code")
    void handlesServiceException()
    {
        AjaxResult withCode = handler.handleServiceException(new ServiceException("业务失败", 601), request);
        assertEquals(601, withCode.get("code"));
        assertEquals("业务失败", withCode.get("msg"));

        AjaxResult withoutCode = handler.handleServiceException(new ServiceException("普通失败"), request);
        assertEquals(HttpStatus.ERROR, withoutCode.get("code"));
        assertEquals("普通失败", withoutCode.get("msg"));
    }

    @Test
    @DisplayName("路径变量缺失回变量名")
    void handlesMissingPathVariable() throws Exception
    {
        MethodParameter parameter = new MethodParameter(
                GlobalExceptionHandlerTest.class.getDeclaredMethod("sample", String.class), 0);
        MissingPathVariableException exception = new MissingPathVariableException("id", parameter);

        AjaxResult result = handler.handleMissingPathVariableException(exception, request);

        assertTrue(String.valueOf(result.get("msg")).contains("[id]"));
    }

    /** 仅作为 MethodParameter 载体 */
    public void sample(String id)
    {
        // 测试签名占位
    }

    @Test
    @DisplayName("参数类型不匹配回参数名、要求类型与输入值")
    void handlesTypeMismatch()
    {
        MethodArgumentTypeMismatchException exception = new MethodArgumentTypeMismatchException(
                "wrong-value", Long.class, "id", null, null);

        AjaxResult result = handler.handleMethodArgumentTypeMismatchException(exception, request);

        String message = String.valueOf(result.get("msg"));
        assertTrue(message.contains("id"));
        assertTrue(message.contains("java.lang.Long"));
        assertTrue(message.contains("wrong-value"));
    }

    @Test
    @DisplayName("唯一键冲突只回统一提示，不透出键名与取值")
    void handlesDuplicateKey()
    {
        DuplicateKeyException exception = new DuplicateKeyException("Duplicate entry '13800000000' for key 'uk_phone'");

        AjaxResult result = handler.handleDuplicateKeyException(exception, request);

        assertEquals("数据已存在，请勿重复提交", result.get("msg"));
    }

    @Test
    @DisplayName("运行时异常与系统异常回原始 message")
    void handlesRuntimeAndCheckedException()
    {
        assertEquals("boom", handler.handleRuntimeException(new IllegalStateException("boom"), request).get("msg"));
        assertEquals("checked", handler.handleException(new Exception("checked"), request).get("msg"));
    }

    @Test
    @DisplayName("绑定异常取第一条默认提示")
    void handlesBindException()
    {
        BindException exception = new BindException(new Object(), "form");
        exception.addError(new ObjectError("form", "方案名称不能为空"));

        assertEquals("方案名称不能为空", handler.handleBindException(exception).get("msg"));
    }

    @Test
    @DisplayName("参数校验异常取字段错误提示")
    void handlesMethodArgumentNotValid() throws Exception
    {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new PlanForm(), "form");
        bindingResult.rejectValue("planName", "notBlank", "方案名称不能为空");
        MethodParameter parameter = new MethodParameter(
                GlobalExceptionHandlerTest.class.getDeclaredMethod("sample", String.class), 0);
        MethodArgumentNotValidException exception = new MethodArgumentNotValidException(parameter, bindingResult);

        Object result = handler.handleMethodArgumentNotValidException(exception);

        assertEquals("方案名称不能为空", ((AjaxResult) result).get("msg"));
    }

    /** 用于字段校验的载体 */
    public static class PlanForm
    {
        private String planName;

        public String getPlanName()
        {
            return planName;
        }

        public void setPlanName(String planName)
        {
            this.planName = planName;
        }
    }

    @Test
    @DisplayName("演示模式异常与上传超限回固定文案")
    void handlesDemoModeAndUploadLimit()
    {
        assertEquals("演示模式，不允许操作", handler.handleDemoModeException(new DemoModeException()).get("msg"));
        assertEquals("上传文件过大，单个文件不得超过 10MB，请压缩后重试",
                handler.handleMaxUploadSizeExceededException(new MaxUploadSizeExceededException(20L), request)
                        .get("msg"));
    }
}
