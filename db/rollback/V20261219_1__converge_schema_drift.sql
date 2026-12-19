-- =====================================================================================
-- 回滚：V20261219.1 运行库结构收敛
-- IRREVERSIBLE: 本迁移用于修复存量库缺列/缺表导致的 500；回滚会重新引入故障。
-- 仅当确认同时回退应用版本、且接受相关功能不可用后，才由 DBA 手工执行以下语句；
-- V1 基线内定义的 del_flag/stat_time/batch_no 等列不建议回滚删除。
-- =====================================================================================

DROP TABLE IF EXISTS `tpm_lottery_task`;
DROP TABLE IF EXISTS `sys_office_task`;
DELETE FROM `sys_job` WHERE `invoke_target` = 'officeTaskJob.maintain()';

SET @i = (SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'tpm_selection_enrollment' AND index_name = 'uk_enroll_active');
SET @s = IF(@i > 0, 'ALTER TABLE `tpm_selection_enrollment` DROP INDEX `uk_enroll_active`', 'SELECT 1');
PREPARE stmt FROM @s; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'tpm_selection_enrollment' AND column_name = 'active_slot');
SET @s = IF(@c > 0, 'ALTER TABLE `tpm_selection_enrollment` DROP COLUMN `active_slot`', 'SELECT 1');
PREPARE stmt FROM @s; EXECUTE stmt; DEALLOCATE PREPARE stmt;
