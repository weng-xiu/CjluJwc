-- 回滚 V20261129.1 —— 异步 Office 任务表与 Quartz 维护任务。
-- 执行顺序：先回退应用版本，再删除 sys_job 种子与任务表。
-- 后果：待执行/执行中任务轨迹与未过期结果文件丢失；已落库的业务数据不受影响。
DELETE FROM sys_job WHERE invoke_target = 'officeTaskJob.maintain()';
DROP TABLE IF EXISTS `sys_office_task`;
