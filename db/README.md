# 数据库版本管理规范（V4.0 §7.3 / K1）

本目录是 `yu-cjlujwc` 库的**版本化管理入口**。引入 Flyway 前，全部结构变更以
`sql/` 下 80 个手工脚本 + `phase*.sql` 增量脚本的「口头顺序」执行，存在三个问题：

1. 顺序只存在于文档与老同事记忆里，新环境重建一次就要踩一次坑；
2. 无执行记录，无法回答「这台库到底升到了第几 phase」；
3. 无回滚物，出问题只能反向手工补数据。

现在的约定：**历史脚本基线化收编，新增变更一律走 `db/migration/`。**

## 单轨声明（A-8 收口）

* **唯一迁移轨**：`db/migration/`（新增变更）+ `db/rollback/`（配对回滚），由 Flyway 执行；
  运行库结构与代码的一致性只由 Flyway 保证（`FLYWAY_ENABLED` 默认 `true`，存量库用
  `FLYWAY_BASELINE_VERSION` 打基线，不执行历史 DDL）。
* **`db/legacy/` 仅为溯源物**：它是 V1 基线（`V1__legacy_baseline.sql`）的生成依据，也是
  `sql/` 只读冻结的校验依据（`bin/db-manifest-check.ps1` 第 7 项）。**不得用于任何环境的
  重建或部署**；`bin/db-baseline.ps1`、`bin/db-flyway-baseline.ps1` 同理，只在需要重新
  生成 V1 基线时使用。
* CI 不再重放 `sql/` 历史脚本，改用 `db/ci` 三件套 + Flowable 官方 DDL 建确定性基线。

## 目录结构

```
db/
├── README.md                 本文件（规范）
├── legacy/
│   ├── MANIFEST.md           历史脚本的权威执行顺序与版本映射
│   ├── manifest.txt          机器可读清单（db-baseline.ps1 读取）
│   └── lock.json             A-8 冻结清单：sql/ 与清单文件的 SHA256
├── migration/                Flyway 版本化脚本（新增变更唯一入口）
│   ├── V1__legacy_baseline.sql   由 bin/db-flyway-baseline.ps1 生成的真实基线
│   └── V20261001_1__*.sql
└── rollback/                 与 migration 同名配对的回滚脚本（人工执行）
    └── V20261001_1__*.sql
```

`sql/` 自 A-8 起冻结：保持原样不动、不新增、不改名。**新的变更只写 `db/migration/`**，
任何对 `sql/` 的改动都会被 `bin/db-manifest-check.ps1` 的冻结校验（R7）拦截。

## 命名

```
V<版本>__<snake_case_描述>.sql
```

* 版本号优先用日期段，避免与 `phaseN` 抢序号：`V20261001_1__add_exam_seat_map.sql`
  * `V20261001_1` 表示 2026-10-01 的第 1 个变更，同日多变更靠 `_n` 递增定序。
* 描述里带上业务标识，便于 `flyway info` 一眼看懂：
  `V20261002_3__tpm_T6_waitlist_promote_index.sql`（T6 是优化报告里的事项编号）
* **禁止**修改已发布（已在任何环境执行过）的脚本内容 —— 需要更正就再加一个新版本，
  Flyway 的 checksum 校验会直接让启动失败，这是特性不是故障。

## 回滚（强制配对）

Flyway 社区版不提供 `undo`，因此约定：**每个 `db/migration/Vx__d.sql` 必须有同名
`db/rollback/Vx__d.sql`**，两者一同提交，缺一不得合并。

* 回滚脚本写「逆向操作」，而不是「注释掉」：`ADD COLUMN` ↔ `DROP COLUMN`；
  `INSERT ... sys_menu` ↔ `DELETE ... WHERE menu_id = ...`；
  `UPDATE set status='1'` ↔ `UPDATE set status='0'`。
