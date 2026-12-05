package com.yu.quartz.task;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 定时任务调度测试 Bean 测试（G5 覆盖率爬坡 · V6.29 · yu-quartz）。
 *
 * <p>{@link RyTask} 是若依自带的调度联调样例，三个方法仅向标准输出打印，无容器依赖。
 * 本测试重定向 {@code System.out} 捕获输出，锁定「多参/有参/无参」三种调用都能正常执行且打印预期内容。</p>
 *
 * @author G5
 */
class RyTaskTest
{
    private final PrintStream originalOut = System.out;
    private ByteArrayOutputStream captured;

    @BeforeEach
    void redirectOut()
    {
        captured = new ByteArrayOutputStream();
        System.setOut(new PrintStream(captured, true, StandardCharsets.UTF_8));
    }

    @AfterEach
    void restoreOut()
    {
        System.setOut(originalOut);
    }

    private String output()
    {
        return captured.toString(StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("ryMultipleParams：五种参数类型组合正常格式化打印，不抛异常")
    void ryMultipleParams_printsAllTypes()
    {
        RyTask task = new RyTask();

        assertDoesNotThrow(() -> task.ryMultipleParams("abc", Boolean.TRUE, 10L, 1.5D, 7));

        String out = output();
        assertTrue(out.contains("abc"));
        assertTrue(out.contains("执行多参方法"));
    }

    @Test
    @DisplayName("ryParams：有参方法打印入参内容")
    void ryParams_printsParam()
    {
        RyTask task = new RyTask();

        task.ryParams("hello");

        assertTrue(output().contains("hello"));
        assertTrue(output().contains("执行有参方法"));
    }

    @Test
    @DisplayName("ryNoParams：无参方法正常打印")
    void ryNoParams_printsMessage()
    {
        RyTask task = new RyTask();

        task.ryNoParams();

        assertTrue(output().contains("执行无参方法"));
    }
}
