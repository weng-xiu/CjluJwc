package com.yu.quartz.task;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;
import com.yu.common.config.RuoYiConfig;

/** Quartz 下载清理任务与配置、下载目录的装配测试。 */
class DownloadFileCleanupTaskTest
{
    @TempDir
    Path tempDir;

    private String previousProfile;

    @BeforeEach
    void setUp()
    {
        previousProfile = RuoYiConfig.getProfile();
        new RuoYiConfig().setProfile(tempDir.toString());
    }

    @AfterEach
    void tearDown()
    {
        new RuoYiConfig().setProfile(previousProfile);
    }

    @Test
    @DisplayName("按配置保留期和批量上限清理真实下载目录")
    void cleanup_usesConfiguredRetentionAndBatch() throws Exception
    {
        Path downloadDir = Files.createDirectory(tempDir.resolve("download"));
        Path first = Files.writeString(downloadDir.resolve("first.xlsx"), "first");
        Path second = Files.writeString(downloadDir.resolve("second.xlsx"), "second");
        Path recent = Files.writeString(downloadDir.resolve("recent.xlsx"), "recent");
        Instant now = Instant.now();
        FileTime expired = FileTime.from(now.minus(java.time.Duration.ofDays(8)));
        Files.setLastModifiedTime(first, expired);
        Files.setLastModifiedTime(second, expired);
        Files.setLastModifiedTime(recent, FileTime.from(now.minus(java.time.Duration.ofDays(6))));

        DownloadFileCleanupTask task = new DownloadFileCleanupTask();
        ReflectionTestUtils.setField(task, "retentionDays", 7);
        ReflectionTestUtils.setField(task, "batchSize", 1);

        task.cleanup();

        assertFalse(Files.exists(first) && Files.exists(second), "两个过期文件中只能删除一个");
        assertTrue(Files.exists(recent));
        try (var files = Files.list(downloadDir))
        {
            assertEquals(2, files.count(), "一个过期文件与一个近期文件应保留");
        }
    }

    @Test
    @DisplayName("下载目录尚不存在时不抛异常，避免首次导出前调度失败")
    void cleanup_missingDirectoryIsNoop()
    {
        DownloadFileCleanupTask task = new DownloadFileCleanupTask();
        ReflectionTestUtils.setField(task, "retentionDays", 7);
        ReflectionTestUtils.setField(task, "batchSize", 500);

        assertDoesNotThrow(task::cleanup);
    }

    private static void setModified(Path file, Instant modified) throws IOException
    {
        Files.setLastModifiedTime(file, FileTime.from(modified));
    }
}
