package com.yu.quartz.task;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import com.yu.common.config.RuoYiConfig;
import com.yu.common.utils.file.DownloadFileCleaner;
import com.yu.common.utils.file.DownloadFileCleaner.CleanupResult;

/**
 * 下载目录过期文件清理任务（S-3）。
 *
 * <p>由 Quartz 通过 {@code downloadFileCleanupTask.cleanup()} 每日调用。
 * 保留期和单批数量通过 {@code yu.download-cleanup.*} 配置，异常向上抛出，由 Quartz 记录失败日志。</p>
 */
@Component("downloadFileCleanupTask")
public class DownloadFileCleanupTask
{
    private static final Logger log = LoggerFactory.getLogger(DownloadFileCleanupTask.class);

    @Value("${yu.download-cleanup.retention-days:7}")
    private int retentionDays;

    @Value("${yu.download-cleanup.batch-size:500}")
    private int batchSize;

    /** 清理下载目录中超过保留期的普通文件。 */
    public void cleanup()
    {
        String configuredPath = RuoYiConfig.getDownloadPath();
        if (configuredPath == null || configuredPath.isBlank())
        {
            log.error("下载目录未配置，跳过过期文件清理");
            return;
        }

        Path downloadDir = Path.of(configuredPath).toAbsolutePath().normalize();
        if (!Files.isDirectory(downloadDir, LinkOption.NOFOLLOW_LINKS))
        {
            log.warn("下载目录不存在或不是普通目录，跳过过期文件清理：{}", downloadDir);
            return;
        }

        try
        {
            CleanupResult result = DownloadFileCleaner.cleanup(downloadDir,
                    Duration.ofDays(Math.max(1, retentionDays)), Math.max(1, batchSize), Instant.now());
            if (result.deleted() > 0 || result.failed() > 0)
            {
                log.info("下载目录过期文件清理完成：deleted={}, failed={}, retentionDays={}, batchSize={}",
                        result.deleted(), result.failed(), Math.max(1, retentionDays), Math.max(1, batchSize));
            }
        }
        catch (IOException | RuntimeException e)
        {
            log.error("下载目录过期文件清理失败：{}", downloadDir, e);
            throw new IllegalStateException("下载目录过期文件清理失败", e);
        }
    }
}
