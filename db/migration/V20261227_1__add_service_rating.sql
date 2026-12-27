-- =====================================================================================
-- V20261227.1 —— F6 服务大厅好差评：新增服务评价表 sys_service_rating
-- 背景：N3 一站式服务大厅看板已有在办时效与超时催办，F6 可选增强补齐「好差评回收」。
--       门户「我的待办」办结后可对本次服务评价（1~5 分），管理端看板汇总平均分与好评率。
-- 内容：1) 建 sys_service_rating 表（幂等 CREATE TABLE IF NOT EXISTS）
--       2) 同一待办同一评价人只能评价一次（唯一键 uk_service_rating_todo_rater）
-- 影响表：sys_service_rating（新建）
-- 幂等性：是（IF NOT EXISTS）
-- 回滚：db/rollback/V20261227_1__add_service_rating.sql
-- =====================================================================================

CREATE TABLE IF NOT EXISTS sys_service_rating (
  rating_id      BIGINT       NOT NULL AUTO_INCREMENT COMMENT '评价ID',
  todo_id        BIGINT       NOT NULL                COMMENT '关联待办ID（sys_todo.todo_id）',
  business_type  VARCHAR(64)  DEFAULT NULL            COMMENT '服务事项编码（sys_todo.business_type）',
  business_id    BIGINT       DEFAULT NULL            COMMENT '关联业务ID（sys_todo.business_id）',
  receiver_id    BIGINT       DEFAULT NULL            COMMENT '被评价办理人用户ID（sys_todo.receiver_id）',
  rater_id       BIGINT       NOT NULL                COMMENT '评价人用户ID',
  score          TINYINT      NOT NULL                COMMENT '评分（1~5，5为非常满意）',
  content        VARCHAR(500) DEFAULT NULL            COMMENT '评价内容',
  del_flag       CHAR(1)      DEFAULT '0'             COMMENT '删除标志（0存在 2删除）',
  create_by      VARCHAR(64)  DEFAULT ''              COMMENT '创建者',
  create_time    DATETIME     DEFAULT NULL            COMMENT '创建时间',
  update_by      VARCHAR(64)  DEFAULT ''              COMMENT '更新者',
  update_time    DATETIME     DEFAULT NULL            COMMENT '更新时间',
  remark         VARCHAR(500) DEFAULT NULL            COMMENT '备注',
  PRIMARY KEY (rating_id),
  UNIQUE KEY uk_service_rating_todo_rater (todo_id, rater_id),
  KEY idx_service_rating_business (business_type),
  KEY idx_service_rating_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='服务大厅好差评记录（F6）';

-- 验证
SELECT rating_id, todo_id, business_type, receiver_id, rater_id, score, create_time
FROM sys_service_rating ORDER BY rating_id DESC;
