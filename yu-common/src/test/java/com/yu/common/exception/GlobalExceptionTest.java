package com.yu.common.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 全局异常测试：构造器、消息读写、明细消息链式设置。
 */
class GlobalExceptionTest
{
    @Test
    @DisplayName("构造器与 getMessage：默认/带消息")
    void constructors()
    {
        GlobalException empty = new GlobalException();
        assertNull(empty.getMessage());
        assertNull(empty.getDetailMessage());

        GlobalException withMsg = new GlobalException("业务异常");
        assertEquals("业务异常", withMsg.getMessage());
        assertNull(withMsg.getDetailMessage());
    }

    @Test
    @DisplayName("setMessage/setDetailMessage：返回当前实例支持链式调用")
    void fluentSetters()
    {
        GlobalException e = new GlobalException();
        assertSame(e, e.setMessage("新消息"));
        assertEquals("新消息", e.getMessage());
        assertSame(e, e.setDetailMessage("调试明细"));
        assertEquals("调试明细", e.getDetailMessage());
    }
}
