#!/usr/bin/env node
/**
 * D13 CRUD 页面盘面盘点：把"281 个页面要不要逐个组件化"变成可度量的分级清单。
 *
 * 背景：四端（yu-ui / yu-ui-vue3 / yu-portal-ui / yu-portal-ui-vue3）里大量页面是
 * 同一套若依模板复制的"查询表单 + 表格 + 分页 + 编辑对话框 + 增删改导出"。这批页面
 * 的脚本部分几乎逐字相同，是重复代码的主要来源；但页面数量大，不能靠印象决定先改谁。
 *
 * 本脚本只读扫描 src/views/**\/*.vue，按信号给每个页面分级：
 *   L（完整 CRUD）：查询表单 + 表格 + 编辑对话框 + 新增 + 修改/删除，最值得接 crudPage；
 *   M（半 CRUD）  ：有表格，但只具备部分增删改/查询能力（如只读列表、只有新增）；
 *   S（非 CRUD）  ：详情页、看板、静态页，不在这批治理范围内。
 * 同时统计已接入 @/mixins/crudPage 的页面数，用于"改造只减不增"的门禁口径。
 * M 级再按"是否已接入"拆开：M=半 CRUD 未接入（待收敛），MAdopted=半 CRUD 已按
 * 只读列表形态接入 crudPage（读取 readOnly: true）。M 只减不增、MAdopted 只增不减，
 * 这样"接一个少一个"在基线里是可见的，而不是接完仍记在 M 里看不出进展。
 *
 * 用法：
 *   node bin/fe-crud-inventory.js            # 人读报告
 *   node bin/fe-crud-inventory.js --json     # 机器可读（stdout）
 *   node bin/fe-crud-inventory.js --write    # 刷新 db/fe-crud-baseline.json
 *   node bin/fe-crud-inventory.js --check    # 与基线比对，L / M 只减不增
 */
'use strict';
const fs = require('fs');
const path = require('path');

const ROOT = path.resolve(__dirname, '..');
const BASELINE = path.join(ROOT, 'db', 'fe-crud-baseline.json');

const STACKS = [
  { key: 'yu-ui', dir: 'yu-ui' },
  { key: 'yu-ui-vue3', dir: 'yu-ui-vue3' },
  { key: 'yu-portal-ui', dir: 'yu-portal-ui' },
  { key: 'yu-portal-ui-vue3', dir: 'yu-portal-ui-vue3' }
];

const argv = process.argv.slice(2);
const asJson = argv.includes('--json');
const doWrite = argv.includes('--write');
const doCheck = argv.includes('--check');

function walkVue(dir, base, out) {
  const abs = base ? path.join(dir, base) : dir;
  if (!fs.existsSync(abs)) return out;
  fs.readdirSync(abs, { withFileTypes: true }).forEach((e) => {
    const rel = base ? `${base}/${e.name}` : e.name;
    if (e.isDirectory()) {
      if (e.name === 'node_modules' || e.name === 'dist') return;
      walkVue(dir, rel, out);
    } else if (e.name.endsWith('.vue')) {
      out.push(rel);
    }
  });
  return out;
}

/**
 * 单页信号识别。只认若依模板里的固定写法（方法名 / 标签 / 指令），
 * 避免把 `handleAddRow` 之类明细行操作误判成新增弹窗。
 */
