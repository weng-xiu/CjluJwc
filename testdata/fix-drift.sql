-- ============================================================================
-- Q1 第十七批 · Schema 漂移幂等自愈（fix-drift.sql）
-- 背景：部分实体/Mapper 已升级字段，但沙箱库 DDL 未跟上（total=0 时不报错，
--       一旦有数据查询即 500 Unknown column）。本脚本用 information_schema +
--       PREPARE 做【幂等】补列，可重复执行；已存在则跳过。
-- 依赖：由 reset-all.sql 在清场/播种前 SOURCE，路径相对【仓库根】。
-- ============================================================================

-- aem_grade_record.lock_time（成绩锁定时间；AemGradeRecordMapper 查询列）
SET @s := IF((SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='aem_grade_record' AND COLUMN_NAME='lock_time')=0,
  'ALTER TABLE aem_grade_record ADD COLUMN lock_time DATETIME NULL AFTER submit_time', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

-- tpm_schedule.del_flag（TpmScheduleAdjustmentMapper join 需要）
SET @s := IF((SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='tpm_schedule' AND COLUMN_NAME='del_flag')=0,
  'ALTER TABLE tpm_schedule ADD COLUMN del_flag CHAR(1) NULL DEFAULT ''0''', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

-- tpm_selection_round：抽签/退改选窗口 6 列（TpmSelectionRoundMapper.selectTpmSelectionRoundList 查询列）
SET @s := IF((SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='tpm_selection_round' AND COLUMN_NAME='lottery_seed')=0,
  'ALTER TABLE tpm_selection_round ADD COLUMN lottery_seed BIGINT NULL AFTER status', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @s := IF((SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='tpm_selection_round' AND COLUMN_NAME='lottery_time')=0,
  'ALTER TABLE tpm_selection_round ADD COLUMN lottery_time DATETIME NULL AFTER lottery_seed', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @s := IF((SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='tpm_selection_round' AND COLUMN_NAME='lottery_mode')=0,
  'ALTER TABLE tpm_selection_round ADD COLUMN lottery_mode VARCHAR(20) NULL DEFAULT ''random'' AFTER lottery_time', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @s := IF((SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='tpm_selection_round' AND COLUMN_NAME='allow_drop_adjust')=0,
  'ALTER TABLE tpm_selection_round ADD COLUMN allow_drop_adjust CHAR(1) NULL DEFAULT ''0'' AFTER lottery_mode', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @s := IF((SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='tpm_selection_round' AND COLUMN_NAME='drop_adjust_start')=0,
  'ALTER TABLE tpm_selection_round ADD COLUMN drop_adjust_start DATETIME NULL AFTER allow_drop_adjust', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @s := IF((SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='tpm_selection_round' AND COLUMN_NAME='drop_adjust_end')=0,
  'ALTER TABLE tpm_selection_round ADD COLUMN drop_adjust_end DATETIME NULL AFTER drop_adjust_start', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

-- tpm_course_offering：弹性扩容 3 列（TpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId 查询列）
SET @s := IF((SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='tpm_course_offering' AND COLUMN_NAME='elastic_enabled')=0,
  'ALTER TABLE tpm_course_offering ADD COLUMN elastic_enabled CHAR(1) NULL DEFAULT ''0'' AFTER offering_status', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @s := IF((SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='tpm_course_offering' AND COLUMN_NAME='elastic_max')=0,
  'ALTER TABLE tpm_course_offering ADD COLUMN elastic_max INT NULL AFTER elastic_enabled', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @s := IF((SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='tpm_course_offering' AND COLUMN_NAME='elastic_step')=0,
  'ALTER TABLE tpm_course_offering ADD COLUMN elastic_step INT NULL AFTER elastic_max', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

-- ============================================================================
-- 2026-10-04 E2E 核验补充：缺表 sys_message/sys_todo/portal_column/portal_article/
-- portal_notice 及 tpm_course_library.del_flag / tpm_training_plan.del_flag。
-- 统一收敛在 sql/phase38_schema_drift_fix.sql（幂等），此处 SOURCE 保证重建库后自愈。
-- 注意：SOURCE 路径相对【仓库根】（与 reset-all.sql 的调用目录一致）。
-- ============================================================================
SOURCE sql/phase38_schema_drift_fix.sql;
