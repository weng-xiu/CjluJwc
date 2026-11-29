package com.yu.common.office;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 异步任务处理器注册表测试：类型唯一且未知类型在运行前失败。
 */
class OfficeTaskHandlerRegistryTest
{
    @Test
    @DisplayName("注册后可查询和获取同一个处理器")
    void register_andRequire()
    {
        OfficeTaskHandlerRegistry registry = new OfficeTaskHandlerRegistry();
        OfficeTaskHandler handler = handler("grade-import");
        registry.registerHandlers(List.of(handler));

        assertTrue(registry.contains("grade-import"));
        assertFalse(registry.contains(null));
        assertSame(handler, registry.require("grade-import"));
        assertEquals(OfficeTaskHandler.EXECUTOR_EXPORT, registry.executor("grade-import"));
    }

    @Test
    @DisplayName("重复类型直接失败，未知类型抛出明确异常")
    void register_rejectsDuplicateAndUnknown()
    {
        OfficeTaskHandlerRegistry registry = new OfficeTaskHandlerRegistry();
        registry.registerHandlers(List.of(handler("grade-import")));

        assertThrows(IllegalStateException.class,
                () -> registry.registerHandlers(List.of(handler("grade-import"))));
        assertThrows(IllegalArgumentException.class, () -> registry.require("missing"));
    }

    @Test
    @DisplayName("处理器可覆盖执行池路由")
    void register_readsExecutorOverride()
    {
        OfficeTaskHandlerRegistry registry = new OfficeTaskHandlerRegistry();
        OfficeTaskHandler handler = new OfficeTaskHandler()
        {
            @Override
            public String type()
            {
                return "ai-chat";
            }

            @Override
            public String executor()
            {
                return EXECUTOR_AI;
            }

            @Override
            public OfficeTaskResult execute(OfficeTaskContext context)
            {
                return OfficeTaskResult.message("{}", 0, 0);
            }
        };
        registry.registerHandlers(List.of(handler));

        assertEquals(OfficeTaskHandler.EXECUTOR_AI, registry.executor("ai-chat"));
    }

    private OfficeTaskHandler handler(String type)
    {
        return new OfficeTaskHandler()
        {
            @Override
            public String type()
            {
                return type;
            }

            @Override
            public OfficeTaskResult execute(OfficeTaskContext context)
            {
                return OfficeTaskResult.message("{}", 0, 0);
            }
        };
    }
}
