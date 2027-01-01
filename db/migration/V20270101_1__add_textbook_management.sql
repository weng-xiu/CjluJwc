-- =====================================================================================
-- V20270101.1 —— F9 教材管理首期轻量范围：教材目录 / 课程教材选用审批 / 班级征订汇总 / 领用发放台账 / 统计看板
-- 背景：doc/教材管理立项评估_20261227.md 建议首期只做教务侧教材选用与领用最小闭环，
--       不涉及学生教材费结算、图书馆编目与库存扣减（库存归属未确认前只做领用登记）。
-- 内容：1) 新建 4 张表：tpm_textbook / tpm_textbook_selection / tpm_textbook_order / tpm_textbook_receive
--       2) 新增菜单目录「教材管理」（3530，挂在 2100 培养过程管理下）与 5 个页面及按钮权限
--       3) 菜单授权：跟随已持有 2100 的角色 + 超管(1) 兜底
-- 影响表：tpm_textbook / tpm_textbook_selection / tpm_textbook_order / tpm_textbook_receive / sys_menu / sys_role_menu
-- 幂等性：是（CREATE TABLE IF NOT EXISTS / INSERT IGNORE 按主键幂等）
-- 回滚：db/rollback/V20270101_1__add_textbook_management.sql
-- =====================================================================================

