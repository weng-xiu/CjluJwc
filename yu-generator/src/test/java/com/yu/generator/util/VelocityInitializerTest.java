package com.yu.generator.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;

import java.util.Properties;

import org.apache.velocity.app.Velocity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import com.yu.common.constant.Constants;

/**
 * Velocity 引擎初始化单元测试（G5 覆盖率爬坡 · V6.43 · yu-generator）。
 *
 * <p>{@link VelocityInitializer#initVelocity()} 是「模板渲染前必过的一道门」：
 * 正常路径由 GenTableServiceImplTest 的真渲染覆盖，这里补的是失败路径——
 * 引擎初始化异常必须转成 {@link RuntimeException} 抛出，而不是被吞掉后
 * 让后面的 {@code Velocity.getTemplate} 在无引擎状态下 NPE。</p>
 *
 * @author G5
 */
class VelocityInitializerTest
{
    @Test
    @DisplayName("引擎初始化失败：原始异常被包成 RuntimeException 抛出")
    void initVelocity_wrapsEngineFailure()
    {
        try (MockedStatic<Velocity> velocity = mockStatic(Velocity.class))
        {
            velocity.when(() -> Velocity.init(any(Properties.class)))
                    .thenThrow(new IllegalStateException("cannot load classpath loader"));

            RuntimeException exception = assertThrows(RuntimeException.class, VelocityInitializer::initVelocity);

            assertEquals("cannot load classpath loader", exception.getCause().getMessage());
        }
    }

    @Test
    @DisplayName("正常初始化：UTF-8 输入编码写进引擎配置后可渲染")
    void initVelocity_usesUtf8()
    {
        VelocityInitializer.initVelocity();

        assertEquals(Constants.UTF8, Velocity.getProperty(Velocity.INPUT_ENCODING));
    }
}
