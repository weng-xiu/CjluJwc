package com.yu.common.utils.file;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedStatic;
import com.yu.common.utils.file.DownloadFileCleaner.CleanupResult;

/** 下载目录清理的安全边界与批量语义测试。 */
class DownloadFileCleanerTest
{
    private static final Instant NOW = Instant.parse("2026-11-29T00:00:00Z");
    private static final Duration RETENTION = Duration.ofDays(7);

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("只删除过期的第一层普通文件，近期文件和子目录内容保留")
    void cleanup_deletesExpiredRegularFilesOnly() throws Exception
    {
        Path downloadDir = Files.createDirectory(tempDir.resolve("download"));
        Path expired = Files.writeString(downloadDir.resolve("expired.xlsx"), "expired");
        Path recent = Files.writeString(downloadDir.resolve("recent.xlsx"), "recent");
        Path nestedDir = Files.createDirectory(downloadDir.resolve("nested"));
        Path nestedFile = Files.writeString(nestedDir.resolve("expired.xlsx"), "nested");
        setModified(expired, NOW.minus(Duration.ofDays(8)));
        setModified(recent, NOW.minus(Duration.ofDays(6)));
        setModified(nestedFile, NOW.minus(Duration.ofDays(8)));

        CleanupResult result = DownloadFileCleaner.cleanup(downloadDir, RETENTION, 100, NOW);

        assertEquals(1, result.deleted());
        assertEquals(0, result.failed());
        assertFalse(Files.exists(expired));
        assertTrue(Files.exists(recent));
        assertTrue(Files.exists(nestedDir));
        assertTrue(Files.exists(nestedFile), "清理不递归子目录");
    }

    @Test
    @DisplayName("单轮删除数量受 batchSize 限制")
    void cleanup_respectsBatchLimit() throws Exception
    {
        Path downloadDir = Files.createDirectory(tempDir.resolve("download"));
        for (int i = 0; i < 3; i++)
        {
            Path file = Files.writeString(downloadDir.resolve("expired-" + i + ".xlsx"), "expired");
            setModified(file, NOW.minus(Duration.ofDays(8)));
        }

        CleanupResult result = DownloadFileCleaner.cleanup(downloadDir, RETENTION, 2, NOW);

        assertEquals(2, result.deleted());
        assertEquals(0, result.failed());
        try (var files = Files.list(downloadDir))
        {
            assertEquals(1, files.count(), "本轮只允许删除两个文件");
        }
    }

    @Test
    @DisplayName("符号链接既不删除也不跟随，链接目标保持原样")
    void cleanup_skipsSymbolicLinks() throws Exception
    {
        Path downloadDir = Files.createDirectory(tempDir.resolve("download"));
        Path target = Files.writeString(tempDir.resolve("outside.xlsx"), "outside");
        setModified(target, NOW.minus(Duration.ofDays(8)));
        Path link = downloadDir.resolve("linked.xlsx");
        try
        {
            Files.createSymbolicLink(link, target);
        }
        catch (IOException | UnsupportedOperationException e)
        {
            assumeTrue(false, "当前文件系统不支持创建符号链接：" + e.getMessage());
            return;
        }

        CleanupResult result = DownloadFileCleaner.cleanup(downloadDir, RETENTION, 100, NOW);

        assertEquals(0, result.deleted());
        assertEquals(0, result.failed());
        assertTrue(Files.exists(link, LinkOption.NOFOLLOW_LINKS), "符号链接本身也不删除");
        assertTrue(Files.exists(target), "不得跟随链接删除目录外目标");
    }

    @Test
    @DisplayName("保留期为零或负数时拒绝执行，避免误删全部导出件")
    void cleanup_rejectsNonPositiveRetention()
    {
        assertThrows(IllegalArgumentException.class,
                () -> DownloadFileCleaner.cleanup(tempDir, Duration.ZERO, 10, NOW));
        assertThrows(IllegalArgumentException.class,
                () -> DownloadFileCleaner.cleanup(tempDir, Duration.ofDays(-1), 10, NOW));
    }

    @Test
    @DisplayName("batchSize 小于 1 按 1 处理；目录不存在返回 0/0；空参数被拒绝")
    void cleanup_edgeCases() throws Exception
    {
        Path downloadDir = Files.createDirectory(tempDir.resolve("edge"));
        for (int i = 0; i < 2; i++)
        {
            Path file = Files.writeString(downloadDir.resolve("expired-" + i + ".xlsx"), "expired");
            setModified(file, NOW.minus(Duration.ofDays(8)));
        }

        CleanupResult capped = DownloadFileCleaner.cleanup(downloadDir, RETENTION, 0, NOW);
        assertEquals(1, capped.deleted());
        assertEquals(0, capped.failed());

        CleanupResult missing = DownloadFileCleaner.cleanup(tempDir.resolve("missing"), RETENTION, 10, NOW);
        assertEquals(0, missing.deleted());
        assertEquals(0, missing.failed());

        assertThrows(IllegalArgumentException.class, () -> DownloadFileCleaner.cleanup(null, RETENTION, 10, NOW));
        assertThrows(IllegalArgumentException.class, () -> DownloadFileCleaner.cleanup(tempDir, null, 10, NOW));
        assertThrows(IllegalArgumentException.class, () -> DownloadFileCleaner.cleanup(tempDir, RETENTION, 10, null));
    }

