-- =====================================================================================
-- V20261227.3 —— F8 第三方消息通道：登记企业微信 / 钉钉待办与预警推送配置项
-- 背景：在 F8 免登骨架（V20261227.2）基础上补齐「消息触达」开关与 API 基址；
--       默认关闭，开启后由 SysNotifyServiceImpl 在站内信之外按用户账号推送文本消息。
-- 内容：sys_config 新增 sys.notify.thirdparty.enabled / sso.dingtalk.agentId /
--       sso.wecom.apiBase / sso.dingtalk.apiBase（幂等 WHERE NOT EXISTS）
-- 影响表：sys_config（新增配置行）
-- 幂等性：是
-- 回滚：db/rollback/V20261227_3__add_thirdparty_notify_config.sql
-- =====================================================================================

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '第三方消息通道开关', 'sys.notify.thirdparty.enabled', 'false', 'Y', 'system', sysdate(),
       'true 时通知服务在站内信之外，按收件人账号向已启用的企业微信/钉钉推送待办与预警消息'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'sys.notify.thirdparty.enabled');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '钉钉 agentId', 'sso.dingtalk.agentId', '', 'Y', 'system', sysdate(), '钉钉开放平台应用 AgentId（消息推送使用）'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'sso.dingtalk.agentId');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '企业微信 API 基址', 'sso.wecom.apiBase', '', 'Y', 'system', sysdate(),
       '留空默认 https://qyapi.weixin.qq.com；测试/代理环境可覆盖'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'sso.wecom.apiBase');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '钉钉 API 基址', 'sso.dingtalk.apiBase', '', 'Y', 'system', sysdate(),
       '留空默认 https://oapi.dingtalk.com；测试/代理环境可覆盖'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'sso.dingtalk.apiBase');

-- 验证
SELECT config_id, config_name, config_key, config_value FROM sys_config
WHERE config_key IN ('sys.notify.thirdparty.enabled', 'sso.dingtalk.agentId', 'sso.wecom.apiBase', 'sso.dingtalk.apiBase')
ORDER BY config_id;
