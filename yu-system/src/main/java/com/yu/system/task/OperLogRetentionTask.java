package com.yu.system.task;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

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
 *
 * <p>S-9：若 {@code sys_oper_log} 已按月分区，则优先 DROP 过期分区（代价从删数据降为删文件），
 * 并在当月分区缺失时从 p_max 自动补建；未分区表（查不到分区）保持原有分批 DELETE 行为，
 * 因此该改动可在分区变更单执行前安全上线。</p>
 */
@Component("operLogRetentionTask")
public class OperLogRetentionTask
{
    private static final Logger log = LoggerFactory.getLogger(OperLogRetentionTask.class);
    private static final int MAX_BATCHES = 10;
    private static final int MAX_BATCH_SIZE = 1000;
    private static final long DAY_MILLIS = 86400000L;
    private static final String MAX_PARTITION = "p_max";
    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyyMM");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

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
        int droppedPartitions = cleanupPartitions(now, cutoff);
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
        if (deleted > 0 || droppedPartitions > 0)
        {
            log.info("操作日志保留期清理完成：droppedPartitions={}, deleted={}, retentionDays={}, batchSize={}",
                    droppedPartitions, deleted, safeRetentionDays, safeBatchSize);
        }
    }

    /**
     * S-9：分区表清理（补建当月分区 + DROP 过期分区）；未分区或查询失败返回 0 走 DELETE 兜底。
     */
    private int cleanupPartitions(Date now, Date cutoff)
    {
        List<Map<String, Object>> partitions = loadPartitions();
        if (partitions == null || partitions.isEmpty())
        {
            return 0;
        }
        List<String> names = new ArrayList<>();
        for (Map<String, Object> partition : partitions)
        {
            Object name = partition.get("partitionName");
            if (name != null)
            {
                names.add(String.valueOf(name));
            }
        }
        ensureCurrentMonthPartition(now, names);
        int dropped = 0;
        for (Map<String, Object> partition : partitions)
        {
            Object nameValue = partition.get("partitionName");
            String name = nameValue == null ? null : String.valueOf(nameValue);
            if (name == null || MAX_PARTITION.equalsIgnoreCase(name))
            {
                continue;
            }
            Long upperBound = partitionUpperBound(partition.get("partitionDescription"));
            if (upperBound == null || upperBound > cutoff.getTime())
            {
                continue;
            }
            try
            {
                operLogService.dropPartition(name, names);
                dropped++;
            }
            catch (Exception e)
            {
                log.warn("删除过期操作日志分区失败，稍后按时间分批删除兜底：partition={}, error={}", name, e.getMessage());
            }
        }
        return dropped;
    }

    private List<Map<String, Object>> loadPartitions()
    {
        try
        {
            return operLogService.selectPartitions();
        }
        catch (Exception e)
        {
            log.warn("查询操作日志分区失败，回退按时间分批删除：{}", e.getMessage());
            return null;
        }
    }

    /**
     * 当月分区缺失且存在 p_max 时，将 p_max 重组为「当月分区 + p_max」。
     */
    private void ensureCurrentMonthPartition(Date now, List<String> names)
    {
        boolean hasMax = false;
        for (String name : names)
        {
            if (MAX_PARTITION.equalsIgnoreCase(name))
            {
                hasMax = true;
                break;
            }
        }
        if (!hasMax)
        {
            return;
        }
        YearMonth month = YearMonth.from(now.toInstant().atZone(ZoneId.systemDefault()).toLocalDate());
        String partitionName = "p" + month.format(MONTH_FORMAT);
        for (String name : names)
        {
            if (partitionName.equalsIgnoreCase(name))
            {
                return;
            }
        }
        String upperBound = month.plusMonths(1).atDay(1).format(DATE_FORMAT);
        try
        {
            operLogService.reorganizeMaxPartition(partitionName, upperBound, names);
            log.info("操作日志自动补建当月分区：partition={}, upperBound={}", partitionName, upperBound);
        }
        catch (Exception e)
        {
            log.warn("操作日志自动补建当月分区失败：partition={}, error={}", partitionName, e.getMessage());
        }
    }

    /**
     * 解析分区上界（information_schema.PARTITIONS.PARTITION_DESCRIPTION）：
     * RANGE COLUMNS 返回带单引号的日期或 MAXVALUE；无法解析返回 null（跳过该分区）。
     */
    private Long partitionUpperBound(Object description)
    {
        if (description == null)
        {
            return null;
        }
        String text = String.valueOf(description).trim();
        if (text.length() >= 2 && text.startsWith("'") && text.endsWith("'"))
        {
            text = text.substring(1, text.length() - 1);
        }
        if (text.isEmpty() || "MAXVALUE".equalsIgnoreCase(text))
        {
            return null;
        }
        try
        {
            LocalDate date = LocalDate.parse(text);
            return date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
        }
        catch (Exception e)
        {
            log.warn("无法解析操作日志分区上界，跳过该分区：description={}", description);
            return null;
        }
    }
}
