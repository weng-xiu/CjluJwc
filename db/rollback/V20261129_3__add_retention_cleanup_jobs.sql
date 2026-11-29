-- 回滚 V20261129.3 —— 操作日志与抽签任务保留期清理任务。
-- 执行顺序：先回退应用版本，再删除 sys_job 种子与本批索引；已清理的历史记录不可恢复。
SET @idx_exists = (SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'tpm_lottery_task'
      AND index_name = 'idx_lottery_task_status_end');

SET @sql = IF(@idx_exists > 0,
    'ALTER TABLE `tpm_lottery_task` DROP INDEX `idx_lottery_task_status_end`',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

DELETE FROM sys_job
WHERE invoke_target IN ('operLogRetentionTask.cleanup()', 'lotteryTaskRetentionTask.cleanup()');

SELECT invoke_target AS item, COUNT(1) AS cnt
FROM sys_job
WHERE invoke_target IN ('operLogRetentionTask.cleanup()', 'lotteryTaskRetentionTask.cleanup()')
GROUP BY invoke_target;
