SET NAMES utf8mb4;
-- ============================================================================
-- Q1 第十七批 · 成绩录入/审核闭环基线 fixture（seed-grade.sql）
-- 幂等：先按 97xx 段 DELETE 再 INSERT，可重复执行。
-- 目标：为「成绩 E2E」构造可跑的前置——教师 weng(teacher_id=100) 名下学生 101
--       在课程 9301 的一条【草稿】成绩（submit_status='0' 未提交、is_reviewed='0' 未审核），
--       E2E 链路：教师提交(0→1) → 审核通过(is_reviewed 0→1)。
-- ID 段：9731 成绩记录（9700+ 新段，与 seed-selection.sql 的 9711/9712/9721-9723 同段）。
-- 前置：student 101 已选 9721(course 9301) —— 由 seed-selection.sql 提供开课；
--       成绩记录本身不依赖选课表，但语义上与选课闭环配套。
-- ============================================================================

-- ---------- 清理 97xx 段成绩残留 ----------
DELETE FROM aem_grade_record WHERE grade_id = 9731;

-- ---------- 草稿成绩记录（未提交/未审核，作为 E2E 提交→审核链路的起点）----------
-- phase7 基线已占用 101/9301/1/0（正考）；本条使用补考类型，避免 uk_grade_scset 冲突。
INSERT INTO aem_grade_record
(grade_id, student_id, course_id, semester_id, exam_type, regular_score, exam_score, total_score,
 grade_point, grade_level, is_pass, is_reviewed, status, submit_status, submit_by, submit_time, create_by, create_time)
VALUES
(9731, 101, 9301, 1, '1', 85.00, 88.00, 87.00, 3.7, 'B', '1', '0', '0', '0', NULL, NULL, 'weng', NOW());

-- ---------- 校验（期望: draft_grade=1）----------
SELECT 'draft_grade' AS metric, COUNT(*) AS c
FROM aem_grade_record
WHERE grade_id = 9731 AND submit_status = '0' AND is_reviewed = '0';
