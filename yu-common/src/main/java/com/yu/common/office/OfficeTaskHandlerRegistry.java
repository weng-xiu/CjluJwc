package com.yu.common.office;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 处理器注册表。重复类型在启动期直接失败，避免任务落到不确定实现。
 */
@Component
public class OfficeTaskHandlerRegistry
{
    private final Map<String, OfficeTaskHandler> handlers = new ConcurrentHashMap<>();

    @Autowired(required = false)
    public void registerHandlers(List<OfficeTaskHandler> candidates)
    {
        for (OfficeTaskHandler handler : candidates)
        {
            OfficeTaskHandler previous = handlers.putIfAbsent(handler.type(), handler);
            if (previous != null)
            {
                throw new IllegalStateException("异步 Office 任务类型重复注册：" + handler.type());
            }
        }
    }

    public boolean contains(String type)
    {
        return type != null && handlers.containsKey(type);
    }

    public OfficeTaskHandler require(String type)
    {
        OfficeTaskHandler handler = handlers.get(type);
        if (handler == null)
        {
            throw new IllegalArgumentException("未注册的异步 Office 任务类型：" + type);
        }
        return handler;
    }

    public String executor(String type)
    {
        return require(type).executor();
    }
}
