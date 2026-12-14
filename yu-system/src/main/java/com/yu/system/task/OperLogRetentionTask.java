package com.yu.system.task;

import java.util.Date;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.yu.common.utils.date.DateUtils;
import com.yu.system.service.impl.SysOperLogServiceImpl;

/**
 * 操作日志保留期清理任务（bean：operLogRetentionTask）。
 *
 * <p>由 Quartz 每日调用，按操作时间分批物理删除；单轮最多执行 10 批，
 * 避免历史数据积压时长时间占用调度线程。异常向上抛出，由 Quartz 记录失败。</p>
 */
@Component("operLogRetentionTask")
public class OperLogRetentionTask
{
    private static final Logger log = LoggerFactory.getLogger(OperLogRetentionTask.class);
    private static final int MAX_BATCHES = 10;
    private static final int MAX_BATCH_SIZE = 1000;
    private static final long DAY_MILLIS = 86400000L;

    @Autowired
    private SysOperLogServiceImpl operLogService;

    @Value("${yu.oper-log-retention.retention-days:180}")
    private int retentionDays;

    @Value("${yu.oper-log-retention.batch-size:500}")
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
            int rows = operLogService.deleteExpired(cutoff, safeBatchSize);
            deleted += rows;
            if (rows < safeBatchSize)
            {
                break;
            }
        }
        if (deleted > 0)
        {
            log.info("操作日志保留期清理完成：deleted={}, retentionDays={}, batchSize={}",
                    deleted, safeRetentionDays, safeBatchSize);
        }
    }
}