    @Test
    @DisplayName("读取文件属性失败计入失败数并跳过该文件，不影响其余文件清理")
    void cleanup_countsAttributeReadFailure() throws Exception
    {
        Path downloadDir = Files.createDirectory(tempDir.resolve("attr-fail"));
        Path bad = Files.writeString(downloadDir.resolve("bad.xlsx"), "expired");
        Path good = Files.writeString(downloadDir.resolve("good.xlsx"), "expired");
        setModified(bad, NOW.minus(Duration.ofDays(8)));
        setModified(good, NOW.minus(Duration.ofDays(8)));

        CleanupResult result;
        try (MockedStatic<Files> files = mockStatic(Files.class, CALLS_REAL_METHODS))
        {
            files.when(() -> Files.readAttributes(eq(bad), eq(BasicFileAttributes.class), any(LinkOption[].class)))
                    .thenThrow(new IOException("denied"));
            result = DownloadFileCleaner.cleanup(downloadDir, RETENTION, 10, NOW);
        }

        assertEquals(1, result.deleted(), "另一个可读的过期文件仍应被清理");
        assertEquals(1, result.failed());
        assertTrue(Files.exists(bad), "属性读取失败的文件必须保留并计入失败数");
        assertFalse(Files.exists(good));
    }

    @Test
    @DisplayName("删除过期文件抛异常时计入失败数，继续处理其余文件")
    void cleanup_countsDeleteFailure() throws Exception
    {
        Path downloadDir = Files.createDirectory(tempDir.resolve("delete-fail"));
        Path locked = Files.writeString(downloadDir.resolve("locked.xlsx"), "expired");
        Path good = Files.writeString(downloadDir.resolve("good.xlsx"), "expired");
        setModified(locked, NOW.minus(Duration.ofDays(8)));
        setModified(good, NOW.minus(Duration.ofDays(8)));

        CleanupResult result;
        try (MockedStatic<Files> files = mockStatic(Files.class, CALLS_REAL_METHODS))
        {
            files.when(() -> Files.deleteIfExists(eq(locked))).thenThrow(new IOException("locked"));
            result = DownloadFileCleaner.cleanup(downloadDir, RETENTION, 10, NOW);
        }

        assertEquals(1, result.deleted());
        assertEquals(1, result.failed());
        assertTrue(Files.exists(locked), "删除失败的文件保留原样");
        assertFalse(Files.exists(good));
    }

    @Test
    @DisplayName("删除前复查已不是普通文件或已不存在时不计数")
    void cleanup_skipsWhenRecheckFailsOrAlreadyGone() throws Exception
    {
        Path downloadDir = Files.createDirectory(tempDir.resolve("recheck"));
        Path replaced = Files.writeString(downloadDir.resolve("replaced.xlsx"), "expired");
        setModified(replaced, NOW.minus(Duration.ofDays(8)));

        CleanupResult notRegular;
        try (MockedStatic<Files> files = mockStatic(Files.class, CALLS_REAL_METHODS))
        {
            files.when(() -> Files.isRegularFile(eq(replaced), any(LinkOption[].class))).thenReturn(false);
            notRegular = DownloadFileCleaner.cleanup(downloadDir, RETENTION, 10, NOW);
        }
        assertEquals(0, notRegular.deleted(), "扫描期间被替换成非普通文件时不能计数为删除");
        assertEquals(0, notRegular.failed());
        assertTrue(Files.exists(replaced));

        CleanupResult alreadyGone;
        try (MockedStatic<Files> files = mockStatic(Files.class, CALLS_REAL_METHODS))
        {
            files.when(() -> Files.deleteIfExists(eq(replaced))).thenReturn(false);
            alreadyGone = DownloadFileCleaner.cleanup(downloadDir, RETENTION, 10, NOW);
        }
        assertEquals(0, alreadyGone.deleted(), "deleteIfExists 返回 false 时不计入删除数");
        assertEquals(0, alreadyGone.failed());
        assertTrue(Files.exists(replaced));
    }

    private static void setModified(Path file, Instant modified) throws IOException
    {
        Files.setLastModifiedTime(file, FileTime.from(modified));
    }
}