CREATE TABLE IF NOT EXISTS tpm_textbook (
  textbook_id   BIGINT       NOT NULL AUTO_INCREMENT COMMENT '教材ID',
  textbook_code VARCHAR(64)  NOT NULL                COMMENT '教材编码',
  isbn          VARCHAR(32)  DEFAULT NULL            COMMENT 'ISBN',
  title         VARCHAR(200) NOT NULL                COMMENT '教材名称',
  author        VARCHAR(100) DEFAULT NULL            COMMENT '作者',
  publisher     VARCHAR(150) DEFAULT NULL            COMMENT '出版社',
  edition       VARCHAR(50)  DEFAULT NULL            COMMENT '版次',
  price         DECIMAL(10,2) DEFAULT NULL           COMMENT '单价（仅书目元数据，不做结算）',
  category      VARCHAR(50)  DEFAULT NULL            COMMENT '教材类别（马工程/规划教材/普通教材等）',
  status        CHAR(1)      DEFAULT '0'             COMMENT '状态（0正常 1停用）',
  del_flag      CHAR(1)      DEFAULT '0'             COMMENT '删除标志（0存在 2删除）',
  create_by     VARCHAR(64)  DEFAULT ''              COMMENT '创建者',
  create_time   DATETIME     DEFAULT NULL            COMMENT '创建时间',
  update_by     VARCHAR(64)  DEFAULT ''              COMMENT '更新者',
  update_time   DATETIME     DEFAULT NULL            COMMENT '更新时间',
  remark        VARCHAR(500) DEFAULT NULL            COMMENT '备注',
  PRIMARY KEY (textbook_id),
  KEY idx_textbook_code (textbook_code),
  KEY idx_textbook_title (title),
  KEY idx_textbook_status (status, del_flag)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='教材目录（F9 首期）';

CREATE TABLE IF NOT EXISTS tpm_textbook_selection (
  selection_id       BIGINT       NOT NULL AUTO_INCREMENT COMMENT '选用记录ID',
  semester_id        BIGINT       NOT NULL                COMMENT '学期ID',
  offering_id        BIGINT       DEFAULT NULL            COMMENT '开课计划ID（可选）',
  course_id          BIGINT       NOT NULL                COMMENT '课程ID',
  textbook_id        BIGINT       NOT NULL                COMMENT '教材ID',
  select_type        CHAR(1)      DEFAULT '1'             COMMENT '选用类型（1主选 2备选）',
  status             CHAR(1)      DEFAULT '0'             COMMENT '状态（0草稿 1待院系审核 2待教务处审定 3已生效 4已退回）',
  apply_reason       VARCHAR(500) DEFAULT NULL            COMMENT '选用理由',
  submit_by          VARCHAR(64)  DEFAULT NULL            COMMENT '提交人',
  submit_time        DATETIME     DEFAULT NULL            COMMENT '提交时间',
  dept_audit_by      VARCHAR(64)  DEFAULT NULL            COMMENT '院系审核人',
  dept_audit_time    DATETIME     DEFAULT NULL            COMMENT '院系审核时间',
  dept_audit_remark  VARCHAR(500) DEFAULT NULL            COMMENT '院系审核意见',
  edu_audit_by       VARCHAR(64)  DEFAULT NULL            COMMENT '教务处审定人',
  edu_audit_time     DATETIME     DEFAULT NULL            COMMENT '教务处审定时间',
  edu_audit_remark   VARCHAR(500) DEFAULT NULL            COMMENT '教务处审定意见',
  del_flag           CHAR(1)      DEFAULT '0'             COMMENT '删除标志（0存在 2删除）',
  create_by          VARCHAR(64)  DEFAULT ''              COMMENT '创建者',
  create_time        DATETIME     DEFAULT NULL            COMMENT '创建时间',
  update_by          VARCHAR(64)  DEFAULT ''              COMMENT '更新者',
  update_time        DATETIME     DEFAULT NULL            COMMENT '更新时间',
  remark             VARCHAR(500) DEFAULT NULL            COMMENT '备注',
  PRIMARY KEY (selection_id),
  KEY idx_tbs_semester_status (semester_id, status, del_flag),
  KEY idx_tbs_offering (offering_id),
  KEY idx_tbs_course (course_id),
  KEY idx_tbs_textbook (textbook_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程教材选用与审批（F9 首期）';

CREATE TABLE IF NOT EXISTS tpm_textbook_order (
  order_id      BIGINT       NOT NULL AUTO_INCREMENT COMMENT '征订记录ID',
  semester_id   BIGINT       NOT NULL                COMMENT '学期ID',
  class_id      BIGINT       NOT NULL                COMMENT '班级ID',
  textbook_id   BIGINT       NOT NULL                COMMENT '教材ID',
  student_count INT          DEFAULT '0'             COMMENT '班级学生数',
  order_count   INT          DEFAULT '0'             COMMENT '征订册数',
  status        CHAR(1)      DEFAULT '0'             COMMENT '状态（0待确认 1已确认）',
  del_flag      CHAR(1)      DEFAULT '0'             COMMENT '删除标志（0存在 2删除）',
  create_by     VARCHAR(64)  DEFAULT ''              COMMENT '创建者',
  create_time   DATETIME     DEFAULT NULL            COMMENT '创建时间',
  update_by     VARCHAR(64)  DEFAULT ''              COMMENT '更新者',
  update_time   DATETIME     DEFAULT NULL            COMMENT '更新时间',
  remark        VARCHAR(500) DEFAULT NULL            COMMENT '备注',
  PRIMARY KEY (order_id),
  KEY idx_tbo_semester_status (semester_id, status, del_flag),
  KEY idx_tbo_class (class_id),
  KEY idx_tbo_textbook (textbook_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='班级教材征订汇总（F9 首期）';

CREATE TABLE IF NOT EXISTS tpm_textbook_receive (
  receive_id    BIGINT       NOT NULL AUTO_INCREMENT COMMENT '领用记录ID',
  semester_id   BIGINT       NOT NULL                COMMENT '学期ID',
  receiver_id   BIGINT       DEFAULT NULL            COMMENT '领用人用户ID（可选）',
  receiver_name VARCHAR(64)  NOT NULL                COMMENT '领用人/班级代表姓名',
  receiver_type CHAR(1)      NOT NULL DEFAULT '1'    COMMENT '领用类型（1教师 2学生/班级代表）',
  class_id      BIGINT       DEFAULT NULL            COMMENT '班级ID（学生批量签收时填写）',
  textbook_id   BIGINT       NOT NULL                COMMENT '教材ID',
  quantity      INT          NOT NULL DEFAULT '1'    COMMENT '领用数量',
  receive_time  DATETIME     DEFAULT NULL            COMMENT '领用/发放时间',
  status        CHAR(1)      DEFAULT '0'             COMMENT '状态（0正常 1已撤销）',
  del_flag      CHAR(1)      DEFAULT '0'             COMMENT '删除标志（0存在 2删除）',
  create_by     VARCHAR(64)  DEFAULT ''              COMMENT '创建者',
  create_time   DATETIME     DEFAULT NULL            COMMENT '创建时间',
  update_by     VARCHAR(64)  DEFAULT ''              COMMENT '更新者',
  update_time   DATETIME     DEFAULT NULL            COMMENT '更新时间',
  remark        VARCHAR(500) DEFAULT NULL            COMMENT '备注',
  PRIMARY KEY (receive_id),
  KEY idx_tbr_semester_status (semester_id, status, del_flag),
  KEY idx_tbr_class (class_id),
  KEY idx_tbr_textbook (textbook_id),
  KEY idx_tbr_receiver (receiver_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='教材领用与发放台账（F9 首期）';

INSERT IGNORE INTO `sys_menu`
  (`menu_id`,`menu_name`,`parent_id`,`order_num`,`path`,`component`,`query`,`route_name`,`is_frame`,`is_cache`,`menu_type`,`visible`,`status`,`perms`,`icon`,`create_by`,`create_time`,`update_by`,`update_time`,`remark`)
VALUES
  (3530,'教材管理',2100,10,'textbook',NULL,'','',1,0,'M','0','0','','education','admin',sysdate(),'',NULL,'F9 首期：教材管理目录'),
  (3531,'教材目录',3530,1,'book','tpm/textbook/index','','',1,0,'C','0','0','tpm:textbook:list','list','admin',sysdate(),'',NULL,'F9 首期：教材主数据'),
  (3532,'教材查询',3531,2,'','','','',1,0,'F','0','0','tpm:textbook:query','#','admin',sysdate(),'',NULL,''),
  (3533,'教材新增',3531,3,'','','','',1,0,'F','0','0','tpm:textbook:add','#','admin',sysdate(),'',NULL,''),
  (3534,'教材修改',3531,4,'','','','',1,0,'F','0','0','tpm:textbook:edit','#','admin',sysdate(),'',NULL,''),
  (3535,'教材删除',3531,5,'','','','',1,0,'F','0','0','tpm:textbook:remove','#','admin',sysdate(),'',NULL,''),
  (3536,'教材导出',3531,6,'','','','',1,0,'F','0','0','tpm:textbook:export','#','admin',sysdate(),'',NULL,''),
  (3537,'教材导入',3531,7,'','','','',1,0,'F','0','0','tpm:textbook:import','#','admin',sysdate(),'',NULL,''),
  (3540,'课程教材选用',3530,2,'selection','tpm/textbookSelection/index','','',1,0,'C','0','0','tpm:textbookSelection:list','documentation','admin',sysdate(),'',NULL,'F9 首期：选用与审批留痕'),
  (3541,'选用查询',3540,1,'','','','',1,0,'F','0','0','tpm:textbookSelection:query','#','admin',sysdate(),'',NULL,''),
  (3542,'选用新增',3540,2,'','','','',1,0,'F','0','0','tpm:textbookSelection:add','#','admin',sysdate(),'',NULL,''),
  (3543,'选用修改',3540,3,'','','','',1,0,'F','0','0','tpm:textbookSelection:edit','#','admin',sysdate(),'',NULL,''),
  (3544,'选用删除',3540,4,'','','','',1,0,'F','0','0','tpm:textbookSelection:remove','#','admin',sysdate(),'',NULL,''),
  (3545,'选用提交',3540,5,'','','','',1,0,'F','0','0','tpm:textbookSelection:submit','#','admin',sysdate(),'',NULL,'提交院系审核'),
  (3546,'院系审核',3540,6,'','','','',1,0,'F','0','0','tpm:textbookSelection:deptAudit','#','admin',sysdate(),'',NULL,'院系初审通过/退回'),
  (3547,'教务处审定',3540,7,'','','','',1,0,'F','0','0','tpm:textbookSelection:eduAudit','#','admin',sysdate(),'',NULL,'教务处审定通过/退回'),
  (3548,'选用导出',3540,8,'','','','',1,0,'F','0','0','tpm:textbookSelection:export','#','admin',sysdate(),'',NULL,''),
  (3550,'班级征订汇总',3530,3,'order','tpm/textbookOrder/index','','',1,0,'C','0','0','tpm:textbookOrder:list','form','admin',sysdate(),'',NULL,'F9 首期：按班级/教材征订汇总'),
  (3551,'征订查询',3550,1,'','','','',1,0,'F','0','0','tpm:textbookOrder:query','#','admin',sysdate(),'',NULL,''),
  (3552,'征订新增',3550,2,'','','','',1,0,'F','0','0','tpm:textbookOrder:add','#','admin',sysdate(),'',NULL,''),
  (3553,'征订修改',3550,3,'','','','',1,0,'F','0','0','tpm:textbookOrder:edit','#','admin',sysdate(),'',NULL,''),
  (3554,'征订删除',3550,4,'','','','',1,0,'F','0','0','tpm:textbookOrder:remove','#','admin',sysdate(),'',NULL,''),
  (3555,'征订导出',3550,5,'','','','',1,0,'F','0','0','tpm:textbookOrder:export','#','admin',sysdate(),'',NULL,''),
  (3560,'领用发放台账',3530,4,'receive','tpm/textbookReceive/index','','',1,0,'C','0','0','tpm:textbookReceive:list','peoples','admin',sysdate(),'',NULL,'F9 首期：教师/班级领用登记与撤销'),
  (3561,'领用查询',3560,1,'','','','',1,0,'F','0','0','tpm:textbookReceive:query','#','admin',sysdate(),'',NULL,''),
  (3562,'领用登记',3560,2,'','','','',1,0,'F','0','0','tpm:textbookReceive:add','#','admin',sysdate(),'',NULL,''),
  (3563,'领用修改',3560,3,'','','','',1,0,'F','0','0','tpm:textbookReceive:edit','#','admin',sysdate(),'',NULL,''),
  (3564,'领用删除',3560,4,'','','','',1,0,'F','0','0','tpm:textbookReceive:remove','#','admin',sysdate(),'',NULL,''),
  (3565,'领用撤销',3560,5,'','','','',1,0,'F','0','0','tpm:textbookReceive:revoke','#','admin',sysdate(),'',NULL,'撤销领用登记并留痕'),
  (3566,'领用导出',3560,6,'','','','',1,0,'F','0','0','tpm:textbookReceive:export','#','admin',sysdate(),'',NULL,''),
  (3570,'教材统计看板',3530,5,'stat','tpm/textbookStat/index','','',1,0,'C','0','0','tpm:textbookStat:list','chart','admin',sysdate(),'',NULL,'F9 首期：教材统计与未选用课程清单');

-- 授权：跟随已持有 2100（培养过程管理）的角色
INSERT INTO `sys_role_menu` (`role_id`,`menu_id`)
SELECT rm.role_id, m.menu_id
FROM (SELECT DISTINCT role_id FROM `sys_role_menu` WHERE menu_id = 2100) rm
CROSS JOIN (SELECT 3530 AS menu_id UNION ALL SELECT 3531 UNION ALL SELECT 3532 UNION ALL SELECT 3533
            UNION ALL SELECT 3534 UNION ALL SELECT 3535 UNION ALL SELECT 3536 UNION ALL SELECT 3537
            UNION ALL SELECT 3540 UNION ALL SELECT 3541 UNION ALL SELECT 3542 UNION ALL SELECT 3543
            UNION ALL SELECT 3544 UNION ALL SELECT 3545 UNION ALL SELECT 3546 UNION ALL SELECT 3547
            UNION ALL SELECT 3548 UNION ALL SELECT 3550 UNION ALL SELECT 3551 UNION ALL SELECT 3552
            UNION ALL SELECT 3553 UNION ALL SELECT 3554 UNION ALL SELECT 3555 UNION ALL SELECT 3560
            UNION ALL SELECT 3561 UNION ALL SELECT 3562 UNION ALL SELECT 3563 UNION ALL SELECT 3564
            UNION ALL SELECT 3565 UNION ALL SELECT 3566 UNION ALL SELECT 3570) m
WHERE NOT EXISTS (SELECT 1 FROM `sys_role_menu` x WHERE x.`role_id` = rm.role_id AND x.`menu_id` = m.menu_id);

-- 兜底：超级管理员(1) 始终可用
INSERT INTO `sys_role_menu` (`role_id`,`menu_id`)
SELECT 1, m.menu_id
FROM (SELECT 3530 AS menu_id UNION ALL SELECT 3531 UNION ALL SELECT 3532 UNION ALL SELECT 3533
      UNION ALL SELECT 3534 UNION ALL SELECT 3535 UNION ALL SELECT 3536 UNION ALL SELECT 3537
      UNION ALL SELECT 3540 UNION ALL SELECT 3541 UNION ALL SELECT 3542 UNION ALL SELECT 3543
      UNION ALL SELECT 3544 UNION ALL SELECT 3545 UNION ALL SELECT 3546 UNION ALL SELECT 3547
      UNION ALL SELECT 3548 UNION ALL SELECT 3550 UNION ALL SELECT 3551 UNION ALL SELECT 3552
      UNION ALL SELECT 3553 UNION ALL SELECT 3554 UNION ALL SELECT 3555 UNION ALL SELECT 3560
      UNION ALL SELECT 3561 UNION ALL SELECT 3562 UNION ALL SELECT 3563 UNION ALL SELECT 3564
      UNION ALL SELECT 3565 UNION ALL SELECT 3566 UNION ALL SELECT 3570) m
WHERE NOT EXISTS (SELECT 1 FROM `sys_role_menu` x WHERE x.`role_id` = 1 AND x.`menu_id` = m.menu_id);
