#!/usr/bin/env node
/**
 * dialogGuard 接入契约门禁（E7 第二版：主槽 + 命名槽位）
 *
 * 背景：dialogGuard 是 opt-in 的 opt-into 页面级 mixin，靠"字符串槽位名"把对话框和
 * 快照来源对上。字符串对不上时不会报错，只会**悄悄退化成不设防**——这类静默失效
 * 在代码评审里极难发现（改一个 slot 名、漏一个 guardSlots 键，页面看起来完全正常）。
 * 本脚本把这条契约变成可执行的静态检查，接入失误在 CI 就红，而不是等用户丢数据。
 *
 * 规则（扫 yu-ui/src 与 yu-ui-vue3/src 下的 .vue）：
 *  R1 FAIL：import 了 dialogGuard 但没写 mixins: [dialogGuard] → mixin 根本没挂上；
 *  R2 FAIL：调用了 captureSlotSnapshot / guardedSlotBeforeClose / guardedSlotCancel /
 *           resetSlotSnapshot 里的某个槽位名，但组件 guardSlots 没有该键；
 *  R3 FAIL：guardSlots 里声明的槽位从未被采集（captureSlotSnapshot）→ 该槽位永不判脏，
 *           等同白声明；
 *  R4 FAIL：guardSlots 写在了 data() 的 return 里 → 读不到（组件级选项才是契约位置）；
 *  R5 WARN：组件调用了 captureDialogSnapshot / guardedBeforeClose 却没在任何 el-dialog
 *           上绑定 before-close → 只有「取消」按钮受保护，X / 遮罩 / ESC 仍然直接丢数据；
 *  R6 WARN：guardWatch 里的键在 data() 中找不到声明 → 大概率是拼写错误（采集到 undefined）；
 *  R7 WARN：同一槽位的「开框次数」多于 captureSlotSnapshot 调用次数 → 存在某条打开路径漏采集，
 *           该路径会沿用上一次的快照（新增框未改动即关闭时误报脏，或改动被判为未改动）。
 *           触发场景：一页两条开框路径缩进不同导致批量替换只改到一条（V8.41 oa/definition 实例）。
 *  R8 FAIL：页面含「el-form + v-model」的可编辑对话框，却整体没有引入 dialogGuard，且不在
 *           bin/dialog-guard-baseline.json 基线内；基线页可编辑对话框数量变多也 FAIL。
 *           基线内页面若已接入或已无候选，报 WARN 提示清理，避免基线长期腐化。
 *
 * 用法：
 *   node bin/dialog-guard-contract-check.js            # 全量扫描（CI 用）
 *   node bin/dialog-guard-contract-check.js --json     # 机器可读
 *   node bin/dialog-guard-contract-check.js --paths a.vue  # 指定文件（自测用）
 *   node bin/dialog-guard-contract-check.js --update-baseline  # 人工复核后刷新 R8 基线
 */
'use strict';
const fs = require('fs');
const path = require('path');

const ROOT = path.resolve(__dirname, '..');
const ROOTS = ['yu-ui/src', 'yu-ui-vue3/src'];
const SLOT_METHODS = ['captureSlotSnapshot', 'resetSlotSnapshot', 'isSlotDirty'];
const BASELINE_PATH = path.join(__dirname, 'dialog-guard-baseline.json');

const argv = process.argv.slice(2);
const asJson = argv.includes('--json');
const updateBaseline = argv.includes('--update-baseline');

function takeValues(flag) {
  const i = argv.indexOf(flag);
  const out = [];
  if (i < 0) return out;
  for (let k = i + 1; k < argv.length; k++) {
    if (argv[k].startsWith('--')) break;
    out.push(argv[k]);
  }
  return out;
}

function walk(dir, out) {
  if (!fs.existsSync(dir)) return out;
  fs.readdirSync(dir, { withFileTypes: true }).forEach((e) => {
    const p = path.join(dir, e.name);
    if (e.isDirectory()) {
      if (e.name === 'node_modules' || e.name === 'dist') return;
      walk(p, out);
    } else if (e.name.endsWith('.vue')) {
      out.push(p);
    }
  });
  return out;
}

