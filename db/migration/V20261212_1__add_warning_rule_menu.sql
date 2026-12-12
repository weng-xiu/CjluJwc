-- =====================================================================================
-- 版本：V20261212.1
-- 标题：G4 预警规则配置菜单并入 Flyway 单轨（2352-2357）
-- 背景：预警规则配置页与其按钮权限此前只存在于 sql/phase1_upgrade.sql（手工脚本），
--       新环境走 Flyway 时缺这两段，页面无入口。本迁移把该段收敛为唯一来源，
--       存量环境执行后与手工脚本结果一致（幂等）。
-- 内容：1) 2352 C 型页面「预警规则配置」（parent=2301 学籍管理）
--       2) 2353~2357 五个 F 型按钮（sam:warningRule:*）
--       3) 菜单授权：跟随已持有 2301 的角色 + 超管(1) 兜底
-- 影响表：sys_menu、sys_role_menu
-- 幂等性：是（WHERE NOT EXISTS）
-- 回滚：db/rollback/V20261212_1__add_warning_rule_menu.sql
-- =====================================================================================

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

-- 授权：跟随已持有 2301（学籍管理）的角色
INSERT INTO `sys_role_menu` (`role_id`,`menu_id`)
SELECT rm.role_id, m.menu_id
FROM (SELECT DISTINCT role_id FROM `sys_role_menu` WHERE menu_id = 2301) rm
CROSS JOIN (SELECT 2352 AS menu_id UNION ALL SELECT 2353 UNION ALL SELECT 2354
            UNION ALL SELECT 2355 UNION ALL SELECT 2356 UNION ALL SELECT 2357) m
WHERE NOT EXISTS (SELECT 1 FROM `sys_role_menu` x WHERE x.`role_id`=rm.role_id AND x.`menu_id`=m.menu_id);

-- 兜底：超级管理员(1) 始终可用
INSERT INTO `sys_role_menu` (`role_id`,`menu_id`)
SELECT 1, m.menu_id
FROM (SELECT 2352 AS menu_id UNION ALL SELECT 2353 UNION ALL SELECT 2354
      UNION ALL SELECT 2355 UNION ALL SELECT 2356 UNION ALL SELECT 2357) m
WHERE NOT EXISTS (SELECT 1 FROM `sys_role_menu` x WHERE x.`role_id`=1 AND x.`menu_id`=m.menu_id);
