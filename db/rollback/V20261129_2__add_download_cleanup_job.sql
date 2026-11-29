-- 回滚 V20261129.2 —— 下载目录过期文件清理任务。
-- 执行顺序：先回退应用版本，再删除 sys_job 种子。
DELETE FROM sys_job WHERE invoke_target = 'downloadFileCleanupTask.cleanup()';

SELECT '下载目录清理job' AS item, COUNT(1) AS cnt
FROM sys_job
WHERE invoke_target = 'downloadFileCleanupTask.cleanup()';
