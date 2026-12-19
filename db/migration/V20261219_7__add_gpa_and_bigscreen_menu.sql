-- =====================================================================================
-- V20261219.7 —— 为三个「代码与接口齐备但无菜单入口」的页面补入口
-- 背景：aem/gpaConfig（GPA 算法配置）、bigscreen（教务指挥大屏）在前端与后端均已完成，
--       但 sys_menu 中无对应菜单行，用户无法从侧边栏进入；
--       system/accountSync 属重复实现，已由 2560「账号同步管理」(system/user/AccountSync) 承载，
--       本迁移不新增第二入口，避免侧边栏出现两个同名项。
-- 内容：
--   1) 3510 顶级目录「数据大屏」+ 3511「教务指挥大屏」(bigscreen/index，登录即可查看)
--   2) 3520「GPA算法配置」(aem/gpaConfig/index，挂在 2205 成绩管理下) + 3521~3525 五个按钮
--   3) 授权：GPA 相关按 2205 已授权角色跟随；新增目录与超管(1) 兜底，其余角色可在角色管理页按需勾选
-- 幂等：INSERT ... WHERE NOT EXISTS，可重复执行。
-- 回滚：db/rollback/V20261219_7__add_gpa_and_bigscreen_menu.sql
-- =====================================================================================

-- 1) 数据大屏目录 + 教务指挥大屏
INSERT INTO `sys_menu`
  (`menu_id`,`menu_name`,`parent_id`,`order_num`,`path`,`component`,`query`,`route_name`,`is_frame`,`is_cache`,`menu_type`,`visible`,`status`,`perms`,`icon`,`create_by`,`create_time`,`update_by`,`update_time`,`remark`)
SELECT 3510,'数据大屏',0,10,'screen','','','',1,0,'M','0','0','','dashboard','admin',sysdate(),'',NULL,'V6：教务指挥大屏目录'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_id`=3510);

INSERT INTO `sys_menu`
  (`menu_id`,`menu_name`,`parent_id`,`order_num`,`path`,`component`,`query`,`route_name`,`is_frame`,`is_cache`,`menu_type`,`visible`,`status`,`perms`,`icon`,`create_by`,`create_time`,`update_by`,`update_time`,`remark`)
SELECT 3511,'教务指挥大屏',3510,1,'bigscreen','bigscreen/index','','',1,0,'C','0','0','','fullscreen','admin',sysdate(),'',NULL,'1920×1080 自适应缩放；?snapshot=1 为打印级静态快照；数据源 /system/dashboard/overview（登录即可）'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_id`=3511);

INSERT INTO `sys_role_menu` (`role_id`,`menu_id`)
SELECT 1, m.menu_id
FROM (SELECT 3510 AS menu_id UNION ALL SELECT 3511) m
WHERE NOT EXISTS (SELECT 1 FROM `sys_role_menu` rm WHERE rm.`role_id`=1 AND rm.`menu_id`=m.menu_id);

-- 2) GPA 算法配置（挂在 2205 成绩管理下）
INSERT INTO `sys_menu`
  (`menu_id`,`menu_name`,`parent_id`,`order_num`,`path`,`component`,`query`,`route_name`,`is_frame`,`is_cache`,`menu_type`,`visible`,`status`,`perms`,`icon`,`create_by`,`create_time`,`update_by`,`update_time`,`remark`)
