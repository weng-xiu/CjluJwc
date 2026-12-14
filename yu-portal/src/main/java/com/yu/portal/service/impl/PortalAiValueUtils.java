package com.yu.portal.service.impl;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.yu.common.utils.text.StringUtils;
import com.yu.system.facade.SystemCollaborationFacade;

/**
 * 门户 AI 数值与配置读取、视图构造工具（A-9：从 {@link PortalAiServiceImpl} 拆出）。
 *
 * @author yu
 */
final class PortalAiValueUtils
{
    private static final Logger log = LoggerFactory.getLogger(PortalAiValueUtils.class);

    private PortalAiValueUtils()
    {
    }

    static Map<Long, Map<String, Object>> mapById(List<Map<String, Object>> rows, String key)
    {
        Map<Long, Map<String, Object>> map = new LinkedHashMap<>();
        if (rows == null)
        {
            return map;
        }
        for (Map<String, Object> row : rows)
        {
            Long id = longOf(num(row, key));
            if (id != null)
            {
                map.put(id, row);
            }
        }
        return map;
    }

    static Double clamp(double v)
    {
        return Math.max(0d, Math.min(1d, v));
    }

    static double dbl(Double v)
    {
        return v == null ? 0d : v;
    }

    static Double num(Map<String, Object> map, String key)
    {
        if (map == null)
        {
            return null;
        }
        Object v = map.get(key);
        if (v == null)
        {
            return null;
        }
        if (v instanceof Number)
        {
            return ((Number) v).doubleValue();
        }
        try
        {
            return Double.parseDouble(v.toString());
        }
        catch (NumberFormatException e)
        {
            log.warn("门户 AI 分析出现非法数值，key={}，value={}", key, v, e);
            return null;
        }
    }

    static String str(Map<String, Object> map, String key)
    {
        if (map == null || map.get(key) == null)
        {
            return null;
        }
        return map.get(key).toString();
    }

    static Long longOf(Double v)
    {
        return v == null ? null : v.longValue();
    }

    static Integer integerOf(Double v)
    {
        return v == null ? null : v.intValue();
    }

    static double round1(double v)
    {
        return Math.round(v * 10d) / 10d;
    }

    static double round2(double v)
    {
        return Math.round(v * 100d) / 100d;
    }

    /** 去掉无意义的小数尾零，便于中文理由阅读 */
    static String trim(double v)
    {
        if (v == Math.floor(v))
        {
            return String.valueOf((long) v);
        }
        return String.valueOf(round2(v));
    }

    static int intConfig(SystemCollaborationFacade configService, String key, int defaultValue)
    {
        return parseConfig(configService.selectConfigByKey(key), defaultValue);
    }

    static double doubleConfig(SystemCollaborationFacade configService, String key, double defaultValue)
    {
        String v = configService.selectConfigByKey(key);
        if (StringUtils.isEmpty(v))
        {
            return defaultValue;
        }
        try
        {
            return Double.parseDouble(v.trim());
        }
        catch (NumberFormatException e)
        {
            log.warn("门户 AI 浮点配置非法，key={}，使用默认值={}", key, defaultValue, e);
            return defaultValue;
        }
    }

    static int parseConfig(String v, int defaultValue)
    {
        if (StringUtils.isEmpty(v))
        {
            return defaultValue;
        }
        try
        {
            return Integer.parseInt(v.trim());
        }
        catch (NumberFormatException e)
        {
            log.warn("门户 AI 整数配置非法，value={}，使用默认值={}", v, defaultValue, e);
            return defaultValue;
        }
    }

    static Map<String, Object> dim(String code, String name, Double value, String text)
    {
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("code", code);
        d.put("name", name);
        d.put("value", value);
        d.put("text", text);
        return d;
    }

    static Map<String, Object> signal(String code, String name, double value, double weight, String detail)
    {
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("code", code);
        s.put("name", name);
        s.put("value", round1(value * 100));
        s.put("weight", weight);
        s.put("detail", detail);
        return s;
    }
}
