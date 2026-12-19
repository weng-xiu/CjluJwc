-- =====================================================================================
-- V20261219.4 —— 恢复「学生数字档案」菜单（页面/接口/按钮权限均已具备，仅缺菜单行）
-- 背景：V1 基线中 3260（学生数字档案页面）+ 3261（档案查询按钮）存在，但由 db/ci 历史快照
--       初始化的库缺少这两行，导致：
--         1) 已实现的前端页面 yu-ui/src/views/sam/studentProfile/index.vue 无入口，用户点不到；
--         2) 3262~3268（档案导出、干预增删改查导入）成为孤儿按钮，parent_id=3260 不存在；
--         3) sam:studentProfile:query 未挂到任何菜单，普通角色无法访问
--            /sam/studentProfile/{studentId}（仅超管因内置放行可见）。
-- 做法：按 V1 基线原文补回 3260/3261，并跟随「学籍管理(2301)」已授权角色下发；超管兜底。
-- 幂等：INSERT ... WHERE NOT EXISTS，可重复执行。
-- 回滚：db/rollback/V20261219_4__restore_student_profile_menu.sql
-- =====================================================================================
INSERT INTO `sys_menu`
  (`menu_id`,`menu_name`,`parent_id`,`order_num`,`path`,`component`,`query`,`route_name`,`is_frame`,`is_cache`,`menu_type`,`visible`,`status`,`perms`,`icon`,`create_by`,`create_time`,`update_by`,`update_time`,`remark`)
SELECT 3260,'学生数字档案',2301,6,'studentProfile','sam/studentProfile/index','','',1,0,'C','0','0','sam:studentProfile:list','user','admin',sysdate(),'',NULL,'N6 学生全息数字档案只读画像'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_id`=3260);

INSERT INTO `sys_menu`
  (`menu_id`,`menu_name`,`parent_id`,`order_num`,`path`,`component`,`query`,`route_name`,`is_frame`,`is_cache`,`menu_type`,`visible`,`status`,`perms`,`icon`,`create_by`,`create_time`,`update_by`,`update_time`,`remark`)
SELECT 3261,'档案查询',3260,1,'','','','',1,0,'F','0','0','sam:studentProfile:query','#','admin',sysdate(),'',NULL,'按学生聚合各模块数据'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_id`=3261);

-- 授权：跟随已持有学籍管理目录(2301)的角色
INSERT INTO `sys_role_menu` (`role_id`,`menu_id`)
SELECT rm.role_id, m.menu_id
FROM (SELECT DISTINCT role_id FROM `sys_role_menu` WHERE menu_id = 2301) rm
CROSS JOIN (SELECT 3260 AS menu_id UNION ALL SELECT 3261) m
WHERE NOT EXISTS (SELECT 1 FROM `sys_role_menu` x WHERE x.`role_id`=rm.role_id AND x.`menu_id`=m.menu_id);

-- 兜底：超级管理员(1) 始终可用
INSERT INTO `sys_role_menu` (`role_id`,`menu_id`)
SELECT 1, m.menu_id
FROM (SELECT 3260 AS menu_id UNION ALL SELECT 3261) m
WHERE NOT EXISTS (SELECT 1 FROM `sys_role_menu` rm WHERE rm.`role_id`=1 AND rm.`menu_id`=m.menu_id);

-- 验证
SELECT menu_id, menu_name, parent_id, menu_type, perms FROM sys_menu WHERE menu_id IN (3260, 3261) ORDER BY menu_id;
