package com.yu.common.office;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 处理器执行上下文测试：默认参数反序列化空值安全、进度写入委托存储实现。
 */
class OfficeTaskContextTest
{
    private static final class StubContext implements OfficeTaskContext
    {
        private String json;

        private int processed;

        private int total;

        StubContext(String json)
        {
            this.json = json;
        }

        @Override
        public Long getTaskId()
        {
            return 10L;
        }

        @Override
        public String getBizKey()
        {
            return "grade-1";
        }

        @Override
        public String getInputFileName()
        {
            return "grades.xlsx";
        }

        @Override
        public byte[] getInputData()
        {
            return new byte[] { 1, 2, 3 };
        }

        @Override
        public String requestJson()
        {
            return json;
        }

        @Override
        public void updateProgress(int processed, int total)
        {
            this.processed = processed;
            this.total = total;
        }
    }

    @Test
    @DisplayName("requestJson 为空或仅空白时 request 返回 null，不触发解析")
    void request_nullOrBlankJsonReturnsNull()
    {
        assertNull(new StubContext(null).request(Map.class));
        assertNull(new StubContext("   ").request(Map.class));
    }

    @Test
    @DisplayName("requestJson 为合法 JSON 时还原为强类型对象")
    void request_parsesJson()
    {
        Map<?, ?> payload = new StubContext("{\"name\":\"成绩导入\",\"total\":3}").request(Map.class);

        assertEquals("成绩导入", payload.get("name"));
        assertEquals(3, payload.get("total"));
    }

    @Test
    @DisplayName("getter 暴露任务快照，updateProgress 委托给存储实现")
    void accessorsAndProgressDelegate()
    {
        StubContext context = new StubContext("{}");

        assertEquals(10L, context.getTaskId());
        assertEquals("grade-1", context.getBizKey());
        assertEquals("grades.xlsx", context.getInputFileName());
        assertEquals(3, context.getInputData().length);

        context.updateProgress(2, 5);
        assertEquals(2, context.processed);
        assertEquals(5, context.total);
    }
}
