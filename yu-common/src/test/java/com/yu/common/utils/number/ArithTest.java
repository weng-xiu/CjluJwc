package com.yu.common.utils.number;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 浮点精确运算工具测试：乘、除（默认/指定精度/被除数为 0）、四舍五入与非法精度。
 */
class ArithTest
{
    @Test
    @DisplayName("mul：按十进制字符串构造避免二进制浮点误差")
    void mulIsExact()
    {
        assertEquals(8.5, Arith.mul(2.5, 3.4), 0.0);
        assertEquals(0.0, Arith.mul(0.0, 100.0), 0.0);
        assertEquals(-6.0, Arith.mul(-2.0, 3.0), 0.0);
    }

    @Test
    @DisplayName("div：默认保留 10 位，指定精度按四舍五入，被除数为 0 直接返回 0")
    void divHandlesScaleAndZeroDividend()
    {
        assertEquals(3.3333333333, Arith.div(10, 3), 0.0);
        assertEquals(2.5, Arith.div(10, 4, 2), 0.0);
        assertEquals(0.0, Arith.div(0, 3), 0.0);
        assertEquals(0.0, Arith.div(0.0, 0.0), 0.0, "被除数为 0 时短路返回 0，不抛除零异常");
        assertEquals(1.0, Arith.div(1, 1, 0), 0.0);
    }

    @Test
    @DisplayName("div：非法精度抛 IllegalArgumentException")
    void divRejectsNegativeScale()
    {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> Arith.div(1, 2, -1));
        assertTrue(e.getMessage().contains("scale"));
    }

    @Test
    @DisplayName("round：四舍五入到指定小数位，非法精度抛异常")
    void roundHalfUpAndRejectsNegativeScale()
    {
        assertEquals(2.35, Arith.round(2.345, 2), 0.0);
        assertEquals(3.0, Arith.round(2.5, 0), 0.0);
        assertEquals(2.35, Arith.round(2.345, 2), 0.0);
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> Arith.round(2.345, -1));
        assertTrue(e.getMessage().contains("scale"));
    }
}
