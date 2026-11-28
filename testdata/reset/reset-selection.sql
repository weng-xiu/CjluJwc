SET NAMES utf8mb4;
-- ============================================================================
-- Q1 第十七批 · 选课链路复位（reset-selection.sql）
-- 清除 E2E 运行期间产生的选课记录残留（学生报名新生成的 enroll 行）。
-- 基线数据（round/rule/offering）不在此删除——由 seed-selection.sql 以
-- DELETE+INSERT 方式重建；本脚本只负责清掉 seed 未覆盖的“运行期增量”。
-- 可独立执行，也被 reset-all.sql 编排调用。
-- ============================================================================
DELETE FROM tpm_selection_enrollment WHERE round_id = 9711;
