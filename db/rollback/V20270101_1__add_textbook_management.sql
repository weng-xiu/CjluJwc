-- =====================================================================================
-- 回滚：V20270101.1 —— 删除 F9 教材管理首期表与菜单
-- 对应变更：db/migration/V20270101_1__add_textbook_management.sql
-- 逆向操作：先删 sys_role_menu 授权与 sys_menu 菜单，再按依赖逆序 DROP TABLE
-- 影响表：tpm_textbook_receive / tpm_textbook_order / tpm_textbook_selection / tpm_textbook / sys_role_menu / sys_menu
-- 幂等性：是
-- 执行后必做：DELETE FROM flyway_schema_history WHERE version = '20270101.1';
-- =====================================================================================

DELETE FROM `sys_role_menu` WHERE `menu_id` IN (3530,3531,3532,3533,3534,3535,3536,3537,
  3540,3541,3542,3543,3544,3545,3546,3547,3548,
  3550,3551,3552,3553,3554,3555,
  3560,3561,3562,3563,3564,3565,3566,3570);
DELETE FROM `sys_menu` WHERE `menu_id` IN (3530,3531,3532,3533,3534,3535,3536,3537,
  3540,3541,3542,3543,3544,3545,3546,3547,3548,
  3550,3551,3552,3553,3554,3555,
  3560,3561,3562,3563,3564,3565,3566,3570);

DROP TABLE IF EXISTS tpm_textbook_receive;
DROP TABLE IF EXISTS tpm_textbook_order;
DROP TABLE IF EXISTS tpm_textbook_selection;
DROP TABLE IF EXISTS tpm_textbook;
