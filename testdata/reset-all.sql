SET NAMES utf8mb4;
-- ============================================================================
-- Q1 第十七批 · 全量复位并重建基线（reset-all.sql）
-- 编排：先清场（reset/*）→ 再重建基线（seed-*）→ 尾部聚合校验。
-- 依赖 mysql 客户端 SOURCE 指令，路径相对【仓库根目录】。
-- 推荐通过 apply.ps1 调用（其会 cd 到仓库根并以 utf8mb4 执行）：
--   powershell -File testdata/apply.ps1
-- 直接执行（须在仓库根）：
--   mysql -u root -p --default-character-set=utf8mb4 -D <db> -e "source testdata/reset-all.sql"
-- 幂等：reset 段与 seed 段均为 DELETE(+INSERT)，连跑多次结果一致。
-- ============================================================================

-- ---------- 0. Schema 漂移幂等自愈（补实体已升级、DDL 未跟上的列）----------
SOURCE testdata/fix-drift.sql;

-- ---------- 1. 清场（去除 E2E 运行期增量）----------
SOURCE testdata/reset/reset-selection.sql;
SOURCE testdata/reset/reset-grade.sql;
SOURCE testdata/reset/reset-portal-approval.sql;

-- ---------- 2. 重建基线 ----------
SOURCE testdata/seed-selection.sql;
SOURCE testdata/seed-grade.sql;
SOURCE testdata/seed-portal-approval.sql;

-- ---------- 3. 聚合校验（期望：round_open=1 / rule=1 / offering=3 / draft_grade=1 / pending_adjust=1）----------
SELECT 'round_open'     AS metric, COUNT(*) AS c FROM tpm_selection_round      WHERE round_id = 9711 AND round_status = '1' AND del_flag = '0'
UNION ALL SELECT 'rule',          COUNT(*) FROM tpm_selection_rule        WHERE round_id = 9711 AND del_flag = '0'
UNION ALL SELECT 'offering',      COUNT(*) FROM tpm_course_offering       WHERE offering_id IN (9721,9722,9723) AND del_flag = '0'
UNION ALL SELECT 'draft_grade',   COUNT(*) FROM aem_grade_record          WHERE grade_id = 9731 AND submit_status = '0' AND is_reviewed = '0'
UNION ALL SELECT 'pending_adjust',COUNT(*) FROM tpm_schedule_adjustment   WHERE adjust_id = 9751 AND approve_status = '0' AND del_flag = '0';
