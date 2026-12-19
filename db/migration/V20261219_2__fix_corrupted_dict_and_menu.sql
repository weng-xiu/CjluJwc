-- =====================================================================================
-- V20261219.2 —— 修复 db/ci 历史快照带入的乱码字典/菜单名称
-- 背景：2026-07-31 批次种子数据在导出时编码损坏，导致专业管理学历层次显示 ??、
--       年级显示 2023?、毕业/学位自动审核按钮显示 ??????。
-- 做法：按业务主键精确回填正确文案（字典编码 310-317、字典类型 120/121、菜单 2766/2767）。
-- 幂等：UPDATE ... WHERE 主键 + 预期旧值，可重复执行。
-- 回滚：db/rollback/V20261219_2__fix_corrupted_dict_and_menu.sql
-- =====================================================================================

UPDATE `sys_dict_type` SET `dict_name` = '学历层次', `remark` = '专业学历层次（专科/本科/硕士/博士）'
 WHERE `dict_id` = 120 AND `dict_type` = 'brm_education_level';

UPDATE `sys_dict_type` SET `dict_name` = '年级', `remark` = '班级年级（入学年份）'
 WHERE `dict_id` = 121 AND `dict_type` = 'brm_grade';

UPDATE `sys_dict_data` SET `dict_label` = '专科', `dict_value` = '专科' WHERE `dict_code` = 310 AND `dict_type` = 'brm_education_level';
UPDATE `sys_dict_data` SET `dict_label` = '本科', `dict_value` = '本科' WHERE `dict_code` = 311 AND `dict_type` = 'brm_education_level';
UPDATE `sys_dict_data` SET `dict_label` = '硕士', `dict_value` = '硕士' WHERE `dict_code` = 312 AND `dict_type` = 'brm_education_level';
UPDATE `sys_dict_data` SET `dict_label` = '博士', `dict_value` = '博士' WHERE `dict_code` = 313 AND `dict_type` = 'brm_education_level';

UPDATE `sys_dict_data` SET `dict_label` = '2023级' WHERE `dict_code` = 314 AND `dict_type` = 'brm_grade';
UPDATE `sys_dict_data` SET `dict_label` = '2024级' WHERE `dict_code` = 315 AND `dict_type` = 'brm_grade';
UPDATE `sys_dict_data` SET `dict_label` = '2025级' WHERE `dict_code` = 316 AND `dict_type` = 'brm_grade';
UPDATE `sys_dict_data` SET `dict_label` = '2026级' WHERE `dict_code` = 317 AND `dict_type` = 'brm_grade';

UPDATE `sys_menu` SET `menu_name` = '毕业自动审核'
 WHERE `menu_id` = 2766 AND `perms` = 'sam:graduationReview:audit';

UPDATE `sys_menu` SET `menu_name` = '学位自动审核'
 WHERE `menu_id` = 2767 AND `perms` = 'sam:degreeReview:audit';
