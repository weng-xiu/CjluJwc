SET NAMES utf8mb4;
-- ============================================================================
-- Q1 第十七批 · 门户审批链路复位（reset-portal-approval.sql）
-- 清除 E2E 运行期间对调停课申请基线行的审批改动（approve_status 0→1）。
-- 基线待审申请（9751）不在此删除——由 seed-portal-approval.sql 以 DELETE+INSERT 重建；
-- 本脚本作为 reset-all 编排中的显式清场步骤。
-- 可独立执行，也被 reset-all.sql 编排调用。
-- ============================================================================
DELETE FROM tpm_schedule_adjustment WHERE adjust_id = 9751;
