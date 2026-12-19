-- =====================================================================================
-- V20261219.6 —— 补齐被 baseline 跳过的 Quartz 定时任务与告警参数
-- 背景：存量库以 FLYWAY_BASELINE_VERSION=20261212_1 打基线，基线号及更早的迁移不执行，
--       以下四条定时任务与两个告警参数在存量库中从未落库，导致：
--         1) 下载目录过期文件无清理（V20261129_2）→ 磁盘持续增长；
--         2) 操作日志、抽签任务无保留期清理（V20261129_3）→ 表持续膨胀且缺组合索引；
--         3) 选课容量水位无告警通知（V20261018_1）；
--         4) 数据对接同步任务改由 Quartz 调度后无任何触发入口（V20261016_1）→ 同步任务不再执行。
--       对应 Bean 均已存在于代码（syncTaskJob / selectionCapacityTask / downloadFileCleanupTask /
--       operLogRetentionTask / lotteryTaskRetentionTask），仅缺 sys_job 注册。
-- 做法：按原迁移内容幂等补写 sys_job / sys_config / 组合索引。
-- 幂等：sys_job 按 invoke_target、sys_config 按 config_key、索引按 information_schema 判重。
-- 回滚：db/rollback/V20261219_6__restore_skipped_quartz_jobs.sql
-- =====================================================================================

-- ---------------------------------------------------------------------------
-- 0) 抽签任务保留清理索引（原 V20261129_3）
-- ---------------------------------------------------------------------------
SET @idx_exists = (SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'tpm_lottery_task'
      AND index_name = 'idx_lottery_task_status_end');

SET @ddl = IF(@idx_exists = 0,
    'ALTER TABLE `tpm_lottery_task` ADD INDEX `idx_lottery_task_status_end` (`task_status`, `end_time`)',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 1) 数据对接同步任务调度（原 V20261016_1）：每分钟扫描到期同步任务
-- ---------------------------------------------------------------------------
INSERT INTO sys_job (job_name, job_group, invoke_target, cron_expression, misfire_policy, concurrent, status, create_by, create_time, remark)
SELECT '数据对接同步任务调度', 'SYSTEM', 'syncTaskJob.scanAndExecute()', '0 0/1 * * * ?', '3', '1', '0', 'system', NOW(),
       'G7 调度双轨收敛：yu-dis 同步任务到期扫描由 Quartz 统一调度（原 Spring @Scheduled 已移除）'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_job WHERE invoke_target = 'syncTaskJob.scanAndExecute()');

-- ---------------------------------------------------------------------------
-- 2) 选课容量水位告警 + 阈值参数（原 V20261018_1）
-- ---------------------------------------------------------------------------
INSERT INTO sys_job (job_name, job_group, invoke_target, cron_expression, misfire_policy, concurrent, status, create_by, create_time, remark)
SELECT '选课容量水位告警检查', 'SYSTEM', 'selectionCapacityTask.check()', '0 0/5 * * * ?', '3', '1', '0', 'system', NOW(),
       'P2 容量水位告警：扫描进行中选课轮次，开课容量使用率达阈值或满员即写系统通知（阈值/冷却期见参数配置 tpm.selection.alert.*）'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_job WHERE invoke_target = 'selectionCapacityTask.check()');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '选课容量水位告警阈值(百分比)', 'tpm.selection.alert.capacityPercent', '90', 'Y', 'system', NOW(),
       'P2：进行中轮次内开课已选人数达到容量该百分比即计入水位告警明细'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'tpm.selection.alert.capacityPercent');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '选课容量告警冷却分钟数', 'tpm.selection.alert.cooldownMinutes', '30', 'Y', 'system', NOW(),
       'P2：同一选课轮次两次容量告警的最小间隔（分钟），防刷屏'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'tpm.selection.alert.cooldownMinutes');

-- ---------------------------------------------------------------------------
-- 3) 下载目录过期文件清理（原 V20261129_2）
-- ---------------------------------------------------------------------------
INSERT INTO sys_job (job_name, job_group, invoke_target, cron_expression, misfire_policy, concurrent, status, create_by, create_time, remark)
SELECT '下载目录过期文件清理', 'SYSTEM', 'downloadFileCleanupTask.cleanup()', '0 30 3 * * ?', '3', '1', '0', 'system', NOW(),
       'S-3：每日清理下载目录中超过保留期的普通文件；保留期/批量见 yu.download-cleanup 配置，不递归、不跟随符号链接'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_job WHERE invoke_target = 'downloadFileCleanupTask.cleanup()');

-- ---------------------------------------------------------------------------
-- 4) 操作日志与抽签任务保留期清理（原 V20261129_3）
-- ---------------------------------------------------------------------------
INSERT INTO sys_job (job_name, job_group, invoke_target, cron_expression, misfire_policy, concurrent, status, create_by, create_time, remark)
SELECT '操作日志保留期清理', 'SYSTEM', 'operLogRetentionTask.cleanup()', '0 0 4 * * ?', '3', '1', '0', 'system', NOW(),
       'S-9：每日分批清理超过保留期的操作日志；保留期/批量见 yu.oper-log-retention 配置'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_job WHERE invoke_target = 'operLogRetentionTask.cleanup()');

INSERT INTO sys_job (job_name, job_group, invoke_target, cron_expression, misfire_policy, concurrent, status, create_by, create_time, remark)
SELECT '抽签任务保留期清理', 'TPM', 'lotteryTaskRetentionTask.cleanup()', '0 20 4 * * ?', '3', '1', '0', 'system', NOW(),
       'T-5：每日分批清理超过保留期的终态抽签任务，活动任务不删除；保留期/批量见 yu.lottery-task-retention 配置'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_job WHERE invoke_target = 'lotteryTaskRetentionTask.cleanup()');

-- 验证
SELECT invoke_target, cron_expression FROM sys_job
 WHERE invoke_target IN ('syncTaskJob.scanAndExecute()', 'selectionCapacityTask.check()',
                         'downloadFileCleanupTask.cleanup()', 'operLogRetentionTask.cleanup()',
                         'lotteryTaskRetentionTask.cleanup()');
