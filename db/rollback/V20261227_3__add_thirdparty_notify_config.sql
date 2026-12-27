-- =====================================================================================
-- 回滚：V20261227.3 —— 删除第三方消息通道配置项
-- 对应变更：db/migration/V20261227_3__add_thirdparty_notify_config.sql
-- 逆向操作：仅删除本迁移新增的 4 个配置键（不影响 V20261227.2 的 sso.* 免登配置）
-- 幂等性：是
-- 执行后必做：DELETE FROM flyway_schema_history WHERE version = '20261227.3';
-- =====================================================================================
DELETE FROM sys_config WHERE config_key IN (
  'sys.notify.thirdparty.enabled',
  'sso.dingtalk.agentId',
  'sso.wecom.apiBase',
  'sso.dingtalk.apiBase'
);
