package com.yu.common.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 冲突异常测试：消息、错误码、冲突类型构造与链式设置。
 */
class ConflictExceptionTest
{
    @Test
    @DisplayName("构造器：默认/消息/消息+类型/消息+错误码+类型")
    void constructors()
    {
        ConflictException empty = new ConflictException();
        assertNull(empty.getMessage());
        assertNull(empty.getConflictType());

        ConflictException msgOnly = new ConflictException("时间冲突");
        assertEquals("时间冲突", msgOnly.getMessage());
        assertNull(msgOnly.getConflictType());

        ConflictException typed = new ConflictException("容量已满", "CAPACITY_FULL");
        assertEquals("容量已满", typed.getMessage());
        assertEquals("CAPACITY_FULL", typed.getConflictType());

        ConflictException coded = new ConflictException("排课冲突", 409, "TIME_CONFLICT");
        assertEquals("排课冲突", coded.getMessage());
        assertEquals(409, coded.getCode());
        assertEquals("TIME_CONFLICT", coded.getConflictType());
    }

    @Test
    @DisplayName("setConflictType：返回当前实例便于链式调用")
    void setterIsFluent()
    {
        ConflictException e = new ConflictException("x");
        assertSame(e, e.setConflictType("CAPACITY_FULL"));
        assertEquals("CAPACITY_FULL", e.getConflictType());
    }
}
