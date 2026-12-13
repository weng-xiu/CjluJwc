package com.yu.aem.service.impl;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

import com.yu.common.exception.ServiceException;
import com.yu.common.utils.date.DateUtils;

/**
 * 成绩录入开放期控制（A-9：从 {@link AemGradeRecordServiceImpl} 拆出）。
 *
 * @author yu
 */
final class AemGradeEntryWindowSupport
{
    /** 录入窗口时间格式 */
    private static final String ENTRY_PAT = "uuuu-MM-dd HH:mm:ss";

    private AemGradeEntryWindowSupport()
    {
    }

    /**
     * 录入开放期校验。未开启时直接放行；开启后必须配置合法的起止时间，且当前时间须在 [start,end] 内。
     */
    static void checkEntryWindow(boolean enabled, String entryStart, String entryEnd)
    {
        if (!enabled)
        {
            return;
        }
        Date now = DateUtils.getNowDate();
        Date start = parseEntryTime(entryStart);
        Date end = parseEntryTime(entryEnd);
        if (start.after(end))
        {
            throw new ServiceException("成绩录入开放时间不能晚于截止时间");
        }
        if (now.before(start))
        {
            throw new ServiceException("成绩录入未开放，开放时间：" + entryStart);
        }
        if (now.after(end))
        {
            throw new ServiceException("成绩录入已截止（" + entryEnd + "），如需修改请走成绩复核流程");
        }
    }

    static Map<String, Object> status(boolean enabled, String entryStart, String entryEnd)
    {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("enabled", enabled);
        map.put("start", entryStart);
        map.put("end", entryEnd);
        if (!enabled)
        {
            map.put("open", true);
            return map;
        }
        Date now = DateUtils.getNowDate();
        Date start = parseEntryTime(entryStart);
        Date end = parseEntryTime(entryEnd);
        if (start.after(end))
        {
            throw new ServiceException("成绩录入开放时间不能晚于截止时间");
        }
        map.put("open", !now.before(start) && !now.after(end));
        return map;
    }

    private static Date parseEntryTime(String s)
    {
        if (s == null || s.trim().isEmpty())
        {
            throw new ServiceException("成绩录入时间配置不能为空");
        }
        try
        {
            LocalDateTime dateTime = LocalDateTime.parse(s.trim(),
                    DateTimeFormatter.ofPattern(ENTRY_PAT).withResolverStyle(ResolverStyle.STRICT));
            return Date.from(dateTime.atZone(ZoneId.systemDefault()).toInstant());
        }
        catch (DateTimeParseException e)
        {
            throw new ServiceException("成绩录入时间配置非法，应为 yyyy-MM-dd HH:mm:ss：" + s);
        }
    }
}
