SET NAMES utf8mb4;
-- ============================================================================
-- Q1 第十七批 · 选课闭环基线 fixture（seed-selection.sql）
-- 幂等：先按 97xx 段 DELETE 再 INSERT，可重复执行。
-- 目标：为「选课 E2E」构造真正可跑的前置——一个处于开放(进行中)状态的选课轮次、
--       一条规则、教师 weng(100) 名下 3 门已确认开课（容量充足，供 validate→enroll→result）。
-- ID 段：9711 round / 9712 rule / 9721-9723 offering（9700+ 新段，避开既有 93xx/94xx/96xx）。
-- ============================================================================

-- ---------- 清理 97xx 段残留（先删子表再删父表）----------
DELETE FROM tpm_selection_enrollment WHERE round_id = 9711;
DELETE FROM tpm_selection_rule       WHERE round_id = 9711;
DELETE FROM tpm_course_offering      WHERE offering_id BETWEEN 9721 AND 9723;
DELETE FROM tpm_selection_round      WHERE round_id = 9711;

-- ---------- 1. 开放选课轮次（round_status=1 进行中；时间窗覆盖当前，保证 E2E 可报名）----------
INSERT INTO tpm_selection_round
(round_id, semester_id, round_name, round_order, start_time, end_time, max_courses_per_student, round_status, status, del_flag, create_by, create_time)
VALUES
(9711, 1, 'E2E自动选课轮次(9711)', 1, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 30 DAY), 8, '1', '0', '0', 'admin', NOW());

-- ---------- 2. 选课规则（人数上限）----------
INSERT INTO tpm_selection_rule
(rule_id, round_id, rule_name, rule_type, restrict_target, restrict_value, priority, status, del_flag, create_by, create_time)
VALUES
(9712, 9711, '容量上限规则(9712)', '人数上限', 'max_students', '60', 0, '0', '0', 'admin', NOW());

-- ---------- 3. 已确认开课（teacher_id=100 weng；offering_status=1 已确认；容量充足）----------
INSERT INTO tpm_course_offering
(offering_id, semester_id, course_id, teacher_id, campus_id, class_count, max_students, offering_status, status, del_flag, create_by, create_time)
VALUES
(9721, 1, 9301, 100, 1, 2, 60, '1', '0', '0', 'admin', NOW()),
(9722, 1, 9302, 100, 1, 2, 60, '1', '0', '0', 'admin', NOW()),
(9723, 1, 9303, 100, 1, 1, 80, '1', '0', '0', 'admin', NOW());

-- ---------- 校验（期望: round_open=1, rule=1, offering=3）----------
SELECT 'round_open' AS metric, COUNT(*) AS c FROM tpm_selection_round    WHERE round_id = 9711 AND round_status = '1' AND del_flag = '0'
UNION ALL SELECT 'rule',     COUNT(*) FROM tpm_selection_rule   WHERE round_id = 9711 AND del_flag = '0'
UNION ALL SELECT 'offering', COUNT(*) FROM tpm_course_offering  WHERE offering_id IN (9721, 9722, 9723) AND del_flag = '0';
