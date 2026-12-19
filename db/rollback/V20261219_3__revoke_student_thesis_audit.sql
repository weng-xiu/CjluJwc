-- =====================================================================================
-- 回滚 V20261219.3 —— 恢复学生角色的「论文指导审核」权限授予
-- 幂等：NOT EXISTS 去重，可重复执行。
-- =====================================================================================
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`)
SELECT r.`role_id`, m.`menu_id`
  FROM `sys_role` r, `sys_menu` m
 WHERE r.`role_key` = 'student'
   AND m.`perms` = 'portal:thesis:audit'
   AND NOT EXISTS (
       SELECT 1 FROM `sys_role_menu` rm
        WHERE rm.`role_id` = r.`role_id` AND rm.`menu_id` = m.`menu_id`
   );
