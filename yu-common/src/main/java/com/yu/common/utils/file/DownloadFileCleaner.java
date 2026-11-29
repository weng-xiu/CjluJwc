package com.yu.common.utils.file;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 下载目录过期文件清理（S-3）。
 *
 * <p>只扫描下载目录的第一层普通文件：不递归子目录、不跟随符号链接，也不删除目录。
 * 单轮只处理有限数量，避免历史文件堆积时长时间占用 Quartz 线程。</p>
 */
public final class DownloadFileCleaner
{
    private static final Logger log = LoggerFactory.getLogger(DownloadFileCleaner.class);

    private static final LinkOption[] NO_FOLLOW_LINKS = { LinkOption.NOFOLLOW_LINKS };

    private DownloadFileCleaner()
    {
    }

    /**
     * 清理超过保留期的下载文件。
     *
     * @param downloadDir 下载目录
     * @param retention 保留期，必须大于零
     * @param batchSize 单轮最多处理的过期文件数，小于 1 时按 1 处理
     * @param now 当前时间，显式传入以便测试固定时间边界
     * @return 删除成功与失败数量
     * @throws IOException 无法打开下载目录时抛出，由调度任务记录失败
     */
    public static CleanupResult cleanup(Path downloadDir, Duration retention, int batchSize, Instant now)
            throws IOException
    {
        if (downloadDir == null || retention == null || now == null)
        {
            throw new IllegalArgumentException("下载目录、保留期和当前时间不能为空");
        }
        if (retention.isNegative() || retention.isZero())
        {
            throw new IllegalArgumentException("下载文件保留期必须大于零");
        }

        Path root = downloadDir.toAbsolutePath().normalize();
        if (!Files.isDirectory(root, NO_FOLLOW_LINKS))
        {
            return new CleanupResult(0, 0);
        }

        Instant cutoff = now.minus(retention);
        int limit = Math.max(1, batchSize);
        int deleted = 0;
        int failed = 0;
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(root))
        {
            for (Path candidate : stream)
            {
                if (deleted + failed >= limit)
                {
                    break;
                }
                if (!root.equals(candidate.getParent()))
                {
                    continue;
                }

                BasicFileAttributes attributes;
                try
                {
                    attributes = Files.readAttributes(candidate, BasicFileAttributes.class, NO_FOLLOW_LINKS);
                }
                catch (IOException | SecurityException e)
                {
                    failed++;
                    log.warn("读取下载文件属性失败，跳过：fileName={}, 原因={}",
                            candidate.getFileName(), e.getMessage());
                    continue;
                }
                if (!attributes.isRegularFile() || attributes.lastModifiedTime().toInstant().isAfter(cutoff))
                {
                    continue;
                }

                try
                {
                    // 删除前再次确认仍是普通文件，避免把扫描期间替换进来的目录或符号链接当作导出件。
                    if (Files.isRegularFile(candidate, NO_FOLLOW_LINKS) && Files.deleteIfExists(candidate))
                    {
                        deleted++;
                    }
                }
                catch (IOException | SecurityException e)
                {
                    failed++;
                    log.warn("删除过期下载文件失败：fileName={}, 原因={}",
                            candidate.getFileName(), e.getMessage());
                }
            }
        }
        return new CleanupResult(deleted, failed);
    }

    /** 单轮清理结果。 */
    public record CleanupResult(int deleted, int failed)
    {
    }
}
