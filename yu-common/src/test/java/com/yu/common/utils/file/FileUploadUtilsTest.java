package com.yu.common.utils.file;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.springframework.web.multipart.MultipartFile;

import com.yu.common.config.RuoYiConfig;
import com.yu.common.exception.file.FileNameLengthLimitExceededException;
import com.yu.common.exception.file.FileSizeLimitExceededException;
import com.yu.common.exception.file.InvalidExtensionException;

/**
 * 文件上传工具测试（V8.21 覆盖率爬坡 · yu-common）：锁定文件名长度/大小/扩展名三重守卫、
 * 分类扩展名异常、原命名与 UUID 命名落盘路径、目录自动创建。MultipartFile 与配置静态入口 Mock。
 */
class FileUploadUtilsTest
{
    @TempDir
    Path tempDir;

    private static MultipartFile file(String originalName, long size, String contentType)
    {
        MultipartFile file = mock(MultipartFile.class);
        when(file.getOriginalFilename()).thenReturn(originalName);
        when(file.getSize()).thenReturn(size);
        when(file.getContentType()).thenReturn(contentType);
        return file;
    }

    @Test
    @DisplayName("扩展名优先取文件名后缀，缺省回退 Content-Type 映射")
    void getExtensionFallsBackToContentType()
    {
        assertEquals("PNG", FileUploadUtils.getExtension(file("photo.PNG", 10, "image/png")));
        assertEquals("png", FileUploadUtils.getExtension(file("noext", 10, "image/png")));
        assertEquals("", FileUploadUtils.getExtension(file("noext", 10, "application/octet-stream")));
    }

    @Test
    @DisplayName("扩展名白名单忽略大小写")
    void isAllowedExtensionIgnoresCase()
    {
        assertTrue(FileUploadUtils.isAllowedExtension("jpg", new String[] { "JPG", "png" }));
        assertTrue(FileUploadUtils.isAllowedExtension("png", new String[] { "JPG", "png" }));
        assertFalse(FileUploadUtils.isAllowedExtension("exe", new String[] { "JPG", "png" }));
    }

    @Test
    @DisplayName("超过 10M 上限抛文件大小超限异常")
    void assertAllowedRejectsOversize()
    {
        MultipartFile big = file("big.png", FileUploadUtils.DEFAULT_MAX_SIZE + 1, "image/png");
        assertThrows(FileSizeLimitExceededException.class,
                () -> FileUploadUtils.assertAllowed(big, MimeTypeUtils.IMAGE_EXTENSION));
    }

    @Test
    @DisplayName("非法扩展名按白名单分类抛出对应异常，白名单内放行")
    void assertAllowedRejectsDisallowedExtensionByCategory() throws Exception
    {
        MultipartFile exe = file("a.exe", 10, "application/octet-stream");
        assertThrows(InvalidExtensionException.InvalidImageExtensionException.class,
                () -> FileUploadUtils.assertAllowed(exe, MimeTypeUtils.IMAGE_EXTENSION));
        assertThrows(InvalidExtensionException.InvalidFlashExtensionException.class,
                () -> FileUploadUtils.assertAllowed(exe, MimeTypeUtils.FLASH_EXTENSION));
        assertThrows(InvalidExtensionException.InvalidMediaExtensionException.class,
                () -> FileUploadUtils.assertAllowed(exe, MimeTypeUtils.MEDIA_EXTENSION));
        assertThrows(InvalidExtensionException.InvalidVideoExtensionException.class,
                () -> FileUploadUtils.assertAllowed(exe, MimeTypeUtils.VIDEO_EXTENSION));
        InvalidExtensionException generic = assertThrows(InvalidExtensionException.class,
                () -> FileUploadUtils.assertAllowed(exe, new String[] { "txt" }));
        assertEquals(InvalidExtensionException.class, generic.getClass());

        FileUploadUtils.assertAllowed(file("a.JPG", 10, "image/jpeg"), MimeTypeUtils.IMAGE_EXTENSION);
    }

    @Test
    @DisplayName("上传：文件名超过 100 字符直接拦截")
    void uploadRejectsTooLongFileName()
    {
        MultipartFile file = file("a".repeat(FileUploadUtils.DEFAULT_FILE_NAME_LENGTH + 1) + ".png", 10, "image/png");
        assertThrows(FileNameLengthLimitExceededException.class,
                () -> FileUploadUtils.upload(tempDir.toString(), file, MimeTypeUtils.IMAGE_EXTENSION, false));
    }

