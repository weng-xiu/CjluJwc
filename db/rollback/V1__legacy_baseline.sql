-- =====================================================================================
-- 回滚：V1 —— legacy baseline（真实结构 + 参考数据）
-- 对应变更：db/migration/V1__legacy_baseline.sql
-- IRREVERSIBLE: V1 建立 191 张业务/框架/Flowable 表并写入框架参考数据；
--               标准回滚无法在保留业务数据的前提下撤销，只能从升级前备份恢复。
-- 本脚本仅清理 Flyway 版本记录，不执行任何 DROP；请勿在未备份的库上执行。
-- 幂等性：是
-- =====================================================================================

DELETE FROM flyway_schema_history WHERE version = '1';

-- 校验：应返回 0 行
SELECT COUNT(*) AS remaining FROM flyway_schema_history WHERE version = '1';
