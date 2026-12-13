package com.yu.system.service.impl;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.apache.velocity.VelocityContext;
import org.apache.velocity.app.VelocityEngine;
import org.apache.velocity.runtime.RuntimeConstants;
import org.apache.velocity.runtime.resource.loader.StringResourceLoader;
import org.apache.velocity.runtime.resource.util.StringResourceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.yu.common.exception.ServiceException;
import com.yu.common.utils.text.StringUtils;

/**
 * 打印模板渲染与快照安全工具（A-9：从 {@link SysPrintServiceImpl} 拆出）。
 *
 * <p>渲染链路：全量 HTML 转义 → Velocity 字符串模板渲染；快照链路：递归规范化 → JSON → SHA-256。</p>
 *
 * @author yu
 */
final class PrintRenderUtils
{
    private static final Logger log = LoggerFactory.getLogger(PrintRenderUtils.class);

    /** Velocity 引擎（字符串资源模式，无磁盘模板） */
    private static final VelocityEngine VELOCITY;

    static
    {
        VELOCITY = new VelocityEngine();
        VELOCITY.setProperty(RuntimeConstants.RESOURCE_LOADERS, "string");
        VELOCITY.setProperty("resource.loader.string.class", StringResourceLoader.class.getName());
        VELOCITY.setProperty("resource.loader.string.repository.init", StringResourceRepository.class.getName());
        VELOCITY.setProperty("resource.loader.string.repository.instance.name", "printTemplateRepo");
        VELOCITY.setProperty("resource.loader.string.repository.static", "false");
        VELOCITY.setProperty(RuntimeConstants.INPUT_ENCODING, "UTF-8");
        VELOCITY.setProperty("runtime.string.literal", "true");
        VELOCITY.init();
    }

    /** 快照序列化器：Map 按 key 排序保证哈希可复现 */
    private static final ObjectMapper SNAPSHOT_MAPPER = new ObjectMapper()
            .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS);

    private PrintRenderUtils()
    {
    }

    static String renderHtml(String content, Map<String, Object> ctx)
    {
        try
        {
            VelocityContext velocityContext = new VelocityContext();
            ctx.forEach(velocityContext::put);
            java.io.StringWriter writer = new java.io.StringWriter();
            // 字符串字面量模式：第一个参数即模板内容
            VELOCITY.evaluate(velocityContext, writer, "printTemplate", content);
            return writer.toString();
        }
        catch (Exception e)
        {
            log.error("打印模板渲染失败", e);
            throw new ServiceException("模板渲染失败：" + e.getMessage());
        }
    }

    /** 递归对模型字符串做 HTML 转义，防止业务数据注入模板 */
    @SuppressWarnings("unchecked")
    static Map<String, Object> escapeModel(Map<String, Object> model)
    {
        Map<String, Object> out = new HashMap<>();
        model.forEach((k, v) -> out.put(k, escapeValue(v)));
        return out;
    }

    @SuppressWarnings("unchecked")
    private static Object escapeValue(Object v)
    {
        if (v == null)
        {
            return "";
        }
        if (v instanceof Map)
        {
            Map<String, Object> m = new HashMap<>();
            ((Map<String, Object>) v).forEach((k, val) -> m.put(k, escapeValue(val)));
            return m;
        }
        if (v instanceof List)
        {
            List<Object> list = new ArrayList<>();
            for (Object item : (List<Object>) v)
            {
                list.add(escapeValue(item));
            }
            return list;
        }
        return escapeHtml(String.valueOf(v));
    }

    private static String escapeHtml(String s)
    {
        if (s.isEmpty())
        {
            return s;
        }
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    /** 规范化模型（null→空串、递归 TreeMap），用于快照与哈希 */
    @SuppressWarnings("unchecked")
    static Object canonical(Object v)
    {
        if (v == null)
        {
            return "";
        }
        if (v instanceof Map)
        {
            TreeMap<String, Object> tm = new TreeMap<>();
            ((Map<String, Object>) v).forEach((k, val) -> tm.put(k, canonical(val)));
            return tm;
        }
        if (v instanceof List)
        {
            List<Object> list = new ArrayList<>();
            for (Object item : (List<Object>) v)
            {
                list.add(canonical(item));
            }
            return list;
        }
        return String.valueOf(v);
    }

    static String toJson(Object obj)
    {
        try
        {
            return SNAPSHOT_MAPPER.writeValueAsString(obj);
        }
        catch (Exception e)
        {
            throw new ServiceException("凭证快照序列化失败");
        }
    }

    static String sha256(String text)
    {
        try
        {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash)
            {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        }
        catch (Exception e)
        {
            throw new ServiceException("计算凭证摘要失败");
        }
    }

    /** 从凭证快照反查发放时学期。 */
    static Long semesterIdOf(String snapshot, Long recordId)
    {
        try
        {
            if (StringUtils.isNotEmpty(snapshot))
            {
                Map<?, ?> snap = SNAPSHOT_MAPPER.readValue(snapshot, Map.class);
                Object sem = snap.get("semesterId");
                if (sem != null)
                {
                    return Long.valueOf(String.valueOf(sem));
                }
            }
        }
        catch (Exception e)
        {
            log.warn("解析凭证快照学期失败 recordId={}: {}", recordId, e.getMessage());
        }
        return null;
    }

    static String maskName(String name)
    {
        if (StringUtils.isEmpty(name))
        {
            return "";
        }
        if (name.length() == 1)
        {
            return name;
        }
        if (name.length() == 2)
        {
            return name.charAt(0) + "*";
        }
        return name.charAt(0) + "*".repeat(name.length() - 2) + name.charAt(name.length() - 1);
    }
}
