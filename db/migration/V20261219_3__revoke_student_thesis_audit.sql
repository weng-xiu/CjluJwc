-- =====================================================================================
-- V20261219.3 —— 回收学生角色的「论文指导审核」权限
-- 背景：sys_role_menu 中 role_key='student' 被授予 portal:thesis:audit（menu 3142），
--       导致学生门户侧边栏出现「教师服务 / 毕业论文指导」入口，且该权限是
--       /portal/thesis/advisorList|audit|check|archive 四个教师端接口的前置权限。
--       接口侧另有「指导教师本人或教务管理员」归属校验兜底，但前端展示与权限语义错误，
--       按最小权限原则回收。
-- 幂等：DELETE 按角色键 + 权限标识精确匹配，可重复执行。
-- 回滚：db/rollback/V20261219_3__revoke_student_thesis_audit.sql
-- =====================================================================================
DELETE rm FROM `sys_role_menu` rm
  JOIN `sys_role` r ON r.`role_id` = rm.`role_id`
  JOIN `sys_menu` m ON m.`menu_id` = rm.`menu_id`
 WHERE r.`role_key` = 'student'
   AND m.`perms` = 'portal:thesis:audit';
