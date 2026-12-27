package com.yu.framework.aspectj;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TimerTask;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.Signature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.validation.BindingResult;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import com.yu.common.annotation.Log;
import com.yu.common.core.domain.entity.SysDept;
import com.yu.common.core.domain.entity.SysOperLog;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.enums.BusinessStatus;
import com.yu.common.enums.BusinessType;
import com.yu.common.enums.OperatorType;
import com.yu.common.utils.ip.IpUtils;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.common.utils.spring.SpringUtils;
import com.yu.framework.manager.AsyncManager;
import com.yu.framework.manager.factory.AsyncFactory;

/**
 * S-9 操作日志脱敏的切面侧验证：证明 {@code LogAspect} 落库前真的走了脱敏，
 * 而不只是 {@code OperLogRedactor} 单测通过。
 *
 * <p>通过纯 Mockito 同时覆盖参数拼装与完整切面链路，并在异步边界捕获待落库日志，
 * 不启动 Spring、异步线程或真实数据库。
 *
 * @author yu
 */
class LogAspectRedactionTest
{
    private static final String ID_PLAIN = "990101199001011234";

    private MockedStatic<SpringUtils> spring;
    private MockedStatic<AsyncManager> async;
    private MockedStatic<AsyncFactory> asyncFactory;
    private MockedStatic<SecurityUtils> security;
    private MockedStatic<IpUtils> ip;
    private AsyncManager asyncManager;
    private TimerTask task;
    private MockHttpServletRequest request;

    @BeforeEach
    void setUp()
    {
        request = new MockHttpServletRequest("POST", "/demo");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        spring = mockStatic(SpringUtils.class);
        ThreadPoolTaskExecutor executor = mock(ThreadPoolTaskExecutor.class);
        spring.when(() -> SpringUtils.getBean("asyncLogExecutor")).thenReturn(executor);
        async = mockStatic(AsyncManager.class);
        asyncManager = mock(AsyncManager.class);
        async.when(AsyncManager::me).thenReturn(asyncManager);
        asyncFactory = mockStatic(AsyncFactory.class);
        task = mock(TimerTask.class);
        asyncFactory.when(() -> AsyncFactory.recordOper(any(SysOperLog.class))).thenReturn(task);
        security = mockStatic(SecurityUtils.class);
        ip = mockStatic(IpUtils.class);
        ip.when(IpUtils::getIpAddr).thenReturn("127.0.0.1");
    }

    @AfterEach
    void tearDown()
    {
        ip.close();
        security.close();
        asyncFactory.close();
        async.close();
        spring.close();
        RequestContextHolder.resetRequestAttributes();
    }

    private static Method privateMethod(String name, Class<?>... types) throws Exception
    {
        Method method = LogAspect.class.getDeclaredMethod(name, types);
        method.setAccessible(true);
        return method;
    }

    @Test
    void masksPiiInSerializedArgs() throws Exception
    {
        LogAspect aspect = new LogAspect();
        Map<String, Object> arg = new LinkedHashMap<>();
        arg.put("idCard", ID_PLAIN);
        arg.put("phonenumber", "13800138000");
        arg.put("studentNo", "2023001234");

        // 注意：必须显式构造参数数组。直接写 invoke(aspect, x, new String[] {}) 时，
        // 编译器会把末尾的 String[] 当成整个可变参数数组，实际传进去的实参个数为 0。
        Object[] invokeArgs = new Object[] { new Object[] { arg }, new String[] {} };
        String out = (String) privateMethod("argsArrayToString", Object[].class, String[].class)
                .invoke(aspect, invokeArgs);

        assertFalse(out.contains(ID_PLAIN), "身份证号不得出现在 oper_param：" + out);
        assertFalse(out.contains("13800138000"), "手机号不得出现在 oper_param：" + out);
        assertTrue(out.contains("2023001234"), "学号属 L2，必须保留：actual=[" + out + "]");
    }

    @Test
    void truncationHappensAfterMasking() throws Exception
    {
        // 长度 12 会切在脱敏结果内部；若顺序写反（先截断），半截身份证明文就会漏出去
        String out = (String) privateMethod("redactAndTrim", String.class, int.class)
                .invoke(new LogAspect(), "{\"idCard\":\"" + ID_PLAIN + "\"}", 12);

        assertFalse(out.contains("990101"), "截断后不得残留证件号前缀：" + out);
        assertTrue(out.startsWith("{\"idCard\":\"*"), "应先脱敏再截断：" + out);
    }

