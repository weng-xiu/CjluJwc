package com.yu.generator.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 代码生成配置单元测试（G5 覆盖率爬坡 · V6.43 · yu-generator）。
 *
 * <p>{@link GenConfig} 的 setter 是 {@code @Value} 注入点，写的是 **public static** 字段：
 * Spring 启动时经 {@code generator.yml} → 容器回调 setter → 静态字段 → GenUtils 读取。
 * 这里直接驱动 setter 验证「注入值确实落到静态字段、getter 读的就是同一份」，
 * 避免将来有人把 static 字段改成实例字段后，GenUtils 静默拿到 null 前缀。</p>
 *
 * @author G5
 */
class GenConfigPropertiesTest
{
    @AfterEach
    void reset()
    {
        GenConfig.author = null;
        GenConfig.packageName = null;
        GenConfig.autoRemovePre = false;
        GenConfig.tablePrefix = null;
        GenConfig.allowOverwrite = false;
    }

    @Test
    @DisplayName("setter 写入静态字段，静态 getter 读到同一份值")
    void settersWriteStaticFields()
    {
        GenConfig config = new GenConfig();
        config.setAuthor("yu");
        config.setPackageName("com.yu.system");
        config.setAutoRemovePre(true);
        config.setTablePrefix("sys_,biz_");
        config.setAllowOverwrite(true);

        assertEquals("yu", GenConfig.getAuthor());
        assertEquals("com.yu.system", GenConfig.getPackageName());
        assertTrue(GenConfig.getAutoRemovePre());
        assertEquals("sys_,biz_", GenConfig.getTablePrefix());
        assertTrue(GenConfig.isAllowOverwrite());

        config.setAutoRemovePre(false);
        config.setAllowOverwrite(false);
        assertFalse(GenConfig.getAutoRemovePre());
        assertFalse(GenConfig.isAllowOverwrite());
    }
}
