SET NAMES utf8mb4;
-- ============================================================================
-- Q1 第十七批 · 门户移动端审批基线 fixture（seed-portal-approval.sql）
-- 幂等：先按 97xx 段 DELETE 再 INSERT，可重复执行。
-- 目标：为「门户移动端审批 E2E」构造可跑的前置——一条【待审】调停课申请
--       （approve_status='0'），审批人(admin) 登录门户 → pendingList 可见 → approve 通过。
-- 链路：走 /portal/adjustment（approve_status 列驱动，不依赖 Flowable）。
--       adjust_type='2'(停课) 且 new_* 全为 NULL ⇒ TpmScheduleAdjustmentServiceImpl.approve
--       的 needUpdateSchedule=false，审批仅翻转 approve_status，不联动回写排课表，
--       因此无需依赖 tpm_schedule 存在，链路最简且可稳定重复。
-- ID 段：9751 调停课申请（9700+ 新段）。
-- ============================================================================

-- ---------- 清理 97xx 段残留 ----------
DELETE FROM tpm_schedule_adjustment WHERE adjust_id = 9751;

-- ---------- 待审调停课申请（停课，无时段变更；申请人 weng；审批人 admin）----------
INSERT INTO tpm_schedule_adjustment
(adjust_id, schedule_id, adjust_type, original_date, new_date, new_classroom_id,
 new_week_day, new_start_period, new_end_period, reason, applicant,
 approve_status, approve_by, approve_time, approve_comment, status, del_flag, create_by, create_time)
VALUES
(9751, 9741, '2', DATE_ADD(CURDATE(), INTERVAL 7 DAY), NULL, NULL,
 NULL, NULL, NULL, 'E2E自动测试·教师公请假停课', 'weng',
 '0', NULL, NULL, NULL, '0', '0', 'weng', NOW());

-- ---------- 校验（期望: pending_adjust=1）----------
SELECT 'pending_adjust' AS metric, COUNT(*) AS c
FROM tpm_schedule_adjustment
WHERE adjust_id = 9751 AND approve_status = '0' AND del_flag = '0';
