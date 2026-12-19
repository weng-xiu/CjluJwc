-- =====================================================================================
-- V20261219.1 —— 运行库结构收敛（上线前 P0 修复）
-- 背景：Boot 4 将 Flyway 自动配置拆分为独立模块 spring-boot-flyway；此前应用只引 flyway-core，
--       spring.flyway.* 未生效，存量库（由 db/ci 快照导入）缺少 V1 之后/之内的部分对象，
--       导致开课计划详情、AI 选课推荐、成绩统计详情、选课抽签、AI 公文引用 500。
-- 做法：以幂等 DDL 补齐缺失的表/列/索引，并登记 SysJob（仅当不存在）；新鲜库执行本脚本为空操作。
-- 幂等：所有 ADD COLUMN / ADD INDEX 均先查 information_schema；CREATE TABLE IF NOT EXISTS。
-- 回滚：db/rollback/V20261219_1__converge_schema_drift.sql
-- =====================================================================================

-- 1) V1 基线中定义、运行库缺失的列
-- aem_evaluation_result.del_flag
SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'aem_evaluation_result' AND column_name = 'del_flag');
SET @s = IF(@c = 0, 'ALTER TABLE `aem_evaluation_result` ADD COLUMN `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT ''0'' COMMENT ''删除标志（0存在 2删除）''', 'SELECT 1');
PREPARE stmt FROM @s; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- aem_exam_invigilation.del_flag
SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'aem_exam_invigilation' AND column_name = 'del_flag');
SET @s = IF(@c = 0, 'ALTER TABLE `aem_exam_invigilation` ADD COLUMN `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT ''0'' COMMENT ''删除标志（0存在 2删除）''', 'SELECT 1');
PREPARE stmt FROM @s; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- aem_exam_plan.del_flag
SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'aem_exam_plan' AND column_name = 'del_flag');
SET @s = IF(@c = 0, 'ALTER TABLE `aem_exam_plan` ADD COLUMN `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT ''0'' COMMENT ''删除标志（0存在 2删除）''', 'SELECT 1');
PREPARE stmt FROM @s; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- aem_exam_seat.del_flag
SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'aem_exam_seat' AND column_name = 'del_flag');
SET @s = IF(@c = 0, 'ALTER TABLE `aem_exam_seat` ADD COLUMN `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT ''0'' COMMENT ''删除标志（0存在 2删除）''', 'SELECT 1');
PREPARE stmt FROM @s; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- aem_grade_record.del_flag
SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'aem_grade_record' AND column_name = 'del_flag');
SET @s = IF(@c = 0, 'ALTER TABLE `aem_grade_record` ADD COLUMN `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT ''0'' COMMENT ''删除标志（0存在 2删除）''', 'SELECT 1');
PREPARE stmt FROM @s; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- aem_grade_review.del_flag
SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'aem_grade_review' AND column_name = 'del_flag');
SET @s = IF(@c = 0, 'ALTER TABLE `aem_grade_review` ADD COLUMN `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT ''0'' COMMENT ''删除标志（0存在 2删除）''', 'SELECT 1');
PREPARE stmt FROM @s; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- aem_grade_statistics.del_flag
SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'aem_grade_statistics' AND column_name = 'del_flag');
SET @s = IF(@c = 0, 'ALTER TABLE `aem_grade_statistics` ADD COLUMN `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT ''0'' COMMENT ''删除标志（0存在 2删除）''', 'SELECT 1');
PREPARE stmt FROM @s; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- aem_grade_statistics.stat_time
SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'aem_grade_statistics' AND column_name = 'stat_time');
SET @s = IF(@c = 0, 'ALTER TABLE `aem_grade_statistics` ADD COLUMN `stat_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT ''统计生成时间''', 'SELECT 1');
PREPARE stmt FROM @s; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- aem_grade_statistics.batch_no
SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'aem_grade_statistics' AND column_name = 'batch_no');
SET @s = IF(@c = 0, 'ALTER TABLE `aem_grade_statistics` ADD COLUMN `batch_no` varchar(32) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT ''统计批次号''', 'SELECT 1');
PREPARE stmt FROM @s; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- dis_interface_config.del_flag
SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'dis_interface_config' AND column_name = 'del_flag');
SET @s = IF(@c = 0, 'ALTER TABLE `dis_interface_config` ADD COLUMN `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT ''0'' COMMENT ''删除标志（0存在 2删除）''', 'SELECT 1');
PREPARE stmt FROM @s; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- dis_sync_task.del_flag
SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'dis_sync_task' AND column_name = 'del_flag');
SET @s = IF(@c = 0, 'ALTER TABLE `dis_sync_task` ADD COLUMN `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT ''0'' COMMENT ''删除标志（0存在 2删除）''', 'SELECT 1');
PREPARE stmt FROM @s; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- oa_document.del_flag
SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'oa_document' AND column_name = 'del_flag');
SET @s = IF(@c = 0, 'ALTER TABLE `oa_document` ADD COLUMN `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT ''0'' COMMENT ''删除标志（0存在 2删除）''', 'SELECT 1');
PREPARE stmt FROM @s; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- sam_degree_review.del_flag
SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sam_degree_review' AND column_name = 'del_flag');
SET @s = IF(@c = 0, 'ALTER TABLE `sam_degree_review` ADD COLUMN `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT ''0'' COMMENT ''删除标志（0存在 2删除）''', 'SELECT 1');
PREPARE stmt FROM @s; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- sam_graduation_review.del_flag
SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sam_graduation_review' AND column_name = 'del_flag');
SET @s = IF(@c = 0, 'ALTER TABLE `sam_graduation_review` ADD COLUMN `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT ''0'' COMMENT ''删除标志（0存在 2删除）''', 'SELECT 1');
PREPARE stmt FROM @s; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- sam_warning.del_flag
SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sam_warning' AND column_name = 'del_flag');
SET @s = IF(@c = 0, 'ALTER TABLE `sam_warning` ADD COLUMN `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT ''0'' COMMENT ''删除标志（0存在 2删除）''', 'SELECT 1');
PREPARE stmt FROM @s; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2) V1 基线中定义、运行库缺失的表
-- aem_evaluation_answer
CREATE TABLE IF NOT EXISTS `aem_evaluation_answer` (
  `answer_id` bigint NOT NULL AUTO_INCREMENT COMMENT '答题ID',
  `result_id` bigint NOT NULL COMMENT '评教结果ID',
  `questionnaire_id` bigint NOT NULL COMMENT '问卷ID',
  `question_id` bigint NOT NULL COMMENT '题目ID',
  `student_id` bigint DEFAULT NULL COMMENT '学生ID',
  `course_id` bigint DEFAULT NULL COMMENT '课程ID',
  `teacher_id` bigint DEFAULT NULL COMMENT '教师ID',
  `question_type` char(1) DEFAULT '0' COMMENT '题型（0单选1多选2评分3文本）',
  `score_value` decimal(4,1) DEFAULT '0.0' COMMENT '本题得分',
  `option_value` varchar(500) DEFAULT NULL COMMENT '选项值',
  `text_value` varchar(1000) DEFAULT NULL COMMENT '文本回答',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`answer_id`),
  KEY `idx_answer_result` (`result_id`),
  KEY `idx_answer_question` (`question_id`),
  KEY `idx_answer_tq` (`teacher_id`,`question_id`),
  KEY `idx_answer_qnaire_question` (`questionnaire_id`,`question_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='评教答题明细表';

-- 3) V1 之后迁移新增、但存量库缺失的列（幂等）
-- sam_student.id_card_cipher
SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sam_student' AND column_name = 'id_card_cipher');
SET @s = IF(@c = 0, 'ALTER TABLE `sam_student` ADD COLUMN `id_card_cipher` varchar(255) DEFAULT NULL COMMENT ''身份证号密文（AES-GCM，灰度迁移用，明文列保留于 id_card）'' AFTER `id_card`', 'SELECT 1');
PREPARE stmt FROM @s; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- tpm_course_offering.enrolled_count
SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'tpm_course_offering' AND column_name = 'enrolled_count');
SET @s = IF(@c = 0, 'ALTER TABLE `tpm_course_offering` ADD COLUMN `enrolled_count` int NOT NULL DEFAULT 0 COMMENT ''已占名额（DB 条件更新维护的唯一真相；禁止应用侧回写绝对值）'' AFTER `max_students`', 'SELECT 1');
PREPARE stmt FROM @s; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 按报名表真相回填（全量重算，幂等）
UPDATE `tpm_course_offering`
   SET `enrolled_count` = (
       SELECT COUNT(1) FROM `tpm_selection_enrollment` e
        WHERE e.`course_offering_id` = `tpm_course_offering`.`offering_id`
          AND e.`result_status` = '1'
          AND e.`del_flag` = '0');

-- tpm_selection_enrollment.active_slot + 活跃行唯一索引
SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'tpm_selection_enrollment' AND column_name = 'active_slot');
SET @s = IF(@c = 0, 'ALTER TABLE `tpm_selection_enrollment` ADD COLUMN `active_slot` tinyint GENERATED ALWAYS AS (CASE WHEN `del_flag` = ''0'' AND `result_status` IN (''1'', ''2'') THEN 1 ELSE NULL END) STORED COMMENT ''活跃行标记（1=在册/候补，退课或删除为 NULL）；仅用于唯一约束，业务不读写''', 'SELECT 1');
PREPARE stmt FROM @s; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @i = (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'tpm_selection_enrollment' AND index_name = 'uk_enroll_active');
SET @s = IF(@i = 0, 'ALTER TABLE `tpm_selection_enrollment` ADD UNIQUE KEY `uk_enroll_active` (`round_id`, `student_id`, `course_offering_id`, `active_slot`)', 'SELECT 1');
PREPARE stmt FROM @s; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 4) V1 之后迁移新增、但存量库缺失的表（幂等）
CREATE TABLE IF NOT EXISTS `tpm_lottery_task` (
  `task_id` bigint NOT NULL AUTO_INCREMENT COMMENT '抽签任务ID',
  `round_id` bigint NOT NULL COMMENT '选课轮次ID',
  `task_status` char(1) COLLATE utf8mb4_general_ci NOT NULL DEFAULT '0' COMMENT '任务状态（0待执行 1执行中 2成功 3失败）',
  `lottery_seed` bigint DEFAULT NULL COMMENT '本次抽签随机种子（成功后可复现审计）',
  `lottery_courses` int NOT NULL DEFAULT '0' COMMENT '参与抽签课程数（超容量需洗牌的课程数）',
  `total_count` int NOT NULL DEFAULT '0' COMMENT '待抽签记录数（任务快照，非实时）',
  `processed_count` int NOT NULL DEFAULT '0' COMMENT '已落库记录数（进度快照，按分块推进）',
  `admitted_count` int NOT NULL DEFAULT '0' COMMENT '中签人数',
  `rejected_count` int NOT NULL DEFAULT '0' COMMENT '落选人数',
  `error_msg` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '失败原因（超长截断）',
  `start_time` datetime DEFAULT NULL COMMENT '开始执行时间',
  `end_time` datetime DEFAULT NULL COMMENT '结束时间（成功或失败）',
  `del_flag` char(1) COLLATE utf8mb4_general_ci NOT NULL DEFAULT '0' COMMENT '删除标志（0代表存在 2代表删除）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `active_round` bigint GENERATED ALWAYS AS ((case when ((`del_flag` = '0') and (`task_status` in ('0','1'))) then `round_id` else NULL end)) STORED COMMENT '活动任务轮次（仅用于唯一约束，业务不读写）',
  PRIMARY KEY (`task_id`),
  UNIQUE KEY `uk_lottery_task_active` (`active_round`),
  KEY `idx_lottery_task_round` (`round_id`,`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='选课抽签任务表';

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

-- Quartz 每分钟维护任务（仅当不存在）
INSERT INTO sys_job (job_name, job_group, invoke_target, cron_expression, misfire_policy, concurrent, status, create_by, create_time, remark)
SELECT '异步Office任务维护', 'SYSTEM', 'officeTaskJob.maintain()', '0 0/1 * * * ?', '3', '1', '0', 'system', NOW(),
       'T-6/E3：重派遗留待执行任务、收敛超时任务并清理过期结果；bean=officeTaskJob'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_job WHERE invoke_target = 'officeTaskJob.maintain()');

-- 5) 校验：以下查询应返回 0 行缺失
SELECT 'missing_tables' AS item, COUNT(*) AS cnt FROM information_schema.tables
 WHERE table_schema = DATABASE() AND table_name IN ('tpm_lottery_task', 'sys_office_task', 'aem_evaluation_answer')
HAVING cnt < 3;
SELECT 'missing_columns' AS item, COUNT(*) AS cnt FROM information_schema.columns
 WHERE table_schema = DATABASE()
   AND ((table_name = 'tpm_course_offering' AND column_name = 'enrolled_count')
     OR (table_name = 'aem_grade_statistics' AND column_name IN ('stat_time', 'batch_no'))
     OR (table_name = 'sam_student' AND column_name = 'id_card_cipher')
     OR (table_name = 'tpm_selection_enrollment' AND column_name = 'active_slot'))
HAVING cnt < 5;
