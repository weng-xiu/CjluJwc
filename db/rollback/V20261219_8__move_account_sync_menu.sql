-- =====================================================================================
-- 回滚 V20261219.8 —— 「账号同步管理」菜单移回「系统管理」下，并撤销本迁移补的父目录授权
-- 说明：仅撤销「因本迁移而补」的 2000 授权——即角色持有 2560、且在 2000 直接子菜单中
--       除 2560 外不持有任何其他菜单（说明其 2000 授权来自本迁移，而非原有业务授权）。
-- =====================================================================================

UPDATE `sys_menu`
   SET `parent_id` = 1, `order_num` = 11
 WHERE `menu_id` = 2560 AND `parent_id` = 2000;

-- 撤销仅因本迁移而补的 2000 父目录授权
DELETE rm
  FROM `sys_role_menu` rm
  JOIN (SELECT DISTINCT role_id FROM `sys_role_menu` WHERE `menu_id` = 2560) h
    ON h.`role_id` = rm.`role_id`
  LEFT JOIN (
       SELECT r3.`role_id`
         FROM `sys_menu` m
         JOIN `sys_role_menu` r3 ON r3.`menu_id` = m.`menu_id`
        WHERE m.`parent_id` = 2000 AND m.`menu_id` <> 2560
  ) other ON other.`role_id` = rm.`role_id`
 WHERE rm.`menu_id` = 2000
   AND other.`role_id` IS NULL;
