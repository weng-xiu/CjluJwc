-- =====================================================================================
-- 版本：V20261129.3
-- 标题：操作日志与抽签任务保留期清理（S-9 / T-5 余面）
-- 目的：sys_oper_log 与 tpm_lottery_task 此前只有人工清理，历史记录持续增长。
-- 做法：新增两个 Quartz job，每日分批清理超过保留期的记录；sys_office_task 已有
--       officeTaskJob.maintain() 的 expire_time 清理链路，本迁移不重复注册。
-- 边界：操作日志按 oper_time；抽签任务只清理已成功/失败且 end_time 非空的行；
--       单轮批次与保留期由 yu.oper-log-retention.* / yu.lottery-task-retention.* 控制。
--       为抽签任务清理补 (task_status, end_time) 组合索引，避免每轮扫描终态历史。
-- 幂等：sys_job invoke_target 判重；索引按 information_schema.statistics 判存在。
-- 回滚：db/rollback/V20261129_3__add_retention_cleanup_jobs.sql
-- 执行说明：本机存量库按既有约定「人工应用 + 带回滚脚本」，FLYWAY_ENABLED 默认 false。
-- =====================================================================================

-- ---------------------------------------------------------------------------
-- 0) 抽签任务保留清理索引：状态等值 + 结束时间范围
-- ---------------------------------------------------------------------------
SET @idx_exists = (SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'tpm_lottery_task'
      AND index_name = 'idx_lottery_task_status_end');

SET @sql = IF(@idx_exists = 0,
    'ALTER TABLE `tpm_lottery_task`
ADD INDEX `idx_lottery_task_status_end` (`task_status`, `end_time`)',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 1) Quartz 任务：按 invoke_target 幂等注册
-- ---------------------------------------------------------------------------
INSERT INTO sys_job (job_name, job_group, invoke_target, cron_expression, misfire_policy, concurrent, status, create_by, create_time, remark)
SELECT '操作日志保留期清理', 'SYSTEM', 'operLogRetentionTask.cleanup()', '0 0 4 * * ?', '3', '1', '0', 'system', NOW(),
       'S-9：每日分批清理超过保留期的操作日志；保留期/批量见 yu.oper-log-retention 配置'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_job WHERE invoke_target = 'operLogRetentionTask.cleanup()');

INSERT INTO sys_job (job_name, job_group, invoke_target, cron_expression, misfire_policy, concurrent, status, create_by, create_time, remark)
SELECT '抽签任务保留期清理', 'TPM', 'lotteryTaskRetentionTask.cleanup()', '0 20 4 * * ?', '3', '1', '0', 'system', NOW(),
       'T-5：每日分批清理超过保留期的终态抽签任务，活动任务不删除；保留期/批量见 yu.lottery-task-retention 配置'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_job WHERE invoke_target = 'lotteryTaskRetentionTask.cleanup()');

SELECT invoke_target AS item, COUNT(1) AS cnt
FROM sys_job
WHERE invoke_target IN ('operLogRetentionTask.cleanup()', 'lotteryTaskRetentionTask.cleanup()')
GROUP BY invoke_target;
