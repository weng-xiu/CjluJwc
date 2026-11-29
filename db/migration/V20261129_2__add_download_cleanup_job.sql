-- =====================================================================================
-- 版本：V20261129.2
-- 标题：下载目录过期文件清理任务（S-3）
-- 目的：导出件长期堆积在 ruoyi.profile/download，归属登记 TTL 只限制下载权限，不回收磁盘文件。
-- 做法：新增 Quartz job：downloadFileCleanupTask.cleanup()，每日 03:30 清理超过保留期的普通文件。
-- 边界：只处理下载目录第一层普通文件，不递归、不跟随符号链接；单批限量由应用配置控制。
-- 幂等：sys_job invoke_target 判重。
-- 回滚：db/rollback/V20261129_2__add_download_cleanup_job.sql
-- 执行说明：本机存量库按既有约定「人工应用 + 带回滚脚本」，FLYWAY_ENABLED 默认 false。
-- =====================================================================================

INSERT INTO sys_job (job_name, job_group, invoke_target, cron_expression, misfire_policy, concurrent, status, create_by, create_time, remark)
SELECT '下载目录过期文件清理', 'SYSTEM', 'downloadFileCleanupTask.cleanup()', '0 30 3 * * ?', '3', '1', '0', 'system', NOW(),
       'S-3：每日清理下载目录中超过保留期的普通文件；保留期/批量见 yu.download-cleanup 配置，不递归、不跟随符号链接'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_job WHERE invoke_target = 'downloadFileCleanupTask.cleanup()');

SELECT '下载目录清理job' AS item, COUNT(1) AS cnt
FROM sys_job
WHERE invoke_target = 'downloadFileCleanupTask.cleanup()';
