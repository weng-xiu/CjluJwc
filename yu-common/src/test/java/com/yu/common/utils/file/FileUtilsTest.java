package com.yu.common.utils.file;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;

import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import jakarta.servlet.http.HttpServletResponse;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedStatic;

import com.yu.common.config.RuoYiConfig;
import com.yu.common.constant.Constants;

/**
 * 文件工具测试（V8.21 覆盖率爬坡 · yu-common）：锁定字节流写出、上传落盘命名、路径前缀剥离、
 * 下载白名单与目录穿越拦截、响应头编码及图片魔数识别。文件读写使用临时目录，配置静态入口 Mock。
 */
class FileUtilsTest
{
    @TempDir
    Path tempDir;

    @Test
    @DisplayName("写出字节流：存在文件正常拷贝，缺失文件抛 FileNotFoundException")
    void writeBytesCopiesOrThrows() throws Exception
    {
        Path source = Files.writeString(tempDir.resolve("source.txt"), "hello-file");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        FileUtils.writeBytes(source.toString(), out);
        assertEquals("hello-file", out.toString(StandardCharsets.UTF_8));

        assertThrows(FileNotFoundException.class,
                () -> FileUtils.writeBytes(tempDir.resolve("missing.txt").toString(), new ByteArrayOutputStream()));
    }

    @Test
    @DisplayName("按上传目录写出字节并返回资源路径，按魔数识别扩展名")
    void writeBytesToUploadDirDetectsExtension() throws Exception
    {
        String profile = tempDir.toString();
        String uploadDir = profile + "/upload";
        byte[] gif = new byte[] { 71, 73, 70, 56, 57, 97, 0, 0, 0, 0 };

        try (MockedStatic<RuoYiConfig> config = mockStatic(RuoYiConfig.class))
        {
            config.when(RuoYiConfig::getProfile).thenReturn(profile);
            String path = FileUtils.writeBytes(gif, uploadDir);
            assertTrue(path.startsWith(Constants.RESOURCE_PREFIX + "/upload/"));
            assertTrue(path.endsWith(".gif"));
            Path written = resolveUnderProfile(profile, path);
            assertTrue(Files.exists(written));
            assertArrayEquals(gif, Files.readAllBytes(written));
        }
    }

    @Test
    @DisplayName("导入字节写出：使用导入目录并按默认 jpg 扩展名落盘")
    void writeImportBytesUsesImportPath() throws Exception
    {
        String profile = tempDir.toString();
        String importDir = profile + "/import";
        byte[] data = new byte[] { 1, 2, 3, 4, 5, 6, 7, 8, 9, 10 };

        try (MockedStatic<RuoYiConfig> config = mockStatic(RuoYiConfig.class))
        {
            config.when(RuoYiConfig::getProfile).thenReturn(profile);
            config.when(RuoYiConfig::getImportPath).thenReturn(importDir);
            String path = FileUtils.writeImportBytes(data);
            assertTrue(path.startsWith(Constants.RESOURCE_PREFIX + "/import/"));
            assertTrue(path.endsWith(".jpg"));
            Path written = resolveUnderProfile(profile, path);
            assertTrue(Files.exists(written));
            assertArrayEquals(data, Files.readAllBytes(written));
        }
    }

    @Test
    @DisplayName("路径前缀剥离与文件名提取兼容 Unix/Windows 分隔符")
    void stripPrefixAndGetName()
    {
        assertEquals("/upload/a.png", FileUtils.stripPrefix("/profile/upload/a.png"));
        assertEquals("a.png", FileUtils.getName("/profile/upload/a.png"));
        assertEquals("b.png", FileUtils.getName("C:\\upload\\b.png"));
        assertEquals("plain.txt", FileUtils.getName("plain.txt"));
        assertNull(FileUtils.getName(null));
    }

    @Test
    @DisplayName("删除文件：普通文件成功删除，目录与不存在路径返回 false")
    void deleteFileHandlesFileAndDirectory() throws Exception
    {
        Path file = Files.writeString(tempDir.resolve("delete-me.txt"), "x");
        assertTrue(FileUtils.deleteFile(file.toString()));
        assertFalse(FileUtils.deleteFile(file.toString()));
        Path dir = Files.createDirectory(tempDir.resolve("dir"));
        assertFalse(FileUtils.deleteFile(dir.toString()));
    }

    @Test
    @DisplayName("下载白名单：拦截目录穿越与非白名单后缀")
    void checkAllowDownloadRejectsTraversalAndUnknownExtension()
    {
        assertFalse(FileUtils.checkAllowDownload("../secret.txt"));
        assertFalse(FileUtils.checkAllowDownload("a.exe"));
        assertTrue(FileUtils.checkAllowDownload("a.png"));
        assertTrue(FileUtils.checkAllowDownload("b.XLSX"));
    }

    @Test
    @DisplayName("附件响应头：中文与空格按 UTF-8 百分号编码并写入三个响应头")
    void setAttachmentResponseHeaderEncodesFileName() throws Exception
    {
        HttpServletResponse response = mock(HttpServletResponse.class);
        FileUtils.setAttachmentResponseHeader(response, "测试 文件.txt");

        String encoded = "%E6%B5%8B%E8%AF%95%20%E6%96%87%E4%BB%B6.txt";
        verify(response).addHeader("Access-Control-Expose-Headers", "Content-Disposition,download-filename");
        verify(response).setHeader("Content-disposition",
                "attachment; filename=" + encoded + ";filename*=utf-8''" + encoded);
        verify(response).setHeader("download-filename", encoded);
    }

    @Test
    @DisplayName("百分号编码把空格转为 %20")
    void percentEncodeReplacesPlusWithSpaceCode() throws Exception
    {
        assertEquals("a%20b.txt", FileUtils.percentEncode("a b.txt"));
        assertEquals("%E6%B5%8B%E8%AF%95.txt", FileUtils.percentEncode("测试.txt"));
    }

    @Test
    @DisplayName("图片魔数识别：GIF/JPG/BMP/PNG 与默认 jpg")
    void getFileExtendNameRecognizesMagicBytes()
    {
        assertEquals("gif", FileUtils.getFileExtendName(new byte[] { 71, 73, 70, 56, 55, 97, 0, 0, 0, 0 }));
        assertEquals("jpg", FileUtils.getFileExtendName(new byte[] { 0, 0, 0, 0, 0, 0, 74, 70, 73, 70 }));
        assertEquals("bmp", FileUtils.getFileExtendName(new byte[] { 66, 77, 0, 0, 0, 0, 0, 0, 0, 0 }));
        assertEquals("png", FileUtils.getFileExtendName(new byte[] { 0, 80, 78, 71, 0, 0, 0, 0, 0, 0 }));
        assertEquals("jpg", FileUtils.getFileExtendName(new byte[10]));
    }

    private static Path resolveUnderProfile(String profile, String returnedPath)
    {
        String relative = returnedPath.substring((Constants.RESOURCE_PREFIX + "/").length());
        return Path.of(profile).resolve(relative);
    }
}