    @Test
    @DisplayName("成功切面完整生成审计日志并脱敏请求、响应参数")
    void recordsSuccessfulOperation() throws Exception
    {
        LogAspect aspect = new LogAspect();
        Log controllerLog = controllerLog(true);
        Map<String, Object> argument = new LinkedHashMap<>();
        argument.put("password", "plain-secret");
        argument.put("secret", "excluded-secret");
        argument.put("idCard", ID_PLAIN);
        argument.put("studentNo", "2023001234");
        JoinPoint joinPoint = joinPoint(argument);
        SysUser user = new SysUser();
        user.setUserName("alice");
        SysDept dept = new SysDept();
        dept.setDeptName("信息学院");
        user.setDept(dept);
        security.when(SecurityUtils::getLoginUser)
                .thenReturn(new LoginUser(user, Collections.emptySet()));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("phonenumber", "13800138000");

        aspect.doBefore(joinPoint, controllerLog);
        aspect.doAfterReturning(joinPoint, controllerLog, result);

        SysOperLog operLog = capturedOperLog();
        verify(asyncManager).execute(task);
        assertEquals(BusinessStatus.SUCCESS.ordinal(), operLog.getStatus());
        assertEquals(BusinessType.UPDATE.ordinal(), operLog.getBusinessType());
        assertEquals(OperatorType.MANAGE.ordinal(), operLog.getOperatorType());
        assertEquals("用户管理", operLog.getTitle());
        assertEquals("alice", operLog.getOperName());
        assertEquals("信息学院", operLog.getDeptName());
        assertEquals("127.0.0.1", operLog.getOperIp());
        assertEquals("/demo", operLog.getOperUrl());
        assertEquals("POST", operLog.getRequestMethod());
        assertEquals(LogAspectRedactionTest.class.getName() + ".update()", operLog.getMethod());
        assertTrue(operLog.getCostTime() >= 0);
        assertFalse(operLog.getOperParam().contains(ID_PLAIN));
        assertFalse(operLog.getOperParam().contains("plain-secret"));
        assertFalse(operLog.getOperParam().contains("excluded-secret"));
        assertTrue(operLog.getOperParam().contains("2023001234"));
        assertFalse(operLog.getJsonResult().contains("13800138000"));
    }

    @Test
    @DisplayName("异常切面记录失败状态和脱敏错误，且不保存已禁用的载荷")
    void recordsFailedOperation() throws Exception
    {
        LogAspect aspect = new LogAspect();
        Log controllerLog = controllerLog(false);
        JoinPoint joinPoint = joinPoint();

        aspect.doBefore(joinPoint, controllerLog);
        aspect.doAfterThrowing(joinPoint, controllerLog,
                new IllegalStateException("duplicate entry " + ID_PLAIN));

        SysOperLog operLog = capturedOperLog();
        verify(asyncManager).execute(task);
        assertEquals(BusinessStatus.FAIL.ordinal(), operLog.getStatus());
        assertFalse(operLog.getErrorMsg().contains(ID_PLAIN));
        assertNull(operLog.getOperName());
        assertNull(operLog.getOperParam());
        assertNull(operLog.getJsonResult());
    }

    @Test
    @DisplayName("查询参数走参数表分支并排除密码字段")
    void recordsQueryParametersWithoutPassword() throws Exception
    {
        request.setMethod("GET");
        request.setParameter("name", "alice");
        request.setParameter("password", "plain-secret");
        SysOperLog operLog = new SysOperLog();
        operLog.setRequestMethod("GET");

        new LogAspect().getControllerMethodDescription(joinPoint(), controllerLog(true), operLog, null);

        assertTrue(operLog.getOperParam().contains("alice"));
        assertFalse(operLog.getOperParam().contains("plain-secret"));
        assertNull(operLog.getJsonResult());
    }

