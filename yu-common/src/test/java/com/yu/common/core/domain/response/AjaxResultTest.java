package com.yu.common.core.domain.response;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.yu.common.constant.HttpStatus;

/**
 * 统一响应体 AjaxResult 工厂方法与状态判定测试。
 */
class AjaxResultTest
{
    @Test
    @DisplayName("构造器：空对象、双参、带数据三参（data 为 null 不写入）")
    void constructors()
    {
        assertTrue(new AjaxResult().isEmpty());

        AjaxResult two = new AjaxResult(200, "ok");
        assertEquals(200, two.get(AjaxResult.CODE_TAG));
        assertEquals("ok", two.get(AjaxResult.MSG_TAG));
        assertNull(two.get(AjaxResult.DATA_TAG));

        AjaxResult three = new AjaxResult(200, "ok", "payload");
        assertEquals("payload", three.get(AjaxResult.DATA_TAG));

        AjaxResult nullData = new AjaxResult(200, "ok", null);
        assertFalse(nullData.containsKey(AjaxResult.DATA_TAG));
    }

    @Test
    @DisplayName("success/warn/error 静态工厂：状态码与消息、数据填写正确")
    void staticFactories()
    {
        AjaxResult ok = AjaxResult.success();
        assertEquals(HttpStatus.SUCCESS, ok.get(AjaxResult.CODE_TAG));
        assertEquals("操作成功", ok.get(AjaxResult.MSG_TAG));
        assertTrue(ok.isSuccess());

        AjaxResult okData = AjaxResult.success((Object) 123);
        assertEquals(123, okData.get(AjaxResult.DATA_TAG));

        AjaxResult okMsg = AjaxResult.success("保存成功");
        assertEquals("保存成功", okMsg.get(AjaxResult.MSG_TAG));
        assertNull(okMsg.get(AjaxResult.DATA_TAG));

        AjaxResult okBoth = AjaxResult.success("成功", 1);
        assertEquals(1, okBoth.get(AjaxResult.DATA_TAG));

        AjaxResult warn = AjaxResult.warn("注意");
        assertEquals(HttpStatus.WARN, warn.get(AjaxResult.CODE_TAG));
        assertEquals("注意", warn.get(AjaxResult.MSG_TAG));
        assertTrue(warn.isWarn());
        assertEquals("d", AjaxResult.warn("注意", "d").get(AjaxResult.DATA_TAG));

        AjaxResult err = AjaxResult.error();
        assertEquals(HttpStatus.ERROR, err.get(AjaxResult.CODE_TAG));
        assertEquals("操作失败", err.get(AjaxResult.MSG_TAG));
        assertTrue(err.isError());
        assertEquals("d", AjaxResult.error("x", "d").get(AjaxResult.DATA_TAG));
        assertEquals("x", AjaxResult.error("x", "d").get(AjaxResult.MSG_TAG));
        assertEquals("x", AjaxResult.error("x").get(AjaxResult.MSG_TAG));

        AjaxResult custom = AjaxResult.error(500, "服务器异常");
        assertEquals(500, custom.get(AjaxResult.CODE_TAG));
        assertEquals("服务器异常", custom.get(AjaxResult.MSG_TAG));
        assertNull(custom.get(AjaxResult.DATA_TAG));
    }

    @Test
    @DisplayName("状态判定与链式 put")
    void predicatesAndChainedPut()
    {
        assertFalse(AjaxResult.success().isWarn());
        assertFalse(AjaxResult.success().isError());
        assertTrue(AjaxResult.warn("w").isWarn());
        assertFalse(AjaxResult.warn("w").isSuccess());
        assertTrue(AjaxResult.error().isError());

        AjaxResult r = AjaxResult.success();
        assertSame(r, r.put("extra", "v"));
        assertEquals("v", r.get("extra"));
    }
}
