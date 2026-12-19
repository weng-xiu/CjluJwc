-- =====================================================================================
-- V20261219.5 —— 补齐被 baseline 跳过的菜单/按钮授权（预警规则配置、门户调停课审批）
-- 背景：存量库以 FLYWAY_BASELINE_VERSION=20261212_1 打基线，基线号及更早的迁移不会执行，
--       V20261212_1（2352~2357 预警规则配置）、V20261101_1（3500 调停课审批）在存量库中
--       从未落库，导致：
--         1) 「学籍管理 / 预警规则配置」页面无入口（页面 sam/warningRule/index.vue 已实现）；
--         2) 角色管理里选不到 portal:adjustment:approve，除超管/配置名单外无人可审批调停课；
--         3) 2353~2357、3500 这些按钮权限在菜单树中缺失，前端 v-hasPermi 恒为假。
-- 做法：按原迁移内容幂等补回菜单行与角色授权（跟随上级菜单已授权角色 + 超管兜底）。
-- 幂等：INSERT ... WHERE NOT EXISTS，可重复执行。
-- 回滚：db/rollback/V20261219_5__restore_skipped_menu_grants.sql
-- =====================================================================================

-- 1) 预警规则配置页面 + 五个按钮（原 V20261212_1）
INSERT INTO `sys_menu`
  (`menu_id`,`menu_name`,`parent_id`,`order_num`,`path`,`component`,`query`,`route_name`,`is_frame`,`is_cache`,`menu_type`,`visible`,`status`,`perms`,`icon`,`create_by`,`create_time`,`update_by`,`update_time`,`remark`)
SELECT 2352,'预警规则配置',2301,4,'warningRule','sam/warningRule/index','','',1,0,'C','0','0','sam:warningRule:list','rule','admin',sysdate(),'',NULL,'G4：预警规则配置页（自 phase1_upgrade.sql 收敛）'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_id`=2352);

INSERT INTO `sys_menu`
  (`menu_id`,`menu_name`,`parent_id`,`order_num`,`path`,`component`,`query`,`route_name`,`is_frame`,`is_cache`,`menu_type`,`visible`,`status`,`perms`,`icon`,`create_by`,`create_time`,`update_by`,`update_time`,`remark`)
SELECT 2353,'规则查询',2352,1,'','','','',1,0,'F','0','0','sam:warningRule:query','#','admin',sysdate(),'',NULL,''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_id`=2353);
INSERT INTO `sys_menu`
  (`menu_id`,`menu_name`,`parent_id`,`order_num`,`path`,`component`,`query`,`route_name`,`is_frame`,`is_cache`,`menu_type`,`visible`,`status`,`perms`,`icon`,`create_by`,`create_time`,`update_by`,`update_time`,`remark`)
SELECT 2354,'规则新增',2352,2,'','','','',1,0,'F','0','0','sam:warningRule:add','#','admin',sysdate(),'',NULL,''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_id`=2354);
INSERT INTO `sys_menu`
  (`menu_id`,`menu_name`,`parent_id`,`order_num`,`path`,`component`,`query`,`route_name`,`is_frame`,`is_cache`,`menu_type`,`visible`,`status`,`perms`,`icon`,`create_by`,`create_time`,`update_by`,`update_time`,`remark`)
SELECT 2355,'规则修改',2352,3,'','','','',1,0,'F','0','0','sam:warningRule:edit','#','admin',sysdate(),'',NULL,''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_id`=2355);
INSERT INTO `sys_menu`
  (`menu_id`,`menu_name`,`parent_id`,`order_num`,`path`,`component`,`query`,`route_name`,`is_frame`,`is_cache`,`menu_type`,`visible`,`status`,`perms`,`icon`,`create_by`,`create_time`,`update_by`,`update_time`,`remark`)
SELECT 2356,'规则删除',2352,4,'','','','',1,0,'F','0','0','sam:warningRule:remove','#','admin',sysdate(),'',NULL,''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_id`=2356);
INSERT INTO `sys_menu`
  (`menu_id`,`menu_name`,`parent_id`,`order_num`,`path`,`component`,`query`,`route_name`,`is_frame`,`is_cache`,`menu_type`,`visible`,`status`,`perms`,`icon`,`create_by`,`create_time`,`update_by`,`update_time`,`remark`)
SELECT 2357,'规则导出',2352,5,'','','','',1,0,'F','0','0','sam:warningRule:export','#','admin',sysdate(),'',NULL,''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_id`=2357);

INSERT INTO `sys_role_menu` (`role_id`,`menu_id`)
SELECT rm.role_id, m.menu_id
FROM (SELECT DISTINCT role_id FROM `sys_role_menu` WHERE menu_id = 2301) rm
CROSS JOIN (SELECT 2352 AS menu_id UNION ALL SELECT 2353 UNION ALL SELECT 2354
            UNION ALL SELECT 2355 UNION ALL SELECT 2356 UNION ALL SELECT 2357) m
WHERE NOT EXISTS (SELECT 1 FROM `sys_role_menu` x WHERE x.`role_id`=rm.role_id AND x.`menu_id`=m.menu_id);

INSERT INTO `sys_role_menu` (`role_id`,`menu_id`)
SELECT 1, m.menu_id
FROM (SELECT 2352 AS menu_id UNION ALL SELECT 2353 UNION ALL SELECT 2354
      UNION ALL SELECT 2355 UNION ALL SELECT 2356 UNION ALL SELECT 2357) m
WHERE NOT EXISTS (SELECT 1 FROM `sys_role_menu` rm WHERE rm.`role_id`=1 AND rm.`menu_id`=m.menu_id);

-- 2) 门户调停课审批按钮（原 V20261101_1）
INSERT INTO `sys_menu`
  (`menu_id`,`menu_name`,`parent_id`,`order_num`,`path`,`component`,`query`,`route_name`,`is_frame`,`is_cache`,`menu_type`,`visible`,`status`,`perms`,`icon`,`create_by`,`create_time`,`update_by`,`update_time`,`remark`)
SELECT 3500,'调停课审批',2515,3,'','','','',1,0,'F','0','0','portal:adjustment:approve','#','admin',sysdate(),'',NULL,'S-5 门户审批角色化'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_id`=3500);

INSERT INTO `sys_role_menu` (`role_id`,`menu_id`)
SELECT rm.role_id, 3500
FROM (SELECT DISTINCT role_id FROM `sys_role_menu` WHERE menu_id = 2515) rm
WHERE NOT EXISTS (SELECT 1 FROM `sys_role_menu` x WHERE x.`role_id`=rm.role_id AND x.`menu_id`=3500);

INSERT INTO `sys_role_menu` (`role_id`,`menu_id`)
SELECT 1, 3500 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_role_menu` WHERE `role_id`=1 AND `menu_id`=3500);

-- 验证
SELECT menu_id, menu_name, menu_type, perms FROM sys_menu WHERE menu_id IN (2352, 2353, 2354, 2355, 2356, 2357, 3500) ORDER BY menu_id;