* 不可逆变更（DROP TABLE / DROP COLUMN 且含数据）必须在脚本头声明
  `-- IRREVERSIBLE: <原因>` 并在评审时单独确认；此类回滚脚本只能恢复结构，数据不保证。
* 执行方式（人工，需 DBA 在场）：

  ```powershell
  mysql -h127.0.0.1 -P3306 -uroot -p yu-cjlujwc < db\rollback\V20261001_1__xxx.sql
  # 回滚后手工清理版本记录，否则 Flyway 会认为该版本仍已应用
  DELETE FROM flyway_schema_history WHERE version = '20261001.1';
  ```

* 回滚脚本本身要幂等：MySQL 8 没有 `DROP COLUMN IF EXISTS`，用
  `information_schema` 判断 + `PREPARE/EXECUTE` 动态语句（参考
  `db/migration/V1__legacy_baseline.sql` 的写法）。

## 幂等与菜单 ID 段

所有脚本必须可重复执行（`CREATE TABLE IF NOT EXISTS`、
`INSERT ... ON DUPLICATE KEY UPDATE` 或先 `DELETE` 再 `INSERT`）。

`sys_menu.menu_id` 分段登记。下表是**实际占用**（由 `bin/db-menu-check.ps1` 扫描
`sql/` 与 `db/migration/` 得出，非当初的设计意图），完整数据见
`db/legacy/MANIFEST.md` 附录：

| ID 段 | 归属 | 来源 |
|---|---|---|
| 1 – 1199 | RuoYi 框架原生（系统/监控/工具，含 115 表单构建） | `ry_20260417.sql` |
| 2000 – 2099 | BRM 基础资源 | `ry_brm_menu.sql` |
| 2100 – 2199 | TPM 培养过程 | `ry_tpm_menu.sql` |
| 2200 – 2299 | AEM 考核评价 | `ry_aem_menu.sql` |
| 2300 – 2399 | **SAM 学籍学位独占**（G4/V6.5 起；2352-2357 为预警规则配置） | `ry_sam_menu.sql`、`phase1_upgrade.sql` |
| 2400 – 2499 | DIS 数据对接 | `ry_dis_menu.sql` |
| 2500 – 2599 | Portal 门户 / 用户管理增强 | `ry_portal_menu.sql`、`user_mgmt_upgrade.sql` |
| 2600 – 2699 | **Portal CMS 独占**（2620 排课优化为 TPM 页面借驻） | `ry_portal_cms_menu.sql`、`fix_schedule_opt_menu.sql` |
| 2700 – 2799 | **OA 办公独占**（G4/V6.5 起） | `ry_oa_menu_2700.sql` |
| 2800 – 2899 | 空闲（历史上被当作设计意图登记，实际未使用） | — |
| 2900 – 2999 | 菜单修正补丁 | `fix_gpa_config_menu.sql` |
| **3000 以上** | **基线之后的新增变更专用段** | `db/migration/` |

