-- =====================================================================================
-- 回滚 V20261219.6 —— 移除补回的定时任务、告警参数与抽签清理索引
-- =====================================================================================
DELETE FROM sys_job
 WHERE invoke_target IN ('syncTaskJob.scanAndExecute()', 'selectionCapacityTask.check()',
                         'downloadFileCleanupTask.cleanup()', 'operLogRetentionTask.cleanup()',
                         'lotteryTaskRetentionTask.cleanup()');

DELETE FROM sys_config
 WHERE config_key IN ('tpm.selection.alert.capacityPercent', 'tpm.selection.alert.cooldownMinutes');

SET @idx_exists = (SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'tpm_lottery_task'
      AND index_name = 'idx_lottery_task_status_end');
SET @ddl = IF(@idx_exists > 0,
    'ALTER TABLE `tpm_lottery_task` DROP INDEX `idx_lottery_task_status_end`',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
