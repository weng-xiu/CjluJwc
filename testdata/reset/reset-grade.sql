SET NAMES utf8mb4;
-- ============================================================================
-- Q1 第十七批 · 成绩链路复位（reset-grade.sql）
-- 清除 E2E 运行期间对成绩基线行的改动残留（提交状态 submit_status、审核标志 is_reviewed）。
-- 基线成绩行（9731 草稿）不在此删除——由 seed-grade.sql 以 DELETE+INSERT 重建；
-- 本脚本仅作为 reset-all 编排中的显式清场步骤，语义上与 seed 的清理段一致。
-- 可独立执行，也被 reset-all.sql 编排调用。
-- ============================================================================
DELETE FROM aem_grade_record WHERE grade_id = 9731;