> **新变更一律从 3000 往上取号，并先跑冲突校验**：
> `powershell -File bin\db-menu-check.ps1 -Files db\migration\V20261002_1__xxx.sql`
>
> **G4/V6.5 治理结果（不要再照旧文档里「三段共用、64 处撞号」的说法）**：
> 2300 / 2600 / 2700 三段已各自归属唯一模块，`bin\db-menu-check.ps1` 全量扫描
> PASS（0 FAIL）。当年三类共用段的最终归属，均以**实态库**（`db/ci/02-meta.sql`）为准
> （实测：2300-2399 的 45 行全是 SAM、`oa:*` 的 47 行全在 2700-2751）：
>
> - 2300-2399：SAM 赢。`ry_oa_menu.sql` 降为 `execute=N`（manifest 0.18），
>   由 `ry_oa_menu_2700.sql`（0.19）完整重编号为 2700-2751 并改名 3 个路由（`oaNotice` /
>   `oaSchedule-group` / `oaSchedule`，避开 RuoYi 路由重名）。
> - 2600-2699：Portal CMS 赢。`phase1_upgrade.sql` 的 GPA（2600-2605）删（已由
>   `fix_gpa_config_menu.sql` 的 2900-2906 取代）、排课优化按钮（2621-2625）删（CMS 已占，
>   且 `tpm:scheduleOpt:*` 前后端均零引用）、预警规则配置改派 2352-2357；
>   `fix_schedule_opt_menu.sql` 只保留 2620 一个页面菜单。
> - 2700-2799：OA 赢。`phase4_tpm_enhancement.sql` 的 6 条 TPM 按钮权限删除，
>   因为那 6 个 perms 后端 0 处 `@PreAuthorize`、前端 0 处 `v-hasPermi`，且从未落库。
>
> 门禁现在还能拦两类历史盲区：`INSERT IGNORE` 写法的撞号（以前正则只认
> `insert into`，整份 `fix_schedule_opt_menu.sql` 被漏扫），以及同名重复但后执行者是
> 裸 INSERT（名字一样也照样 1062）。

> ⚠ **撞号不产生“双份行”，不要写“清场迁移”**：`sys_menu.menu_id` 是主键，
> 两份声明重叠时**只有先落库的那份活着**，后者 `INSERT` 直接 1062。
> 按“把 2300 段影子行删掉”的思路动手，删掉的正是 SAM 的有效菜单。
> 治理撞号只改脚本；存量库除非先用 `SELECT perms, COUNT(*) … GROUP BY perms` 核对过，否则不动。

## CI 确定性基线（A-8 起 Flyway 单轨）

集成测试不再重放 `sql/` 历史脚本，也不再用 `db/ci/01-schema.sql` / `02-meta.sql` 建库；
结构统一由 Flyway 从 `V1__legacy_baseline.sql` + 后续迁移生成，再叠加测试锚点与夹具：

| 顺序 | 文件 / 命令 | 内容 |
|---|---|---|
| 1 | `mvn -pl yu-admin flyway:migrate` | V1 真实基线 + 37 个迁移，含 Flowable 引擎表 |
| 2 | `db/ci/03-anchors.sql` | 合成账号、院系、专业、教师/学生、学期/校区锚点 |
| 3 | `sql/phase7_portal_selection_seed.sql` | 门户选课种子 |
| 4 | `testdata/reset-all.sql` | 复位到用例断言口径 |

说明：

- `db/ci/01-schema.sql` 自 A-8 起**仅作为 `bin/schema-index-check.js` 的索引/主键基线快照**，
  不再参与 CI 建库；`db/ci/02-meta.sql` 保留用于追溯历史快照，也不再参与 CI。
- V1 已包含 `ACT_*` / `FLW_*` 引擎表，因此不再单独执行 `sql/flowable_create_all.sql`。
- 任何新增测试锚点必须写进 `03-anchors.sql` 并保持幂等，不要假设 V1 里有业务数据。
- 本地验证命令：先 `flyway:migrate`，再按顺序执行 2–4 步，最后跑
  `mvn -o -pl yu-admin test -Dexcluded.groups= -Dgroups=integration`。

## 慢 SQL 基线（P-1）

`db/slow-sql-baseline.json` 是慢查询指纹基线，脚本为 `bin/slow-sql-report.js`。

| 环节 | 做法 |
|---|---|
| 阈值一致性 | `thresholds.absoluteMs` 必须等于 `application-druid.yml` 的 `slow-sql-millis`（默认 1000）；`--check-config` 会拦不一致 |
| CI 门禁 | 只跑 `node bin/slow-sql-report.js --check-config`（静态校验采集通道，无流量也能跑） |
| 回归判定 | 同一指纹样本数 ≥ `minSamples`(3) 且 p95 > 基线 p95 × `regressionRatio`(1.5) → FAIL |
| 新指纹 | 基线里没有的指纹只 WARN，不判失败（否则新功能一上线就把门禁打红） |

