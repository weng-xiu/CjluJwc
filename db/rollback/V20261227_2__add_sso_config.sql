-- =====================================================================================
-- 回滚：V20261227.2 —— 删除企业微信 / 钉钉免登配置项
-- 对应变更：db/migration/V20261227_2__add_sso_config.sql
-- 逆向操作：DELETE sys_config 中 sso.* 配置行（幂等）
-- 影响表：sys_config（仅删除免登配置，已保存的第三方凭据随之移除）
-- 幂等性：是
-- 执行后必做：DELETE FROM flyway_schema_history WHERE version = '20261227.2';
-- =====================================================================================
DELETE FROM sys_config WHERE config_key LIKE 'sso.%';