/** 从 `guardSlots: { a: ['x'], b: ['y'] }` 里取键名（只认组件级两空格缩进的那一处） */
function parseGuardSlotsKeys(text) {
  const decl = text.match(/^ {2}guardSlots:\s*\{/m);
  if (!decl) return null;
  const start = decl.index + decl[0].length - 1;
  let depth = 0;
  let end = text.length;
  for (let i = start; i < text.length; i++) {
    const c = text[i];
    if (c === '{') depth++;
    else if (c === '}') {
      depth--;
      if (depth === 0) { end = i; break; }
    }
  }
  const body = text.slice(start + 1, end);
  const keys = new Set();
  // 顶层键：行首或逗号后跟 `name:`；用括号深度过滤掉数组内部
  let d = 0;
  let line = '';
  const emit = () => {
    const m = line.match(/^\s*([A-Za-z_$][\w$]*)\s*:/);
    if (m) keys.add(m[1]);
    line = '';
  };
  for (let i = 0; i < body.length; i++) {
    const c = body[i];
    if (c === '[' || c === '{' || c === '(') d++;
    else if (c === ']' || c === '}' || c === ')') d--;
    if (c === ',' && d === 0) { emit(); continue; }
    if (d === 0) line += c;
  }
  emit();
  return keys;
}

/** 取所有 `xxx('slotName'` / `xxx("slotName"` 形式的槽位引用 */
function collectSlotUsages(text) {
  const used = new Map(); // slot -> Set(方法名)
  const re = /(captureSlotSnapshot|resetSlotSnapshot|isSlotDirty|guardedSlotBeforeClose|guardedSlotCancel)\(\s*['"]([\w$]+)['"]/g;
  let m;
  while ((m = re.exec(text)) !== null) {
    if (!used.has(m[2])) used.set(m[2], new Set());
    used.get(m[2]).add(m[1]);
  }
  return used;
}

/** 统计每个槽位 captureSlotSnapshot 的调用次数（R7 用） */
function countSlotCaptures(text) {
  const counts = new Map();
  const re = /captureSlotSnapshot\(\s*['"]([\w$]+)['"]/g;
  let m;
  while ((m = re.exec(text)) !== null) counts.set(m[1], (counts.get(m[1]) || 0) + 1);
  return counts;
}

/** 从一个标签的起点读到闭合的 '>'，跳过引号内的字符（`:before-close="done => ..."` 里有 '>'） */
function readTag(text, start) {
  let quote = null;
  for (let i = start; i < text.length; i++) {
    const c = text[i];
    if (quote) {
      if (c === quote) quote = null;
      continue;
    }
    if (c === '"' || c === "'") { quote = c; continue; }
    if (c === '>') return text.slice(start, i + 1);
  }
  return null;
}

/** 收集绑定了 guardedSlotBeforeClose('slot') 的对话框及其可见标志 */
function collectGuardedDialogs(text) {
  const out = [];
  let idx = text.indexOf('<el-dialog');
  while (idx >= 0) {
    const tag = readTag(text, idx);
    if (!tag) break;
    const slot = tag.match(/guardedSlotBeforeClose\(\s*['"]([\w$]+)['"]/);
    const visible = tag.match(/:visible\.sync\s*=\s*"([\w$.]+)"/) || tag.match(/v-model\s*=\s*"([\w$.]+)"/);
    if (slot && visible) {
      out.push({ slot: slot[1], visible: visible[1], line: text.slice(0, idx).split('\n').length });
    }
    idx = text.indexOf('<el-dialog', idx + tag.length);
  }
  return out;
}

/** 取 guardWatch 里的键名 */function parseGuardWatchKeys(text) {
  const m = text.match(/^ {2}guardWatch:\s*\[([^\]]*)\]/m);
  if (!m) return [];
  return m[1].split(',').map(s => s.trim().replace(/^['"]|['"]$/g, '')).filter(Boolean);
}

/** data() 中声明的键（粗粒度：形如 `key:` / `key,`，限定在 data(){return{...}} 区间内） */
function parseDataKeys(text) {
  const keys = new Set();
  const startMatch = text.match(/\bdata\s*\(\s*\)\s*\{[\S\s]*?return\s*\{/);
  if (!startMatch) return keys;
  const start = startMatch.index + startMatch[0].length;
  let depth = 1;
  let end = text.length;
  for (let i = start; i < text.length; i++) {
    const c = text[i];
    if (c === '{') depth++;
    else if (c === '}') { depth--; if (depth === 0) { end = i; break; } }
  }
  const body = text.slice(start, end);
  const re = /(?:^|[,{\s])([A-Za-z_$][\w$]*)\s*[:,]/g;
  let m;
  while ((m = re.exec(body)) !== null) keys.add(m[1]);
  return keys;
}

const problems = [];
function report(level, file, rule, message, line) {
  problems.push({ level, rule, file: path.relative(ROOT, file).replace(/\\/g, '/'), line: line || null, message });
}

/**
 * 统计「可编辑对话框」数量：对话框内同时出现 el-form 与 v-model 绑定。
 * 只读详情页的 el-form 通常只做展示（无 v-model 输入），会被这条口径排除。
 */
function countEditableDialogs(text) {
  let count = 0;
  const re = /<el-dialog\b[\s\S]*?<\/el-dialog>/g;
  let m;
  while ((m = re.exec(text)) !== null) {
    if (m[0].includes('<el-form') && /v-model\s*=/.test(m[0])) count += 1;
  }
  return count;
}

function loadBaseline() {
  if (!fs.existsSync(BASELINE_PATH)) return { pages: {} };
  try {
    const json = JSON.parse(fs.readFileSync(BASELINE_PATH, 'utf8'));
    return { pages: json.pages || {} };
  } catch (e) {
    console.error(`R8 基线解析失败：${BASELINE_PATH}：${e.message}`);
    process.exit(2);
  }
}

const unguarded = []; // { rel, count }

function check(file) {
  const text = fs.readFileSync(file, 'utf8');
  const rel = path.relative(ROOT, file).replace(/\\/g, '/');
  const importsGuard = /from\s+['"]@\/utils\/dialogGuard['"]/.test(text);
  if (!importsGuard) {
    // 未接入：记录可编辑对话框数量，交给 R8 与基线比对
    const count = countEditableDialogs(text);
    if (count > 0) unguarded.push({ rel, count });
    return;
  }

  // R1：import 了但没挂 mixin
  if (!/mixins\s*:\s*\[[^\]]*dialogGuard/.test(text)) {
    report('FAIL', file, 'R1', '导入了 dialogGuard 但没有 mixins: [dialogGuard]，mixin 未生效');
  }

  const slotKeys = parseGuardSlotsKeys(text);
  const usages = collectSlotUsages(text);

  // R4：guardSlots 写进了 data()
  if (slotKeys === null && /guardSlots/.test(text)) {
    const inData = usages.size > 0 || /guardSlots\s*:\s*\{/.test(text);
    if (inData) {
      report('FAIL', file, 'R4', 'guardSlots 不是组件级选项声明（形如两空格缩进的 `  guardSlots: {`）——写进 data() 就读不到');
    }
  }

  // R2：用了未声明的槽位
  Array.from(usages.keys()).sort().forEach((slot) => {
    if (!slotKeys || !slotKeys.has(slot)) {
      report('FAIL', file, 'R2', `槽位 "${slot}" 被 ${Array.from(usages.get(slot)).join('/')} 引用，但 guardSlots 未声明`);
    }
  });

  // R3：声明了但从未采集 —— 该槽位永远不会判脏
  if (slotKeys) {
    slotKeys.forEach((slot) => {
      const set = usages.get(slot);
      if (!set || !set.has('captureSlotSnapshot')) {
        report('FAIL', file, 'R3', `槽位 "${slot}" 从未调用 captureSlotSnapshot('${slot}')，该槽位永不判脏`);
      }
    });
  }

  // R7：同一槽位开框次数 > 采集次数 → 有某条打开路径漏采集，会沿用上一次快照
  const captures = countSlotCaptures(text);
  collectGuardedDialogs(text).forEach(({ slot, visible, line }) => {
    const name = visible.split('.').pop();
    if (!/^[A-Za-z_$][\w$]*$/.test(name)) return;
    // 前置断言防子串误判：`bindVisible` 不能匹配到 `this.unbindVisible`
    const opens = (text.match(new RegExp(`(?<![\\w$.])(?:this\\.)?${name}\\s*=\\s*true`, 'g')) || []).length;
    const caps = captures.get(slot) || 0;
    if (opens > caps) {
      report('WARN', file, 'R7',
        `槽位 "${slot}"：${visible} 被置 true ${opens} 次，但 captureSlotSnapshot('${slot}') 只有 ${caps} 次，存在打开路径漏采集`,
        line);
    }
  });

  // R5：主槽采集了，但没有对话框绑 before-close
  const usesMainSlot = /captureDialogSnapshot\s*\(/.test(text) || /guardedBeforeClose/.test(text);
  if (usesMainSlot && !/:before-close\s*=/.test(text)) {
    report('WARN', file, 'R5', '主槽已接入但没有 el-dialog 绑定 :before-close，X/遮罩/ESC 仍会直接丢数据');
  }

  // R6：guardWatch 键在 data() 里找不到
  const watchKeys = parseGuardWatchKeys(text);
  if (watchKeys.length) {
    const dataKeys = parseDataKeys(text);
    watchKeys.forEach((k) => {
      if (!dataKeys.has(k)) {
        report('WARN', file, 'R6', `guardWatch 键 "${k}" 在 data() 中未找到声明，采集到的大概率是 undefined`);
      }
    });
  }
  void rel;
}

let files = takeValues('--paths');
if (!files.length) {
  files = [];
  ROOTS.forEach(r => walk(path.join(ROOT, r), files));
} else {
  files = files.map(f => path.resolve(process.cwd(), f));
}
files.forEach(check);
const partialRun = argv.includes('--paths') && files.length > 0;

// R8：未接入页与基线比对（棘轮：只允许减少，不允许新增或扩大）
if (updateBaseline) {
  const oldPages = loadBaseline().pages;
  const pages = {};
  unguarded
    .slice()
    .sort((a, b) => a.rel.localeCompare(b.rel))
    .forEach((u) => {
      // 已有条目沿用人工写的 note，避免刷新一次就把理由冲掉
      const note = (oldPages[u.rel] && oldPages[u.rel].note) || '待补理由';
      pages[u.rel] = { editableDialogs: u.count, note };
    });
  fs.writeFileSync(BASELINE_PATH, JSON.stringify({ note: 'R8 未接入 dialogGuard 的可编辑对话框页基线（人工复核后维护）', pages }, null, 2) + '\n', 'utf8');
  console.log(`[OK] 已刷新 R8 基线：${BASELINE_PATH}（${unguarded.length} 页），请逐页补 note 并复核`);
  process.exit(0);
}

const baseline = loadBaseline();
const matched = new Set();
const unguardedByRel = new Map(unguarded.map(u => [u.rel, u.count]));
unguarded.forEach(({ rel, count }) => {
  const base = baseline.pages[rel];
  if (!base) {
    report('FAIL', path.join(ROOT, rel), 'R8', `含 ${count} 个可编辑对话框但未引入 dialogGuard，且不在 R8 基线内`);
  } else if (count > (base.editableDialogs || 0)) {
    report('FAIL', path.join(ROOT, rel), 'R8', `可编辑对话框由基线 ${base.editableDialogs} 个增至 ${count} 个，新增的对话框未接入 dialogGuard`);
  } else {
    matched.add(rel);
  }
});
Object.keys(baseline.pages).forEach((rel) => {
  // 指定 --paths 的部分扫描下不判基线过期：未扫到的页当然「不命中」
  if (partialRun) return;
  if (matched.has(rel)) return;
  if (unguardedByRel.has(rel)) return;
  report('WARN', path.join(ROOT, rel), 'R8', 'R8 基线中的页面已不再命中（已接入 dialogGuard 或候选已删除），请用 --update-baseline 清理');
});

const fails = problems.filter(p => p.level === 'FAIL');
const warns = problems.filter(p => p.level === 'WARN');

if (asJson) {
  console.log(JSON.stringify({ scanned: files.length, fails: fails.length, warns: warns.length, problems }, null, 2));
} else {
  problems.sort((a, b) => a.file.localeCompare(b.file) || a.rule.localeCompare(b.rule));
  problems.forEach((p) => {
    console.log(`[${p.level}] ${p.rule} ${p.file}${p.line ? ':' + p.line : ''}\n        ${p.message}`);
  });
  console.log(`\ndialogGuard 契约检查：扫描 ${files.length} 个 .vue，FAIL ${fails.length} 条，WARN ${warns.length} 条`);
  if (fails.length) console.log('结论：存在接入错误（槽位未声明/未采集会让脏检查静默失效），需修复后合入');
}
process.exit(fails.length ? 1 : 0);
