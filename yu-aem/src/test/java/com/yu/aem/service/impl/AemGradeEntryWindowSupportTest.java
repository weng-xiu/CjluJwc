package com.yu.aem.service.impl;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.yu.common.exception.ServiceException;

/**
 * 成绩录入开放期控制测试：未开启放行，开启后校验起止时间与当前时间窗口。
 */
class AemGradeEntryWindowSupportTest
{
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss");

    private static String at(long hoursFromNow)
    {
        return LocalDateTime.now().plusHours(hoursFromNow).format(FMT);
    }

    @Test
    @DisplayName("未开启录入窗口时直接放行，状态返回 open=true")
    void disabledSkipsAllChecks()
    {
        assertDoesNotThrow(() -> AemGradeEntryWindowSupport.checkEntryWindow(false, null, "bad"));

        Map<String, Object> status = AemGradeEntryWindowSupport.status(false, null, null);
        assertEquals(false, status.get("enabled"));
        assertEquals(true, status.get("open"));
        assertEquals(null, status.get("start"));
        assertEquals(null, status.get("end"));
    }

    @Test
    @DisplayName("开启且当前时间在窗口内时放行，状态返回 open=true")
    void enabledInsideWindowPasses()
    {
        String start = at(-2);
        String end = at(2);

        assertDoesNotThrow(() -> AemGradeEntryWindowSupport.checkEntryWindow(true, start, end));

        Map<String, Object> status = AemGradeEntryWindowSupport.status(true, start, end);
        assertEquals(true, status.get("enabled"));
        assertEquals(true, status.get("open"));
        assertEquals(start, status.get("start"));
        assertEquals(end, status.get("end"));
    }

    @Test
    @DisplayName("开启但窗口已过期时状态返回 open=false，录入校验按截止拒绝")
    void enabledOutsideWindowRejects()
    {
        String pastStart = at(-10);
        String pastEnd = at(-5);

        Map<String, Object> status = AemGradeEntryWindowSupport.status(true, pastStart, pastEnd);
        assertEquals(false, status.get("open"));

        String futureStart = at(5);
        String futureEnd = at(10);
        ServiceException futureEx = assertThrows(ServiceException.class,
                () -> AemGradeEntryWindowSupport.checkEntryWindow(true, futureStart, futureEnd));
        assertTrue(futureEx.getMessage().contains("成绩录入未开放"));

        ServiceException pastEx = assertThrows(ServiceException.class,
                () -> AemGradeEntryWindowSupport.checkEntryWindow(true, pastStart, pastEnd));
        assertTrue(pastEx.getMessage().contains("成绩录入已截止"));
    }

    @Test
    @DisplayName("开始时间晚于截止时间时校验与状态查询都拒绝")
    void startAfterEndRejects()
    {
        String start = at(5);
        String end = at(-5);

        ServiceException checkEx = assertThrows(ServiceException.class,
                () -> AemGradeEntryWindowSupport.checkEntryWindow(true, start, end));
        assertEquals("成绩录入开放时间不能晚于截止时间", checkEx.getMessage());

        ServiceException statusEx = assertThrows(ServiceException.class,
                () -> AemGradeEntryWindowSupport.status(true, start, end));
        assertEquals("成绩录入开放时间不能晚于截止时间", statusEx.getMessage());
    }

    @Test
    @DisplayName("时间配置为空或格式非法时抛出明确业务异常")
    void invalidConfigRejects()
    {
        ServiceException nullEx = assertThrows(ServiceException.class,
                () -> AemGradeEntryWindowSupport.checkEntryWindow(true, null, at(1)));
        assertEquals("成绩录入时间配置不能为空", nullEx.getMessage());

        ServiceException blankEx = assertThrows(ServiceException.class,
                () -> AemGradeEntryWindowSupport.checkEntryWindow(true, "   ", at(1)));
        assertEquals("成绩录入时间配置不能为空", blankEx.getMessage());

        ServiceException formatEx = assertThrows(ServiceException.class,
                () -> AemGradeEntryWindowSupport.checkEntryWindow(true, "2026/01/01", at(1)));
        assertTrue(formatEx.getMessage().contains("成绩录入时间配置非法"));

        ServiceException statusEx = assertThrows(ServiceException.class,
                () -> AemGradeEntryWindowSupport.status(true, at(-1), "2026-13-40 99:99:99"));
        assertTrue(statusEx.getMessage().contains("成绩录入时间配置非法"));
    }

    @Test
    @DisplayName("status 窗口未开始同样返回 open=false")
    void statusBeforeStartReturnsClosed()
    {
        String start = at(5);
        String end = at(10);

        Map<String, Object> status = AemGradeEntryWindowSupport.status(true, start, end);
        assertFalse((Boolean) status.get("open"), "未到开放时间时状态应为未开放");
    }
}