    @Test
    @DisplayName("上传成功：按日期目录与原文件名落盘并返回资源路径")
    void uploadWritesFileAndReturnsResourcePath() throws Exception
    {
        MultipartFile file = file("photo.png", 3, "image/png");
        doAnswer(invocation -> {
            Path target = invocation.getArgument(0);
            Files.write(target, new byte[] { 1, 2, 3 });
            return null;
        }).when(file).transferTo(any(Path.class));

        String profile = tempDir.toString();
        String baseDir = profile + "/upload";
        String result;
        try (MockedStatic<RuoYiConfig> config = mockStatic(RuoYiConfig.class))
        {
            config.when(RuoYiConfig::getProfile).thenReturn(profile);
            result = FileUploadUtils.upload(baseDir, file);
        }

        assertTrue(result.startsWith("/profile/upload/"));
        assertTrue(result.endsWith(".png"));
        assertTrue(result.contains("photo_"));

        ArgumentCaptor<Path> target = ArgumentCaptor.forClass(Path.class);
        org.mockito.Mockito.verify(file).transferTo(target.capture());
        assertTrue(target.getValue().startsWith(Path.of(baseDir)));
        assertTrue(Files.exists(target.getValue()));
        assertArrayEqualsBytes(new byte[] { 1, 2, 3 }, Files.readAllBytes(target.getValue()));
    }

    @Test
    @DisplayName("自定义命名使用 UUID 文件名")
    void uploadWithCustomNamingUsesUuid() throws Exception
    {
        MultipartFile file = file("photo.png", 3, "image/png");
        String profile = tempDir.toString();
        String baseDir = profile + "/upload";
        String result;
        try (MockedStatic<RuoYiConfig> config = mockStatic(RuoYiConfig.class))
        {
            config.when(RuoYiConfig::getProfile).thenReturn(profile);
            result = FileUploadUtils.upload(baseDir, file, MimeTypeUtils.IMAGE_EXTENSION, true);
        }

        assertTrue(result.matches("/profile/upload/\\d{4}/\\d{2}/\\d{2}/[0-9a-f]{32}\\.png"));
    }

    @Test
    @DisplayName("扩展名校验失败时 upload 包装为 IOException")
    void uploadWrapsInvalidExtensionAsIoException()
    {
        MultipartFile file = file("evil.exe", 10, "application/octet-stream");
        IOException ex = assertThrows(IOException.class, () -> FileUploadUtils.upload(tempDir.toString(), file));
        assertNotNull(ex.getMessage());
    }

    @Test
    @DisplayName("按目录创建父路径并复用已存在的文件对象")
    void getAbsoluteFileCreatesParentDirectories() throws Exception
    {
        String uploadDir = tempDir.resolve("a/b").toString();
        File first = FileUploadUtils.getAbsoluteFile(uploadDir, "c.txt");
        assertTrue(first.getParentFile().exists());
        assertFalse(first.exists());

        File second = FileUploadUtils.getAbsoluteFile(uploadDir, "c.txt");
        assertEquals(first.getAbsolutePath(), second.getAbsolutePath());
    }

    @Test
    @DisplayName("资源路径按 profile 前缀截取上传目录")
    void getPathFileNameStripsProfilePrefix() throws Exception
    {
        try (MockedStatic<RuoYiConfig> config = mockStatic(RuoYiConfig.class))
        {
            config.when(RuoYiConfig::getProfile).thenReturn("/tmp/profile");
            assertEquals("/profile/upload/2026/12/27/x.png",
                    FileUploadUtils.getPathFileName("/tmp/profile/upload", "2026/12/27/x.png"));
        }
    }

    @Test
    @DisplayName("默认命名规则包含日期目录、原文件名与序号")
    void extractFilenameContainsDateAndBaseName()
    {
        String name = FileUploadUtils.extractFilename(file("report.final.pdf", 10, "application/pdf"));
        assertTrue(name.matches("\\d{4}/\\d{2}/\\d{2}/report\\.final_\\d{14}A\\d{3}\\.pdf"));
        String uuidName = FileUploadUtils.uuidFilename(file("report.pdf", 10, "application/pdf"));
        assertTrue(uuidName.matches("\\d{4}/\\d{2}/\\d{2}/[0-9a-f]{32}\\.pdf"));
    }

    private static void assertArrayEqualsBytes(byte[] expected, byte[] actual)
    {
        org.junit.jupiter.api.Assertions.assertArrayEquals(expected, actual);
    }
}
