-- =====================================================================================
-- 版本：V20261129.1
-- 标题：异步 Office 任务表与 Quartz 维护任务（T-6 / E3）
-- 目的：为导入/导出长任务提供持久化状态机、进度查询、跨实例恢复与结果下载载体。
-- 做法：sys_office_task + 活动任务生成列唯一索引；officeTaskJob.maintain() 每分钟
--       重派遗留待执行任务、收敛超时任务并清理过期结果。调度统一走 Quartz sys_job。
-- 状态机：'0' 待执行 → '1' 执行中 → '2' 成功 / '3' 失败。
-- 幂等：CREATE TABLE IF NOT EXISTS + sys_job invoke_target 判重。
-- 回滚：db/rollback/V20261129_1__add_office_task.sql（须先回滚应用版本）。
-- 执行说明：本机存量库按既有约定「人工应用 + 带回滚脚本」，FLYWAY_ENABLED 默认 false。
-- =====================================================================================

CREATE TABLE IF NOT EXISTS `sys_office_task` (
  `task_id` bigint NOT NULL AUTO_INCREMENT COMMENT '任务ID',
  `task_type` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '服务端注册的处理器类型',
  `biz_key` varchar(100) COLLATE utf8mb4_general_ci NOT NULL DEFAULT '' COMMENT '业务互斥键',
  `owner_user_id` bigint NOT NULL COMMENT '提交用户ID',
  `owner_username` varchar(64) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '提交用户名',
  `principal_json` mediumtext COLLATE utf8mb4_general_ci COMMENT '最小身份与数据权限快照（无密码/token/联系方式）',
  `request_json` mediumtext COLLATE utf8mb4_general_ci COMMENT '处理器请求参数快照',
  `input_file_name` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '导入文件原名',
  `input_data` longblob COMMENT '导入文件字节',
  `task_status` char(1) COLLATE utf8mb4_general_ci NOT NULL DEFAULT '0' COMMENT '任务状态（0待执行 1执行中 2成功 3失败）',
  `total_count` int NOT NULL DEFAULT '0' COMMENT '总记录数',
  `processed_count` int NOT NULL DEFAULT '0' COMMENT '已处理记录数',
  `result_json` mediumtext COLLATE utf8mb4_general_ci COMMENT '导入结果或导出摘要',
  `result_data` longblob COMMENT '导出结果字节',
  `result_file_name` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '结果文件名',
  `content_type` varchar(128) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '结果MIME类型',
  `error_msg` varchar(1000) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '失败原因（超长截断）',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `start_time` datetime DEFAULT NULL COMMENT '开始执行时间',
  `end_time` datetime DEFAULT NULL COMMENT '结束时间',
  `expire_time` datetime DEFAULT NULL COMMENT '过期清理时间',
  `active_key` varchar(191) COLLATE utf8mb4_general_ci GENERATED ALWAYS AS (
    (case when `task_status` in ('0','1')
      then concat(`owner_user_id`, ':', `task_type`, ':', `biz_key`)
      else null end)
  ) STORED COMMENT '活动任务键（仅用于唯一约束，业务不读写）',
  PRIMARY KEY (`task_id`),
  UNIQUE KEY `uk_office_task_active` (`active_key`),
  KEY `idx_office_task_owner` (`owner_user_id`,`create_time`),
  KEY `idx_office_task_status_create` (`task_status`,`create_time`),
  KEY `idx_office_task_expire` (`expire_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='异步Office任务表';

-- Quartz 每分钟维护一次；concurrent=1 禁止单实例同轮重叠，多实例由任务状态机兜底。
INSERT INTO sys_job (job_name, job_group, invoke_target, cron_expression, misfire_policy, concurrent, status, create_by, create_time, remark)
SELECT '异步Office任务维护', 'SYSTEM', 'officeTaskJob.maintain()', '0 0/1 * * * ?', '3', '1', '0', 'system', NOW(),
       'T-6/E3：重派遗留待执行任务、收敛超时任务并清理过期结果；bean=officeTaskJob'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_job WHERE invoke_target = 'officeTaskJob.maintain()');
