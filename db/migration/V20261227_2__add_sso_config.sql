-- =====================================================================================
-- V20261227.2 —— F8 第三方免登：登记企业微信 / 钉钉 OAuth 免登配置项
-- 背景：F8 第三方生态接入（低优先）落地免登骨架，配置驱动、默认关闭；
--       管理员在「系统管理 → 参数设置」配置 corpId/appKey/secret/回调地址并开启开关后生效。
-- 内容：sys_config 新增 sso.wecom.* / sso.dingtalk.* 配置行（幂等 WHERE NOT EXISTS）
-- 影响表：sys_config（新增配置行）
-- 幂等性：是
-- 回滚：db/rollback/V20261227_2__add_sso_config.sql
-- =====================================================================================

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '企业微信免登开关', 'sso.wecom.enabled', 'false', 'Y', 'system', sysdate(),
       'true 时门户登录页展示企业微信免登入口（需同时配置 corpId/secret/redirectUri）'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'sso.wecom.enabled');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '企业微信 corpId', 'sso.wecom.corpId', '', 'Y', 'system', sysdate(), '企业微信应用的企业ID'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'sso.wecom.corpId');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '企业微信 agentId', 'sso.wecom.agentId', '', 'Y', 'system', sysdate(), '企业微信自建应用 AgentId'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'sso.wecom.agentId');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '企业微信 secret', 'sso.wecom.secret', '', 'Y', 'system', sysdate(), '企业微信自建应用 Secret（请妥善保管）'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'sso.wecom.secret');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '企业微信回调地址', 'sso.wecom.redirectUri', '', 'Y', 'system', sysdate(),
       '门户 SSO 回调完整地址，如 https://portal.example.com/sso/callback'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'sso.wecom.redirectUri');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '钉钉免登开关', 'sso.dingtalk.enabled', 'false', 'Y', 'system', sysdate(),
       'true 时门户登录页展示钉钉免登入口（需同时配置 appKey/appSecret/redirectUri）'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'sso.dingtalk.enabled');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '钉钉 appKey', 'sso.dingtalk.appKey', '', 'Y', 'system', sysdate(), '钉钉开放平台应用 Client ID'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'sso.dingtalk.appKey');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '钉钉 appSecret', 'sso.dingtalk.appSecret', '', 'Y', 'system', sysdate(), '钉钉开放平台应用 Client Secret（请妥善保管）'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'sso.dingtalk.appSecret');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '钉钉回调地址', 'sso.dingtalk.redirectUri', '', 'Y', 'system', sysdate(),
       '门户 SSO 回调完整地址，如 https://portal.example.com/sso/callback'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'sso.dingtalk.redirectUri');

-- 验证
SELECT config_id, config_name, config_key, config_value FROM sys_config WHERE config_key LIKE 'sso.%' ORDER BY config_id;