**固化流程（必须在生产/预发跑足流量后做，不要在本地空库上做）**：

1. 让环境先跑一轮日常流量，**排除冷启动**——连接池首次建连、JIT 预热产生的单次慢查询
   不代表真实耗时（实测 `select count(?)` 在 0 行的表上出现 1464ms 就是这一类）。
2. `node bin/slow-sql-report.js` 查看聚合结果，逐条确认 WARN 的新指纹不是真回归。
3. `node bin/slow-sql-report.js --write-baseline` 固化。
   - 样本数 < `minSamples` 的指纹会被**跳过**并提示，不会把噪声钉成基线；
     若被跳过，补足流量后重跑，不要手改 JSON。
4. 提交 baseline 变更时，在 PR 说明数据来源（哪个环境、什么时间窗口、多少样本）。

> 已知现状（2026-12-20）：`fingerprints` 为空。本地仅有的 2 条样本是冷启动噪声，
> 已由 `minSamples` 护栏跳过，待生产流量到位后再固化。

## 如何执行

Flyway 配置在 `yu-admin/src/main/resources/application.yml`，**A-8 起默认开启**：
空库从真实的 `V1__legacy_baseline.sql` 建到当前结构；存量库以
`FLYWAY_BASELINE_VERSION`（默认 `20261212_1`）打基线，不执行任何历史 DDL。

| 场景 | 做法 |
|---|---|
| 全新空库 | 直接启动后端（`FLYWAY_ENABLED` 默认 true）；Flyway 依次执行 `V1` 与后续迁移 |
| 已有库（本机 / 测试 / 生产） | 首次启动时 Flyway 以 `baseline-version` 打基线，只执行该版本之后的迁移；无需手工导入 |
| 存量库曾用占位 V1 打过基线 | 先确认 `flyway_schema_history` 中的 V1 是否为旧占位（无结构）；若是，执行 `flyway repair` 或清理该版本记录后再启动 |
| 只做检查不执行 | `mvn -pl yu-admin flyway:info -Dflyway.url=... -Dflyway.user=...` |

`spring.flyway.locations` 默认 `classpath:db/migration`：`yu-admin/pom.xml` 已把仓库根
`db/migration` 复制进 classpath，因此 `mvn test`、`spring-boot:run`、可执行 jar 与容器镜像
都读取同一套脚本。需要外部挂载时可用 `FLYWAY_LOCATIONS=filesystem:...` 覆盖。

### 重新生成 V1 基线（仅在修改历史脚本时）

```powershell
# 1) 在干净 MySQL 上按 legacy 清单重放（不要用生产库）
powershell -File bin/db-baseline.ps1 -DbName yu_legacy_seed -DbPort 3308 -Force

# 2) 从重放库导出 V1（结构 + 白名单参考数据，不含业务/个人数据）
powershell -File bin/db-flyway-baseline.ps1 -DbName yu_legacy_seed -DbPort 3308 `
  -MysqlBin "C:\Program Files\MySQL\MySQL Server 8.0\bin"

# 3) 在空库验证：应用 V1 + 全部迁移，再跑集成测试
```

> `sql/` 历史脚本自 A-8 起冻结：只读、不新增、不改名。应急修复也必须写成新的
> `db/migration/V<版本>__*.sql`，并配同名 `db/rollback/` 脚本。

## 评审清单（提 PR 前自查）

- [ ] `db/migration/` 与 `db/rollback/` 同名成对
- [ ] 脚本头注释写清：目的、影响表、关联需求编号（A1/T6/N7…）、是否 IRREVERSIBLE
- [ ] 全脚本幂等；`sys_menu` 变更未撞已有 ID 段
- [ ] 未改动 `sql/` 与任何已发布脚本
- [ ] `mvn -B -q -pl yu-admin -am compile` 通过；有条件时本地 `FLYWAY_ENABLED=true` 跑一次空库演练
