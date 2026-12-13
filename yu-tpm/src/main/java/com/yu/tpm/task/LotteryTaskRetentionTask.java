package com.yu.tpm.task;

import java.util.Date;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.yu.common.utils.date.DateUtils;
import com.yu.tpm.service.impl.TpmLotteryTaskServiceImpl;

/**
 * 抽签任务保留期清理任务（bean：lotteryTaskRetentionTask）。
 *
 * <p>只删除已成功/失败且结束时间超过保留期的任务，活动任务永远保留。
 * 单轮最多执行 10 批，避免历史积压时长时间占用 Quartz 线程。</p>
 */
@Component("lotteryTaskRetentionTask")
public class LotteryTaskRetentionTask
{
    private static final Logger log = LoggerFactory.getLogger(LotteryTaskRetentionTask.class);
    private static final int MAX_BATCHES = 10;
    private static final int MAX_BATCH_SIZE = 1000;
    private static final long DAY_MILLIS = 86400000L;

    @Autowired
    private TpmLotteryTaskServiceImpl lotteryTaskService;

    @Value("${yu.lottery-task-retention.retention-days:180}")
    private int retentionDays;

    @Value("${yu.lottery-task-retention.batch-size:500}")
    private int batchSize;

    /** Quartz 无参入口。 */
    public void cleanup()
    {
        cleanup(DateUtils.getNowDate());
    }

    /** 显式时间的包内入口，供测试固定保留期边界。 */
    void cleanup(Date now)
    {
        int safeRetentionDays = Math.max(1, retentionDays);
        int safeBatchSize = Math.max(1, Math.min(batchSize, MAX_BATCH_SIZE));
        Date cutoff = new Date(now.getTime() - safeRetentionDays * DAY_MILLIS);
        int deleted = 0;
        for (int round = 0; round < MAX_BATCHES; round++)
        {
            int rows = lotteryTaskService.deleteExpiredTasks(cutoff, safeBatchSize);
            deleted += rows;
            if (rows < safeBatchSize)
            {
                break;
            }
        }
        if (deleted > 0)
        {
            log.info("抽签任务保留期清理完成：deleted={}, retentionDays={}, batchSize={}",
                    deleted, safeRetentionDays, safeBatchSize);
        }
    }
}
