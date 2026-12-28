package com.yu.common.utils.uuid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Constructor;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 自定义 UUID 值对象测试：生成、格式化、版本/变体、比较与时间基方法守卫。
 */
class UUIDTest
{
    private static UUID create(byte[] bytes) throws Exception
    {
        Constructor<UUID> ctor = UUID.class.getDeclaredConstructor(byte[].class);
        ctor.setAccessible(true);
        return ctor.newInstance((Object) bytes);
    }

    @Test
    @DisplayName("生成：fastUUID/randomUUID 输出 36 位与 32 位简单形式，版本4变体2")
    void generatesVersion4Uuid()
    {
        UUID fast = UUID.fastUUID();
        UUID random = UUID.randomUUID();

        assertEquals(36, fast.toString().length());
        assertEquals(5, fast.toString().split("-").length);
        String simple = random.toString(true);
        assertEquals(32, simple.length());
        assertFalse(simple.contains("-"));
        assertEquals(4, random.version());
        assertEquals(2, random.variant());

        assertNotEquals(0L, random.getMostSignificantBits() | random.getLeastSignificantBits());
        assertNotEquals(fast, random);
    }

    @Test
    @DisplayName("值语义：equals/hashCode/compareTo 按 128 位全序比较")
    void valueSemantics() throws Exception
    {
        byte[] base = new byte[16];
        byte[] same = new byte[16];
        byte[] higherMsb = new byte[16];
        higherMsb[0] = 1;
        byte[] higherLsb = new byte[16];
        higherLsb[15] = 1;

        UUID u0 = create(base);
        UUID u0Same = create(same);
        UUID uHighMsb = create(higherMsb);
        UUID uHighLsb = create(higherLsb);

        assertTrue(u0.equals(u0Same));
        assertFalse(u0.equals(null));
        assertFalse(u0.equals("not-uuid"));
        assertFalse(u0.equals(uHighMsb));
        assertEquals(u0.hashCode(), u0Same.hashCode());
        assertNotEquals(u0.hashCode(), uHighMsb.hashCode());

        assertEquals(0, u0.compareTo(u0Same));
        assertEquals(-1, u0.compareTo(uHighMsb));
        assertEquals(1, uHighMsb.compareTo(u0));
        assertEquals(-1, u0.compareTo(uHighLsb));
        assertEquals(1, uHighLsb.compareTo(u0));
    }

    @Test
    @DisplayName("时间基方法：版本非1时抛 UnsupportedOperationException，版本1时可用")
    void timeBaseMethods() throws Exception
    {
        UUID v4 = UUID.randomUUID();
        assertThrows(UnsupportedOperationException.class, v4::timestamp);
        assertThrows(UnsupportedOperationException.class, v4::clockSequence);
        assertThrows(UnsupportedOperationException.class, v4::node);

        byte[] v1Bytes = new byte[16];
        v1Bytes[6] = 0x10;
        v1Bytes[8] = (byte) 0x80;
        v1Bytes[15] = 0x12;
        UUID v1 = create(v1Bytes);
        assertEquals(1, v1.version());
        assertEquals(0L, v1.timestamp());
        assertEquals(0, v1.clockSequence());
        assertEquals(0x12L, v1.node());
    }
}