function detect(text) {
  const hasQuery = /\bqueryParams\b/.test(text) && /<el-form[\s\S]{0,200}?queryParams/.test(text);
  const hasTable = /<el-table[\s>]/.test(text);
  const hasDialog = /<el-dialog[\s>]/.test(text);
  const hasExport = /\bhandleExport\s*\(/.test(text) || /this\.download\(/.test(text);
  const hasSelection = /@selection-change/.test(text);
  const hasRules = /:rules=/.test(text);
  const adoptsCrud = /from\s+['"]@\/mixins\/crudPage['"]/.test(text);
  // 门户两栈没有写操作页面，只读列表统一用 listPage（不提供新增/修改/删除方法），
  // 同样算「已接入」且必然是按只读形态接入，否则门户侧进展在盘面上不可见
  const adoptsListPage = /from\s+['"]@\/mixins\/listPage['"]/.test(text);
  const adopted = adoptsCrud || adoptsListPage;
  const readOnlyCrud = adoptsListPage || (adoptsCrud && /\breadOnly\s*:\s*true/.test(text));
  // 已接入完整 crudPage 的页面，增删改由 mixin 提供（页面里已删掉本地同名方法），
  // 评级按「具备能力」计，否则接入后反而被降级，指标会自相矛盾
  const byMixin = adoptsCrud && !readOnlyCrud;
  const hasAdd = byMixin || /\bhandleAdd\s*\(/.test(text);
  const hasUpdate = byMixin || /\bhandleUpdate\s*\(/.test(text) || /\bhandleEdit\s*\(/.test(text);
  const hasDelete = byMixin || /\bhandleDelete\s*\(/.test(text) || /\bhandleRemove\s*\(/.test(text) || /\bhandleDel\s*\(/.test(text);
  return { hasQuery, hasTable, hasDialog, hasAdd, hasUpdate, hasDelete, hasExport, hasSelection, hasRules, adoptsCrud: adopted, readOnlyCrud };
}

function grade(f) {
  if (f.hasTable && f.hasQuery && f.hasDialog && (f.hasAdd || f.hasUpdate) && f.hasDelete) return 'L';
  if (f.hasTable && (f.hasQuery || f.hasDialog || f.hasAdd || f.hasUpdate || f.hasDelete || f.hasExport)) return 'M';
  return 'S';
}

const stacks = {};
STACKS.forEach((s) => {
  const viewsRoot = path.join(ROOT, s.dir, 'src', 'views');
  const pages = walkVue(viewsRoot, '', [])
    .filter((rel) => !/(^|\/)components\//.test(rel))
    .map((rel) => {
      const f = detect(fs.readFileSync(path.join(viewsRoot, rel), 'utf8'));
      return { path: rel, grade: grade(f), adoptsCrud: f.adoptsCrud, readOnlyCrud: f.readOnlyCrud };
    })
    .sort((a, b) => a.path.localeCompare(b.path));

  const count = (g) => pages.filter((p) => p.grade === g).length;
  stacks[s.key] = {
    total: pages.length,
    S: count('S'),
    // M 只统计"还没接 crudPage"的半 CRUD 页，接入后转入 MAdopted，进展才可见
    M: pages.filter((p) => p.grade === 'M' && !p.adoptsCrud).length,
    MAdopted: pages.filter((p) => p.grade === 'M' && p.adoptsCrud).length,
    L: count('L'),
    adopted: pages.filter((p) => p.adoptsCrud).length,
    fullCrudPages: pages.filter((p) => p.grade === 'L').map((p) => p.path),
    readOnlyPages: pages.filter((p) => p.readOnlyCrud).map((p) => p.path)
  };
});

const snapshot = {
  updatedAt: new Date().toISOString().slice(0, 10),
  note: 'D13 CRUD 页面盘面基线：L=完整 CRUD（查询+表格+弹窗+增删改），M=半 CRUD 未接入，MAdopted=半 CRUD 已按只读列表形态接入 crudPage，S=非 CRUD。fullCrudPages 与 M 只减不增，接入 crudPage 的页面数（adopted / MAdopted / readOnlyPages）只增不减。',
  stacks
};

if (doCheck) {
  if (!fs.existsSync(BASELINE)) {
    console.log(`缺少基线文件 ${path.relative(ROOT, BASELINE)}，先执行 node bin/fe-crud-inventory.js --write`);
    process.exit(1);
  }
  const base = JSON.parse(fs.readFileSync(BASELINE, 'utf8'));
  const problems = [];
  Object.keys(base.stacks || {}).forEach((key) => {
    const now = stacks[key];
    const was = base.stacks[key];
    if (!now) return;
    if (now.L > was.L) problems.push(`${key}：完整 CRUD 页面由 ${was.L} 增至 ${now.L}（新增页面未接入 crudPage）`);
    if (now.M > (was.M == null ? 0 : was.M)) problems.push(`${key}：未接入的半 CRUD 页面由 ${was.M} 增至 ${now.M}（新增表格页应直接接 crudPage，只读列表声明 readOnly: true）`);
    if (now.adopted < was.adopted) problems.push(`${key}：crudPage 接入数由 ${was.adopted} 降至 ${now.adopted}`);
    if (now.MAdopted < (was.MAdopted == null ? 0 : was.MAdopted)) problems.push(`${key}：已接入的半 CRUD 页面由 ${was.MAdopted} 降至 ${now.MAdopted}`);
    const wasSet = new Set(was.fullCrudPages || []);
    const added = now.fullCrudPages.filter((p) => !wasSet.has(p));
    if (added.length) problems.push(`${key}：新增完整 CRUD 页面 ${added.length} 个 —— ${added.slice(0, 5).join('、')}${added.length > 5 ? ' …' : ''}`);
  });
  problems.forEach((p) => console.log(`[FAIL] ${p}`));
  console.log(`\nCRUD 盘面门禁：${problems.length ? '未通过' : '通过'}（基线 ${base.updatedAt}）`);
  process.exit(problems.length ? 1 : 0);
}

if (doWrite) {
  fs.writeFileSync(BASELINE, JSON.stringify(snapshot, null, 2) + '\n', 'utf8');
  console.log(`已写入 ${path.relative(ROOT, BASELINE)}`);
}

if (asJson) {
  console.log(JSON.stringify(snapshot, null, 2));
} else {
  console.log('=== D13 CRUD 页面盘面 ===');
  Object.keys(stacks).forEach((key) => {
    const s = stacks[key];
    console.log(`\n${key}`);
    console.log(`  业务页面 ${s.total} 个 | L（完整 CRUD）${s.L} | M（半 CRUD 未接入）${s.M} | MAdopted（只读接入）${s.MAdopted} | S（非 CRUD）${s.S}`);
    console.log(`  已接入 crudPage ${s.adopted} 个（其中只读列表 ${(s.readOnlyPages || []).length} 个）`);
  });
  const totalL = Object.keys(stacks).reduce((n, k) => n + stacks[k].L, 0);
  const totalAdopted = Object.keys(stacks).reduce((n, k) => n + stacks[k].adopted, 0);
  console.log(`\n合计：完整 CRUD 页面 ${totalL} 个，已接入 crudPage ${totalAdopted} 个`);
  console.log('口径：L 与 M（半 CRUD 未接入）只减不增（新增页面必须直接接 crudPage——只读列表声明 readOnly: true——或在台账说明理由）。');
}