SELECT 3520,'GPA算法配置',2205,9,'gpaConfig','aem/gpaConfig/index','','',1,0,'C','0','0','aem:gpaConfig:list','education','admin',sysdate(),'',NULL,'GPA 算法、等级映射与重算入口'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_id`=3520);

INSERT INTO `sys_menu`
  (`menu_id`,`menu_name`,`parent_id`,`order_num`,`path`,`component`,`query`,`route_name`,`is_frame`,`is_cache`,`menu_type`,`visible`,`status`,`perms`,`icon`,`create_by`,`create_time`,`update_by`,`update_time`,`remark`)
SELECT 3521,'算法查询',3520,1,'','','','',1,0,'F','0','0','aem:gpaConfig:query','#','admin',sysdate(),'',NULL,''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_id`=3521);
INSERT INTO `sys_menu`
  (`menu_id`,`menu_name`,`parent_id`,`order_num`,`path`,`component`,`query`,`route_name`,`is_frame`,`is_cache`,`menu_type`,`visible`,`status`,`perms`,`icon`,`create_by`,`create_time`,`update_by`,`update_time`,`remark`)
SELECT 3522,'算法新增',3520,2,'','','','',1,0,'F','0','0','aem:gpaConfig:add','#','admin',sysdate(),'',NULL,''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_id`=3522);
INSERT INTO `sys_menu`
  (`menu_id`,`menu_name`,`parent_id`,`order_num`,`path`,`component`,`query`,`route_name`,`is_frame`,`is_cache`,`menu_type`,`visible`,`status`,`perms`,`icon`,`create_by`,`create_time`,`update_by`,`update_time`,`remark`)
SELECT 3523,'算法修改',3520,3,'','','','',1,0,'F','0','0','aem:gpaConfig:edit','#','admin',sysdate(),'',NULL,''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_id`=3523);
INSERT INTO `sys_menu`
  (`menu_id`,`menu_name`,`parent_id`,`order_num`,`path`,`component`,`query`,`route_name`,`is_frame`,`is_cache`,`menu_type`,`visible`,`status`,`perms`,`icon`,`create_by`,`create_time`,`update_by`,`update_time`,`remark`)
SELECT 3524,'算法删除',3520,4,'','','','',1,0,'F','0','0','aem:gpaConfig:remove','#','admin',sysdate(),'',NULL,''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_id`=3524);
INSERT INTO `sys_menu`
  (`menu_id`,`menu_name`,`parent_id`,`order_num`,`path`,`component`,`query`,`route_name`,`is_frame`,`is_cache`,`menu_type`,`visible`,`status`,`perms`,`icon`,`create_by`,`create_time`,`update_by`,`update_time`,`remark`)
SELECT 3525,'算法导出',3520,5,'','','','',1,0,'F','0','0','aem:gpaConfig:export','#','admin',sysdate(),'',NULL,''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_id`=3525);

-- 授权：跟随已持有成绩管理(2205)的角色
INSERT INTO `sys_role_menu` (`role_id`,`menu_id`)
SELECT rm.role_id, m.menu_id
FROM (SELECT DISTINCT role_id FROM `sys_role_menu` WHERE menu_id = 2205) rm
CROSS JOIN (SELECT 3520 AS menu_id UNION ALL SELECT 3521 UNION ALL SELECT 3522
            UNION ALL SELECT 3523 UNION ALL SELECT 3524 UNION ALL SELECT 3525) m
WHERE NOT EXISTS (SELECT 1 FROM `sys_role_menu` x WHERE x.`role_id`=rm.role_id AND x.`menu_id`=m.menu_id);

-- 兜底：超级管理员(1) 始终可用
INSERT INTO `sys_role_menu` (`role_id`,`menu_id`)
SELECT 1, m.menu_id
FROM (SELECT 3520 AS menu_id UNION ALL SELECT 3521 UNION ALL SELECT 3522
      UNION ALL SELECT 3523 UNION ALL SELECT 3524 UNION ALL SELECT 3525) m
WHERE NOT EXISTS (SELECT 1 FROM `sys_role_menu` rm WHERE rm.`role_id`=1 AND rm.`menu_id`=m.menu_id);

-- 验证
SELECT menu_id, menu_name, parent_id, menu_type, perms FROM sys_menu
 WHERE menu_id IN (3510, 3511) OR menu_id BETWEEN 3520 AND 3525 ORDER BY menu_id;