    @Test
    @DisplayName("文件、请求响应和绑定结果参数不会进入操作日志序列化")
    void filtersNonSerializableWebArguments()
    {
        LogAspect aspect = new LogAspect();
        MultipartFile file = mock(MultipartFile.class);
        Map<String, Object> mixedMap = new LinkedHashMap<>();
        mixedMap.put("metadata", "value");
        mixedMap.put("attachment", file);

        assertTrue(aspect.isFilterObject(file));
        assertTrue(aspect.isFilterObject(new MultipartFile[] { file }));
        assertTrue(aspect.isFilterObject(Arrays.asList("metadata", file)));
        assertTrue(aspect.isFilterObject(mixedMap));
        assertTrue(aspect.isFilterObject(request));
        assertTrue(aspect.isFilterObject(new MockHttpServletResponse()));
        assertTrue(aspect.isFilterObject(mock(BindingResult.class)));
        assertFalse(aspect.isFilterObject("metadata"));
        assertFalse(aspect.isFilterObject(new String[] { "metadata" }));
        assertFalse(aspect.isFilterObject(Arrays.asList("first", "second")));
        assertFalse(aspect.isFilterObject(Collections.singletonMap("key", "value")));
    }

    @Test
    @DisplayName("切面自身异常被吞掉并记日志，不影响业务也不落库半截日志")
    void swallowsAspectFailure()
    {
        LogAspect aspect = new LogAspect();
        Log controllerLog = controllerLog(true);
        JoinPoint broken = mock(JoinPoint.class);
        when(broken.getTarget()).thenThrow(new IllegalStateException("aspect boom"));
        aspect.doBefore(broken, controllerLog);

        aspect.doAfterReturning(broken, controllerLog, null);

        verifyNoInteractions(asyncManager);
        asyncFactory.verifyNoInteractions();
    }

    @Test
    @DisplayName("超长参数在脱敏后截断到上限，空参数被跳过")
    void truncatesLongArgsAndSkipsNull() throws Exception
    {
        LogAspect aspect = new LogAspect();
        Object[] params = new Object[] { null, Collections.singletonMap("text", "x".repeat(5000)) };
        Object[] invokeArgs = new Object[] { params, new String[] {} };

        String out = (String) privateMethod("argsArrayToString", Object[].class, String[].class)
                .invoke(aspect, invokeArgs);

        assertEquals(2000, out.length(), "超长参数必须在脱敏后截断到 PARAM_MAX_LENGTH");
    }

    @Test
    @DisplayName("当前用户缺少部门时跳过部门名，GET 无参数请求走空参数表分支")
    void handlesUserWithoutDeptAndEmptyGetParams() throws Exception
    {
        LogAspect aspect = new LogAspect();
        SysUser user = new SysUser();
        user.setUserName("bob");
        security.when(SecurityUtils::getLoginUser).thenReturn(new LoginUser(user, Collections.emptySet()));
        request.setMethod("GET");

        aspect.doBefore(joinPoint(), controllerLog(true));
        aspect.doAfterReturning(joinPoint(), controllerLog(true), null);

        SysOperLog operLog = capturedOperLog();
        assertNull(operLog.getDeptName(), "无部门用户不应写入部门名");
        assertEquals("{}", operLog.getOperParam(), "GET 无查询参数时参数表为空对象");
    }

    private Log controllerLog(boolean saveData)
    {
        Log controllerLog = mock(Log.class);
        when(controllerLog.title()).thenReturn("用户管理");
        when(controllerLog.businessType()).thenReturn(BusinessType.UPDATE);
        when(controllerLog.operatorType()).thenReturn(OperatorType.MANAGE);
        when(controllerLog.isSaveRequestData()).thenReturn(saveData);
        when(controllerLog.isSaveResponseData()).thenReturn(saveData);
        when(controllerLog.excludeParamNames()).thenReturn(new String[] { "secret" });
        return controllerLog;
    }

    private JoinPoint joinPoint(Object... args)
    {
        JoinPoint joinPoint = mock(JoinPoint.class);
        Signature signature = mock(Signature.class);
        when(joinPoint.getTarget()).thenReturn(this);
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.getName()).thenReturn("update");
        when(joinPoint.getArgs()).thenReturn(args);
        return joinPoint;
    }

    private SysOperLog capturedOperLog()
    {
        ArgumentCaptor<SysOperLog> captor = ArgumentCaptor.forClass(SysOperLog.class);
        asyncFactory.verify(() -> AsyncFactory.recordOper(captor.capture()));
        return captor.getValue();
    }
}
