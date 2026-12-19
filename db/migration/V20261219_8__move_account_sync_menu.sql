-- =====================================================================================
-- V20261219.8 —— 「账号同步管理」菜单由「系统管理」移至「基础资源管理」下
-- 背景：菜单 2560（component=system/user/AccountSync）原挂在顶级目录「系统管理」(menu_id=1)
--       下，业务上属于基础资源/人员账号范畴，按产品要求移至「基础资源管理」(menu_id=2000)。
-- 做法：
--   1) sys_menu 2560 parent_id 1→2000，order_num 11→4（排在 基础信息管理/教师信息管理/教室资源管理 之后）；
--   2) 保可见：给持有 2560 但未持有新父目录 2000 的角色补父目录授权
--      （当前仅教务处管理员 role_id=3 需要；超管 role_id=1 内置放行，补了也无副作用）。
-- 路由变化：/system/accountSync → /brm/accountSync（component 不变）。
-- 幂等：UPDATE 带 parent_id=1 前置条件，重复执行为空操作；授权 WHERE NOT EXISTS。
-- 回滚：db/rollback/V20261219_8__move_account_sync_menu.sql
-- =====================================================================================

UPDATE `sys_menu`
   SET `parent_id` = 2000, `order_num` = 4
 WHERE `menu_id` = 2560 AND `parent_id` = 1;

-- 给持有 2560 但未持有新父目录 2000 的角色补父目录授权（否则该角色侧边栏将看不到此菜单）
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`)
SELECT DISTINCT rm.`role_id`, 2000
  FROM `sys_role_menu` rm
 WHERE rm.`menu_id` = 2560
   AND NOT EXISTS (
       SELECT 1 FROM `sys_role_menu` x
        WHERE x.`role_id` = rm.`role_id` AND x.`menu_id` = 2000
   );

-- 验证
SELECT menu_id, menu_name, parent_id, order_num, path, component, perms
  FROM sys_menu WHERE menu_id = 2560;
SELECT '补授权' AS item, role_id, menu_id FROM sys_role_menu WHERE menu_id = 2000 ORDER BY role_id;
