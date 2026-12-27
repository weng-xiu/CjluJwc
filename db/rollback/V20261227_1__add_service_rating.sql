-- =====================================================================================
-- 回滚：V20261227.1 —— 删除服务大厅好差评表 sys_service_rating
-- 对应变更：db/migration/V20261227_1__add_service_rating.sql
-- 逆向操作：DROP TABLE IF EXISTS（幂等）
-- 影响表：sys_service_rating（整表删除；评价记录不可恢复，导出留档后再回滚）
-- 幂等性：是
-- 执行后必做：DELETE FROM flyway_schema_history WHERE version = '20261227.1';
-- =====================================================================================
DROP TABLE IF EXISTS sys_service_rating;
