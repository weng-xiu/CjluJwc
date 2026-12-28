package com.yu.common.exception.file;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.io.StringWriter;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 文件上传异常测试：构造器与带/不带 cause 的堆栈打印。
 */
class FileUploadExceptionTest
{
    @Test
    @DisplayName("构造器：默认与仅消息时 cause 为空")
    void constructors()
    {
        assertNull(new FileUploadException().getCause());
        assertNull(new FileUploadException().getMessage());
        FileUploadException msg = new FileUploadException("上传失败");
        assertEquals("上传失败", msg.getMessage());
        assertNull(msg.getCause());
    }

    @Test
    @DisplayName("printStackTrace：有 cause 时附加 Caused by 输出")
    void printStackTraceIncludesCause() throws IOException
    {
        IOException cause = new IOException("io原因");
        FileUploadException withCause = new FileUploadException("上传失败", cause);
        assertEquals(cause, withCause.getCause());

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        withCause.printStackTrace(new PrintStream(bytes));
        String streamText = bytes.toString();
        assertTrue(streamText.contains("FileUploadException"));
        assertTrue(streamText.contains("Caused by:"));
        assertTrue(streamText.contains("io原因"));

        StringWriter writer = new StringWriter();
        withCause.printStackTrace(new PrintWriter(writer));
        String writerText = writer.toString();
        assertTrue(writerText.contains("Caused by:"));
        assertTrue(writerText.contains("io原因"));

        ByteArrayOutputStream noCauseBytes = new ByteArrayOutputStream();
        new FileUploadException("无原因").printStackTrace(new PrintStream(noCauseBytes));
        assertTrue(!noCauseBytes.toString().contains("Caused by:"));

        StringWriter noCauseWriter = new StringWriter();
        new FileUploadException("无原因").printStackTrace(new PrintWriter(noCauseWriter));
        assertTrue(!noCauseWriter.toString().contains("Caused by:"));
    }
}
